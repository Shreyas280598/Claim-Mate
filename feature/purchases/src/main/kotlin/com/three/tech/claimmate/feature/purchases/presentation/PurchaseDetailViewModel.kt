package com.three.tech.claimmate.feature.purchases.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.three.tech.claimmate.core.common.AppClock
import com.three.tech.claimmate.core.common.AppResult
import com.three.tech.claimmate.core.model.ActivityEntry
import com.three.tech.claimmate.core.model.ActivityOwnerType
import com.three.tech.claimmate.core.model.ActivityType
import com.three.tech.claimmate.core.model.Attachment
import com.three.tech.claimmate.core.model.AttachmentLink
import com.three.tech.claimmate.core.model.AttachmentOwnerType
import com.three.tech.claimmate.core.model.DerivedReturnDisplayStatus
import com.three.tech.claimmate.core.model.MaintenanceSchedule
import com.three.tech.claimmate.core.model.Purchase
import com.three.tech.claimmate.core.model.Refund
import com.three.tech.claimmate.core.model.ReminderOwnerType
import com.three.tech.claimmate.core.model.ReturnLifecycleStatus
import com.three.tech.claimmate.core.model.ReturnRecord
import com.three.tech.claimmate.core.model.Warranty
import com.three.tech.claimmate.core.model.WarrantyCoverageType
import com.three.tech.claimmate.core.model.WarrantyStatus
import com.three.tech.claimmate.domain.repository.ActivityRepository
import com.three.tech.claimmate.domain.repository.AttachmentRepository
import com.three.tech.claimmate.domain.repository.MaintenanceRepository
import com.three.tech.claimmate.domain.repository.PurchaseRepository
import com.three.tech.claimmate.domain.repository.RefundRepository
import com.three.tech.claimmate.domain.repository.ReminderRepository
import com.three.tech.claimmate.domain.repository.ReturnRepository
import com.three.tech.claimmate.domain.repository.SettingsRepository
import com.three.tech.claimmate.domain.repository.WarrantyRepository
import com.three.tech.claimmate.domain.service.PrivateFileStorage
import com.three.tech.claimmate.domain.service.ReminderScheduler
import com.three.tech.claimmate.domain.usecase.BuildReminderRulesUseCase
import com.three.tech.claimmate.domain.usecase.CalculateReturnEligibilityUseCase
import com.three.tech.claimmate.domain.usecase.CalculateWarrantyExpiryUseCase
import com.three.tech.claimmate.domain.usecase.CalculateWarrantyStatusUseCase
import com.three.tech.claimmate.domain.usecase.ValidateReturnTransitionUseCase
import com.three.tech.claimmate.feature.purchases.navigation.PurchaseDetailRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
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

data class WarrantyDisplayItem(
    val warranty: Warranty,
    val status: WarrantyStatus,
)

data class ReturnDisplayItem(
    val record: ReturnRecord,
    val derivedStatus: DerivedReturnDisplayStatus,
    val nextAllowed: Set<ReturnLifecycleStatus>,
)

data class PurchaseDetailUiState(
    val isLoading: Boolean = true,
    val purchase: Purchase? = null,
    val warranties: List<WarrantyDisplayItem> = emptyList(),
    val returns: List<ReturnDisplayItem> = emptyList(),
    val linkedRefunds: List<Refund> = emptyList(),
    val attachments: List<Attachment> = emptyList(),
    val maintenanceSchedules: List<MaintenanceSchedule> = emptyList(),
    val activities: List<ActivityEntry> = emptyList(),
    val message: String? = null,
)

sealed interface PurchaseDetailEffect {
    data object Deleted : PurchaseDetailEffect
    data class ShareAttachment(val contentUri: String, val mimeType: String, val displayName: String) : PurchaseDetailEffect
    data class Message(val text: String) : PurchaseDetailEffect
}

