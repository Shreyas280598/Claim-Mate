package com.three.tech.claimmate.feature.refunds.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.three.tech.claimmate.core.common.AppClock
import com.three.tech.claimmate.core.common.AppResult
import com.three.tech.claimmate.core.common.Money
import com.three.tech.claimmate.core.model.Refund
import com.three.tech.claimmate.core.model.RefundLifecycleOverride
import com.three.tech.claimmate.core.model.ReminderOwnerType
import com.three.tech.claimmate.domain.repository.RefundRepository
import com.three.tech.claimmate.domain.repository.ReminderRepository
import com.three.tech.claimmate.domain.repository.SettingsRepository
import com.three.tech.claimmate.domain.service.ReminderScheduler
import com.three.tech.claimmate.domain.usecase.BuildReminderRulesUseCase
import com.three.tech.claimmate.domain.usecase.DeriveRefundStatusUseCase
import com.three.tech.claimmate.feature.refunds.navigation.AddRefundRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

data class AddEditRefundUiState(
    val isEditing: Boolean = false,
    val isLoading: Boolean = false,
    val merchant: String = "",
    val amountText: String = "",
    val currencyCode: String = Money.defaultCurrencyCode(),
    val requestDate: LocalDate = LocalDate.now(),
    val expectedDate: LocalDate? = null,
    val orderReference: String = "",
    val refundReference: String = "",
    val notes: String = "",
    val merchantError: String? = null,
    val amountError: String? = null,
    val errorMessage: String? = null,
    val isSaving: Boolean = false,
)

sealed interface AddEditRefundEffect {
    data class Saved(val refundId: String) : AddEditRefundEffect
}

@HiltViewModel
class AddEditRefundViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val refundRepository: RefundRepository,
    private val reminderRepository: ReminderRepository,
    private val settingsRepository: SettingsRepository,
    private val reminderScheduler: ReminderScheduler,
    private val buildReminderRules: BuildReminderRulesUseCase,
    private val deriveStatus: DeriveRefundStatusUseCase,
    private val appClock: AppClock,
) : ViewModel() {

    private val route: AddRefundRoute = savedStateHandle.toRoute()
    private val editRefundId = route.editRefundId

    private val _uiState = MutableStateFlow(
        AddEditRefundUiState(
            isEditing = editRefundId != null,
            merchant = route.merchant.orEmpty(),
            requestDate = appClock.today(),
            currencyCode = Money.defaultCurrencyCode(),
        ),
    )
    val uiState: StateFlow<AddEditRefundUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<AddEditRefundEffect>()
    val effects: SharedFlow<AddEditRefundEffect> = _effects.asSharedFlow()

    private var existingOverride: RefundLifecycleOverride = RefundLifecycleOverride.NONE
    private var linkedPurchaseId: String? = route.purchaseId
    private var linkedReturnId: String? = route.returnId

    init {
        viewModelScope.launch {
            val prefs = settingsRepository.observePreferences().first()
            prefs.defaultCurrencyCode?.let { code ->
                if (editRefundId == null) _uiState.update { it.copy(currencyCode = code) }
            }
            if (editRefundId != null) {
                _uiState.update { it.copy(isLoading = true) }
                val existing = refundRepository.getRefund(editRefundId)
                if (existing != null) {
                    existingOverride = existing.lifecycleOverride
                    linkedPurchaseId = existing.purchaseId
                    linkedReturnId = existing.returnId
                    val digits = Money.fractionDigits(existing.expectedAmount.currencyCode)
                    val amt = BigDecimal.valueOf(existing.expectedAmount.amountMinor).movePointLeft(digits).toPlainString()
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            merchant = existing.merchant,
                            amountText = amt,
                            currencyCode = existing.expectedAmount.currencyCode,
                            requestDate = existing.requestDate,
                            expectedDate = existing.expectedDate,
                            orderReference = existing.orderReference.orEmpty(),
                            refundReference = existing.refundReference.orEmpty(),
                            notes = existing.notes.orEmpty(),
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "Refund not found.") }
                }
            }
        }
    }

    fun updateMerchant(v: String) = _uiState.update { it.copy(merchant = v, merchantError = null) }
    fun updateAmount(v: String) = _uiState.update { it.copy(amountText = v, amountError = null) }
    fun updateCurrency(v: String) = _uiState.update { it.copy(currencyCode = v, amountError = null) }
    fun updateRequestDate(v: LocalDate?) = v?.let { d -> _uiState.update { it.copy(requestDate = d) } }
    fun updateExpectedDate(v: LocalDate?) = _uiState.update { it.copy(expectedDate = v) }
    fun updateOrderRef(v: String) = _uiState.update { it.copy(orderReference = v) }
    fun updateRefundRef(v: String) = _uiState.update { it.copy(refundReference = v) }
    fun updateNotes(v: String) = _uiState.update { it.copy(notes = v) }

    fun save() {
        val state = _uiState.value
        if (state.isSaving) return

        val merchant = state.merchant.trim()
        if (merchant.isEmpty()) {
            _uiState.update { it.copy(merchantError = "Merchant name is required") }
            return
        }
        val money = when (val parsed = Money.parseMajorToMinor(state.amountText, state.currencyCode)) {
            is AppResult.Success -> {
                if (parsed.value.amountMinor <= 0L) {
                    _uiState.update { it.copy(amountError = "Expected refund must be positive") }
                    return
                }
                parsed.value
            }
            is AppResult.Error -> {
                _uiState.update { it.copy(amountError = "Enter a valid amount for ${state.currencyCode}") }
                return
            }
        }

        _uiState.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            val now = appClock.now()
            val refundId = editRefundId ?: UUID.randomUUID().toString()
            val refund = Refund(
                id = refundId,
                purchaseId = linkedPurchaseId,
                returnId = linkedReturnId,
                merchant = merchant,
                expectedAmount = money,
                requestDate = state.requestDate,
                expectedDate = state.expectedDate,
                lifecycleOverride = existingOverride,
                orderReference = state.orderReference.trim().ifEmpty { null },
                refundReference = state.refundReference.trim().ifEmpty { null },
                notes = state.notes.trim().ifEmpty { null },
                createdAt = now,
                updatedAt = now,
            )

            val result = if (editRefundId == null) {
                refundRepository.createRefund(refund)
            } else {
                refundRepository.updateRefund(refund)
            }

            if (result is AppResult.Error) {
                _uiState.update { it.copy(isSaving = false, errorMessage = "Could not save refund.") }
                return@launch
            }

            val prefs = settingsRepository.observePreferences().first()
            val receipts = refundRepository.getReceiptsForRefund(refundId)
            val status = deriveStatus(refund, receipts)
            if (prefs.remindersEnabled) {
                val rules = buildReminderRules.forRefund(
                    refund, status, appClock.today(), prefs.preferredReminderHour, prefs.preferredReminderMinute, now,
                )
                reminderRepository.replaceRulesForOwner(ReminderOwnerType.REFUND, refundId, rules)
                reminderScheduler.cancelForOwner(refundId)
                if (rules.isNotEmpty()) reminderScheduler.reconcile(rules)
            }

            _uiState.update { it.copy(isSaving = false) }
            _effects.emit(AddEditRefundEffect.Saved(refundId))
        }
    }
}
