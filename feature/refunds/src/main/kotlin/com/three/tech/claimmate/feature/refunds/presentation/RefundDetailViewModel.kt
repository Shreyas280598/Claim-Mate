package com.three.tech.claimmate.feature.refunds.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.three.tech.claimmate.core.common.AppClock
import com.three.tech.claimmate.core.common.AppResult
import com.three.tech.claimmate.core.common.Money
import com.three.tech.claimmate.core.model.FollowUpRecord
import com.three.tech.claimmate.core.model.Refund
import com.three.tech.claimmate.core.model.RefundLifecycleOverride
import com.three.tech.claimmate.core.model.RefundLifecycleStatus
import com.three.tech.claimmate.core.model.RefundReceipt
import com.three.tech.claimmate.core.model.ReminderOwnerType
import com.three.tech.claimmate.domain.repository.FollowUpRepository
import com.three.tech.claimmate.domain.repository.RefundRepository
import com.three.tech.claimmate.domain.repository.ReminderRepository
import com.three.tech.claimmate.domain.repository.SettingsRepository
import com.three.tech.claimmate.domain.service.ReminderScheduler
import com.three.tech.claimmate.domain.usecase.BuildReminderRulesUseCase
import com.three.tech.claimmate.domain.usecase.CalculateOutstandingRefundUseCase
import com.three.tech.claimmate.domain.usecase.DeriveRefundStatusUseCase
import com.three.tech.claimmate.domain.usecase.IsRefundOverdueUseCase
import com.three.tech.claimmate.domain.usecase.ValidateRefundReceiptUseCase
import com.three.tech.claimmate.feature.refunds.navigation.RefundDetailRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

data class RefundDetailUiState(
    val isLoading: Boolean = true,
    val refund: Refund? = null,
    val receipts: List<RefundReceipt> = emptyList(),
    val followUps: List<FollowUpRecord> = emptyList(),
    val status: RefundLifecycleStatus = RefundLifecycleStatus.PENDING,
    val outstanding: Money? = null,
    val received: Money? = null,
    val isOverdue: Boolean = false,
)

sealed interface RefundDetailEffect {
    data object Deleted : RefundDetailEffect
    data class Message(val text: String) : RefundDetailEffect
}

@HiltViewModel
class RefundDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val refundRepository: RefundRepository,
    private val followUpRepository: FollowUpRepository,
    private val reminderRepository: ReminderRepository,
    private val settingsRepository: SettingsRepository,
    private val reminderScheduler: ReminderScheduler,
    private val calculateOutstanding: CalculateOutstandingRefundUseCase,
    private val deriveStatus: DeriveRefundStatusUseCase,
    private val isRefundOverdue: IsRefundOverdueUseCase,
    private val validateReceipt: ValidateRefundReceiptUseCase,
    private val buildReminderRules: BuildReminderRulesUseCase,
    private val appClock: AppClock,
) : ViewModel() {

    private val route: RefundDetailRoute = savedStateHandle.toRoute()
    val refundId: String = route.refundId

    private val _effects = MutableSharedFlow<RefundDetailEffect>()
    val effects: SharedFlow<RefundDetailEffect> = _effects.asSharedFlow()

    val uiState: StateFlow<RefundDetailUiState> = combine(
        refundRepository.observeRefund(refundId),
        refundRepository.observeReceiptsForRefund(refundId),
        followUpRepository.observeFollowUpsForRefund(refundId),
    ) { refund, receipts, followUps ->
        if (refund == null) {
            RefundDetailUiState(isLoading = false, refund = null)
        } else {
            val today = appClock.today()
            RefundDetailUiState(
                isLoading = false,
                refund = refund,
                receipts = receipts,
                followUps = followUps,
                status = deriveStatus(refund, receipts),
                outstanding = calculateOutstanding(refund, receipts),
                received = calculateOutstanding.totalReceived(refund, receipts),
                isOverdue = isRefundOverdue(refund, receipts, today),
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RefundDetailUiState(),
    )

    fun recordReceipt(amountText: String, receiptDate: LocalDate, note: String) {
        val state = uiState.value
        val refund = state.refund ?: return
        val money = when (val parsed = Money.parseMajorToMinor(amountText, refund.expectedAmount.currencyCode)) {
            is AppResult.Success -> parsed.value
            is AppResult.Error -> {
                viewModelScope.launch { _effects.emit(RefundDetailEffect.Message("Enter a valid amount.")) }
                return
            }
        }
        val check = validateReceipt(refund, state.receipts, money)
        if (check is AppResult.Error) {
            viewModelScope.launch {
                _effects.emit(RefundDetailEffect.Message("Receipt exceeds remaining outstanding amount or is invalid."))
            }
            return
        }

        viewModelScope.launch {
            val now = appClock.now()
            val entry = RefundReceipt(
                id = UUID.randomUUID().toString(),
                refundId = refund.id,
                receivedAmount = money,
                receiptDate = receiptDate,
                note = note.trim().ifEmpty { null },
                reversedAt = null,
                createdAt = now,
                updatedAt = now,
            )
            refundRepository.recordReceipt(entry)
            syncRemindersAfterChange(refund)
            _effects.emit(RefundDetailEffect.Message("Recorded ${money.format()}"))
        }
    }

    fun reverseReceipt(receiptId: String) {
        val refund = uiState.value.refund ?: return
        viewModelScope.launch {
            refundRepository.reverseReceipt(receiptId, appClock.now())
            syncRemindersAfterChange(refund)
            _effects.emit(RefundDetailEffect.Message("Receipt reversed"))
        }
    }

    fun updateLifecycleOverride(override: RefundLifecycleOverride) {
        val refund = uiState.value.refund ?: return
        viewModelScope.launch {
            val updated = refund.copy(lifecycleOverride = override, updatedAt = appClock.now())
            refundRepository.updateRefund(updated)
            syncRemindersAfterChange(updated)
            _effects.emit(RefundDetailEffect.Message("Refund status updated"))
        }
    }

    fun deleteRefund() {
        viewModelScope.launch {
            reminderRepository.deleteRulesForOwner(ReminderOwnerType.REFUND, refundId)
            reminderScheduler.cancelForOwner(refundId)
            refundRepository.deleteRefund(refundId)
            _effects.emit(RefundDetailEffect.Deleted)
        }
    }

    private suspend fun syncRemindersAfterChange(refund: Refund) {
        val latestReceipts = refundRepository.getReceiptsForRefund(refund.id)
        val status = deriveStatus(refund, latestReceipts)
        val isResolved = status == RefundLifecycleStatus.RECEIVED ||
            status == RefundLifecycleStatus.REJECTED ||
            status == RefundLifecycleStatus.CANCELLED
        if (isResolved) {
            reminderRepository.disableRulesForOwner(ReminderOwnerType.REFUND, refund.id)
            reminderScheduler.cancelForOwner(refund.id)
        } else {
            val prefs = settingsRepository.observePreferences().first()
            if (prefs.remindersEnabled) {
                val rules = buildReminderRules.forRefund(
                    refund, status, appClock.today(), prefs.preferredReminderHour, prefs.preferredReminderMinute, appClock.now(),
                )
                reminderRepository.replaceRulesForOwner(ReminderOwnerType.REFUND, refund.id, rules)
                reminderScheduler.reconcile(rules)
            }
        }
    }
}