@HiltViewModel
class PurchaseDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val purchaseRepository: PurchaseRepository,
    private val warrantyRepository: WarrantyRepository,
    private val returnRepository: ReturnRepository,
    private val refundRepository: RefundRepository,
    private val attachmentRepository: AttachmentRepository,
    private val maintenanceRepository: MaintenanceRepository,
    private val activityRepository: ActivityRepository,
    private val reminderRepository: ReminderRepository,
    private val settingsRepository: SettingsRepository,
    private val fileStorage: PrivateFileStorage,
    private val reminderScheduler: ReminderScheduler,
    private val calculateWarrantyStatus: CalculateWarrantyStatusUseCase,
    private val calculateWarrantyExpiry: CalculateWarrantyExpiryUseCase,
    private val calculateReturnEligibility: CalculateReturnEligibilityUseCase,
    private val validateReturnTransition: ValidateReturnTransitionUseCase,
    private val buildReminderRules: BuildReminderRulesUseCase,
    private val appClock: AppClock,
) : ViewModel() {

    private val route: PurchaseDetailRoute = savedStateHandle.toRoute()
    val purchaseId: String = route.purchaseId

    private val _effects = MutableSharedFlow<PurchaseDetailEffect>()
    val effects: SharedFlow<PurchaseDetailEffect> = _effects.asSharedFlow()

    val uiState: StateFlow<PurchaseDetailUiState> = combine(
        purchaseRepository.observePurchase(purchaseId),
        warrantyRepository.observeWarrantiesForPurchase(purchaseId),
        returnRepository.observeReturnsForPurchase(purchaseId),
        refundRepository.observeRefundsForPurchase(purchaseId),
        attachmentRepository.observeAttachmentsForOwner(AttachmentOwnerType.PURCHASE, purchaseId),
        maintenanceRepository.observeSchedulesForPurchase(purchaseId),
        activityRepository.observeActivitiesForOwner(ActivityOwnerType.PURCHASE, purchaseId),
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val purchase = values[0] as Purchase?
        @Suppress("UNCHECKED_CAST")
        val warranties = values[1] as List<Warranty>
        @Suppress("UNCHECKED_CAST")
        val returns = values[2] as List<ReturnRecord>
        @Suppress("UNCHECKED_CAST")
        val refunds = values[3] as List<Refund>
        @Suppress("UNCHECKED_CAST")
        val attachments = values[4] as List<Attachment>
        @Suppress("UNCHECKED_CAST")
        val schedules = values[5] as List<MaintenanceSchedule>
        @Suppress("UNCHECKED_CAST")
        val activities = values[6] as List<ActivityEntry>

        val today = appClock.today()
        PurchaseDetailUiState(
            isLoading = false,
            purchase = purchase,
            warranties = warranties.map { WarrantyDisplayItem(it, calculateWarrantyStatus(it, today)) },
            returns = returns.map {
                ReturnDisplayItem(
                    record = it,
                    derivedStatus = calculateReturnEligibility(it, today),
                    nextAllowed = validateReturnTransition.nextAllowedStatuses(it.lifecycleStatus),
                )
            },
            linkedRefunds = refunds,
            attachments = attachments,
            maintenanceSchedules = schedules,
            activities = activities,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PurchaseDetailUiState(),
    )

    fun toggleArchive() {
        val current = uiState.value.purchase ?: return
        viewModelScope.launch {
            val now = appClock.now()
            val newArchivedAt = if (current.isArchived) null else now
            purchaseRepository.archivePurchase(current.id, newArchivedAt)
            if (newArchivedAt != null) {
                uiState.value.warranties.forEach { w ->
                    reminderRepository.disableRulesForOwner(ReminderOwnerType.WARRANTY, w.warranty.id)
                    reminderScheduler.cancelForOwner(w.warranty.id)
                }
                uiState.value.returns.forEach { r ->
                    reminderRepository.disableRulesForOwner(ReminderOwnerType.RETURN, r.record.id)
                    reminderScheduler.cancelForOwner(r.record.id)
                }
            }
            activityRepository.appendActivity(
                ActivityEntry(
                    id = UUID.randomUUID().toString(),
                    ownerType = ActivityOwnerType.PURCHASE,
                    ownerId = current.id,
                    type = if (newArchivedAt != null) ActivityType.ARCHIVED else ActivityType.RESTORED,
                    metadataJson = null,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
            _effects.emit(PurchaseDetailEffect.Message(if (newArchivedAt != null) "Archived purchase" else "Restored purchase"))
        }
    }

    fun deletePurchase(unlinkRefundsFirst: Boolean) {
        val current = uiState.value.purchase ?: return
        viewModelScope.launch {
            if (unlinkRefundsFirst) {
                refundRepository.unlinkPurchase(current.id)
            }
            uiState.value.warranties.forEach { w ->
                reminderRepository.deleteRulesForOwner(ReminderOwnerType.WARRANTY, w.warranty.id)
                reminderScheduler.cancelForOwner(w.warranty.id)
            }
            uiState.value.returns.forEach { r ->
                reminderRepository.deleteRulesForOwner(ReminderOwnerType.RETURN, r.record.id)
                reminderScheduler.cancelForOwner(r.record.id)
            }
            attachmentRepository.cleanupOwnerAttachments(AttachmentOwnerType.PURCHASE, current.id)
            purchaseRepository.deletePurchase(current.id)
            _effects.emit(PurchaseDetailEffect.Deleted)
        }
    }

    fun addWarranty(
        coverageType: WarrantyCoverageType,
        startDate: LocalDate?,
        durationMonths: Int?,
        explicitEndDate: LocalDate?,
        notes: String?,
    ) {
        viewModelScope.launch {
            val now = appClock.now()
            val computedEnd = explicitEndDate ?: if (startDate != null && durationMonths != null && durationMonths > 0) {
                when (val calc = calculateWarrantyExpiry(startDate, durationMonths)) {
                    is AppResult.Success -> calc.value
                    is AppResult.Error -> null
                }
            } else {
                null
            }
            val warranty = Warranty(
                id = UUID.randomUUID().toString(),
                purchaseId = purchaseId,
                coverageType = coverageType,
                confirmedStartDate = startDate,
                confirmedEndDate = computedEnd,
                durationMonths = durationMonths,
                notes = notes?.trim()?.ifEmpty { null },
                createdAt = now,
                updatedAt = now,
            )
            warrantyRepository.saveWarranty(warranty)
            val prefs = settingsRepository.observePreferences().first()
            if (prefs.remindersEnabled) {
                val rules = buildReminderRules.forWarranty(
                    warranty, appClock.today(), prefs.preferredReminderHour, prefs.preferredReminderMinute, now,
                )
                reminderRepository.replaceRulesForOwner(ReminderOwnerType.WARRANTY, warranty.id, rules)
                reminderScheduler.reconcile(rules)
            }
            _effects.emit(PurchaseDetailEffect.Message("Warranty saved"))
        }
    }

    fun deleteWarranty(warrantyId: String) {
        viewModelScope.launch {
            reminderRepository.deleteRulesForOwner(ReminderOwnerType.WARRANTY, warrantyId)
            reminderScheduler.cancelForOwner(warrantyId)
            warrantyRepository.deleteWarranty(warrantyId)
            _effects.emit(PurchaseDetailEffect.Message("Warranty removed"))
        }
    }

    fun addReturn(deadline: LocalDate?, policyNote: String?) {
        viewModelScope.launch {
            val now = appClock.now()
            val record = ReturnRecord(
                id = UUID.randomUUID().toString(),
                purchaseId = purchaseId,
                eligibilityDeadline = deadline,
                lifecycleStatus = ReturnLifecycleStatus.ELIGIBLE,
                policyNote = policyNote?.trim()?.ifEmpty { null },
                requestDate = null,
                pickupDate = null,
                returnedDate = null,
                notes = null,
                createdAt = now,
                updatedAt = now,
            )
            returnRepository.saveReturn(record)
            val prefs = settingsRepository.observePreferences().first()
            if (prefs.remindersEnabled) {
                val rules = buildReminderRules.forReturn(
                    record, appClock.today(), prefs.preferredReminderHour, prefs.preferredReminderMinute, now,
                )
                reminderRepository.replaceRulesForOwner(ReminderOwnerType.RETURN, record.id, rules)
                reminderScheduler.reconcile(rules)
            }
            _effects.emit(PurchaseDetailEffect.Message("Return record added"))
        }
    }

    fun transitionReturn(record: ReturnRecord, targetStatus: ReturnLifecycleStatus) {
        viewModelScope.launch {
            val validation = validateReturnTransition(record.lifecycleStatus, targetStatus)
            if (validation is AppResult.Error) {
                _effects.emit(PurchaseDetailEffect.Message("Transition not allowed."))
                return@launch
            }
            val now = appClock.now()
            val today = appClock.today()
            val updated = record.copy(
                lifecycleStatus = targetStatus,
                requestDate = if (targetStatus == ReturnLifecycleStatus.REQUESTED) record.requestDate ?: today else record.requestDate,
                pickupDate = if (targetStatus == ReturnLifecycleStatus.PICKUP_SCHEDULED) record.pickupDate ?: today else record.pickupDate,
                returnedDate = if (targetStatus == ReturnLifecycleStatus.RETURNED) record.returnedDate ?: today else record.returnedDate,
                updatedAt = now,
            )
            returnRepository.saveReturn(updated)
            if (targetStatus != ReturnLifecycleStatus.ELIGIBLE) {
                reminderRepository.disableRulesForOwner(ReminderOwnerType.RETURN, record.id)
                reminderScheduler.cancelForOwner(record.id)
            }
            activityRepository.appendActivity(
                ActivityEntry(
                    id = UUID.randomUUID().toString(),
                    ownerType = ActivityOwnerType.PURCHASE,
                    ownerId = purchaseId,
                    type = ActivityType.STATUS_CHANGED,
                    metadataJson = targetStatus.name,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
            _effects.emit(PurchaseDetailEffect.Message("Return marked ${targetStatus.name.lowercase().replace('_', ' ')}"))
        }
    }

    fun deleteReturn(returnId: String) {
        viewModelScope.launch {
            reminderRepository.deleteRulesForOwner(ReminderOwnerType.RETURN, returnId)
            reminderScheduler.cancelForOwner(returnId)
            returnRepository.deleteReturn(returnId)
        }
    }

    fun attachDocumentFromUri(sourceUri: String) {
        viewModelScope.launch {
            when (val staged = fileStorage.stageFromUri(sourceUri)) {
                is AppResult.Success -> {
                    val now = appClock.now()
                    val attachmentId = UUID.randomUUID().toString()
                    when (val promoted = fileStorage.promoteStagedFile(staged.value.stagingRelativePath, attachmentId)) {
                        is AppResult.Success -> {
                            attachmentRepository.saveAttachmentAndLink(
                                attachment = Attachment(
                                    id = attachmentId,
                                    relativePath = promoted.value,
                                    originalName = staged.value.originalName,
                                    mimeType = staged.value.mimeType,
                                    byteSize = staged.value.byteSize,
                                    contentHash = staged.value.contentHash,
                                    createdAt = now,
                                    updatedAt = now,
                                ),
                                link = AttachmentLink(
                                    id = UUID.randomUUID().toString(),
                                    attachmentId = attachmentId,
                                    ownerType = AttachmentOwnerType.PURCHASE,
                                    ownerId = purchaseId,
                                    createdAt = now,
                                    updatedAt = now,
                                ),
                            )
                            _effects.emit(PurchaseDetailEffect.Message("Document attached"))
                        }
                        is AppResult.Error -> _effects.emit(PurchaseDetailEffect.Message("Could not store attachment."))
                    }
                }
                is AppResult.Error -> _effects.emit(PurchaseDetailEffect.Message("Unsupported file or over 25 MB limit."))
            }
        }
    }

    fun shareAttachment(attachment: Attachment) {
        viewModelScope.launch {
            when (val uri = fileStorage.resolveShareableUri(attachment.relativePath)) {
                is AppResult.Success -> _effects.emit(
                    PurchaseDetailEffect.ShareAttachment(uri.value, attachment.mimeType, attachment.originalName),
                )
                is AppResult.Error -> _effects.emit(PurchaseDetailEffect.Message("File is missing or unreadable."))
            }
        }
    }

    fun removeAttachment(attachmentId: String) {
        viewModelScope.launch {
            attachmentRepository.unlinkAttachment(attachmentId, AttachmentOwnerType.PURCHASE, purchaseId)
            _effects.emit(PurchaseDetailEffect.Message("Attachment removed"))
        }
    }
}
