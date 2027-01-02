package com.three.tech.claimmate.feature.claims.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.three.tech.claimmate.core.common.AppClock
import com.three.tech.claimmate.core.common.AppResult
import com.three.tech.claimmate.core.model.Attachment
import com.three.tech.claimmate.core.model.AttachmentOwnerType
import com.three.tech.claimmate.core.model.ContactStatus
import com.three.tech.claimmate.core.model.FollowUpCategory
import com.three.tech.claimmate.core.model.FollowUpRecord
import com.three.tech.claimmate.core.model.Purchase
import com.three.tech.claimmate.core.model.Refund
import com.three.tech.claimmate.domain.repository.AttachmentRepository
import com.three.tech.claimmate.domain.repository.FollowUpRepository
import com.three.tech.claimmate.domain.repository.PurchaseRepository
import com.three.tech.claimmate.domain.repository.RefundRepository
import com.three.tech.claimmate.domain.service.PrivateFileStorage
import com.three.tech.claimmate.domain.usecase.CalculateOutstandingRefundUseCase
import com.three.tech.claimmate.domain.usecase.GenerateComplaintDraftUseCase
import com.three.tech.claimmate.feature.claims.navigation.ComplaintDraftRoute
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
import java.util.UUID
import javax.inject.Inject

data class ComplaintDraftUiState(
    val category: FollowUpCategory = FollowUpCategory.MISSING_REFUND,
    val recipientEmail: String = "",
    val requestedResolution: String = "",
    val description: String = "",
    val subject: String = "",
    val body: String = "",
    val availableAttachments: List<Attachment> = emptyList(),
    val selectedAttachmentIds: Set<String> = emptySet(),
    val purchase: Purchase? = null,
    val refund: Refund? = null,
    val outstandingFormatted: String? = null,
    val isLogging: Boolean = false,
)

sealed interface ComplaintDraftEffect {
    data class OpenShareSheet(
        val recipientEmail: String,
        val subject: String,
        val body: String,
        val attachmentUris: List<String>,
        val isEmailPreferred: Boolean,
    ) : ComplaintDraftEffect

    data class Message(val text: String) : ComplaintDraftEffect
}

@HiltViewModel
class ComplaintDraftViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val purchaseRepository: PurchaseRepository,
    private val refundRepository: RefundRepository,
    private val attachmentRepository: AttachmentRepository,
    private val followUpRepository: FollowUpRepository,
    private val fileStorage: PrivateFileStorage,
    private val calculateOutstanding: CalculateOutstandingRefundUseCase,
    private val generateDraft: GenerateComplaintDraftUseCase,
    private val appClock: AppClock,
) : ViewModel() {

    private val route: ComplaintDraftRoute = savedStateHandle.toRoute()

    private val _uiState = MutableStateFlow(ComplaintDraftUiState())
    val uiState: StateFlow<ComplaintDraftUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<ComplaintDraftEffect>()
    val effects: SharedFlow<ComplaintDraftEffect> = _effects.asSharedFlow()

    init {
        viewModelScope.launch {
            val refund = route.refundId?.let { refundRepository.getRefund(it) }
            val resolvedPurchaseId = route.purchaseId ?: refund?.purchaseId
            val purchase = resolvedPurchaseId?.let { purchaseRepository.getPurchase(it) }
            val outstandingFormatted = if (refund != null) {
                val receipts = refundRepository.getReceiptsForRefund(refund.id)
                calculateOutstanding(refund, receipts).format()
            } else {
                null
            }
            val attachments = if (purchase != null) {
                attachmentRepository.observeAttachmentsForOwner(AttachmentOwnerType.PURCHASE, purchase.id).first()
            } else {
                emptyList()
            }
            val defaultCategory = when {
                refund != null -> FollowUpCategory.MISSING_REFUND
                else -> FollowUpCategory.REJECTED_WARRANTY
            }
            val draft = generateDraft(
                category = defaultCategory,
                purchase = purchase,
                refund = refund,
                outstandingFormatted = outstandingFormatted,
                requestedResolution = "",
                description = "",
                today = appClock.today(),
            )
            _uiState.update {
                it.copy(
                    category = defaultCategory,
                    purchase = purchase,
                    refund = refund,
                    outstandingFormatted = outstandingFormatted,
                    availableAttachments = attachments,
                    subject = draft.subject,
                    body = draft.body,
                )
            }
        }
    }

    fun selectCategory(category: FollowUpCategory) {
        _uiState.update { it.copy(category = category) }
        regenerateDraft()
    }

    fun updateRecipient(v: String) = _uiState.update { it.copy(recipientEmail = v) }
    fun updateResolution(v: String) = _uiState.update { it.copy(requestedResolution = v) }
    fun updateDescription(v: String) = _uiState.update { it.copy(description = v) }
    fun updateSubject(v: String) = _uiState.update { it.copy(subject = v) }
    fun updateBody(v: String) = _uiState.update { it.copy(body = v) }

    fun toggleAttachment(id: String) {
        _uiState.update { state ->
            val updated = if (id in state.selectedAttachmentIds) {
                state.selectedAttachmentIds - id
            } else {
                state.selectedAttachmentIds + id
            }
            state.copy(selectedAttachmentIds = updated)
        }
    }

    fun regenerateDraft() {
        val state = _uiState.value
        val draft = generateDraft(
            category = state.category,
            purchase = state.purchase,
            refund = state.refund,
            outstandingFormatted = state.outstandingFormatted,
            requestedResolution = state.requestedResolution,
            description = state.description,
            today = appClock.today(),
        )
        _uiState.update { it.copy(subject = draft.subject, body = draft.body) }
    }

    fun shareDraft(preferEmail: Boolean) {
        val state = _uiState.value
        viewModelScope.launch {
            val uris = state.availableAttachments
                .filter { it.id in state.selectedAttachmentIds }
                .mapNotNull { attachment ->
                    when (val resolved = fileStorage.resolveShareableUri(attachment.relativePath)) {
                        is AppResult.Success -> resolved.value
                        is AppResult.Error -> null
                    }
                }
            _effects.emit(
                ComplaintDraftEffect.OpenShareSheet(
                    recipientEmail = state.recipientEmail.trim(),
                    subject = state.subject,
                    body = state.body,
                    attachmentUris = uris,
                    isEmailPreferred = preferEmail,
                ),
            )
        }
    }

    fun logFollowUp(status: ContactStatus) {
        val state = _uiState.value
        if (state.isLogging) return
        _uiState.update { it.copy(isLogging = true) }
        viewModelScope.launch {
            val now = appClock.now()
            val entry = FollowUpRecord(
                id = UUID.randomUUID().toString(),
                refundId = state.refund?.id,
                purchaseId = state.purchase?.id,
                category = state.category,
                requestedResolution = state.requestedResolution.trim().ifEmpty { null },
                subject = state.subject.trim().ifEmpty { "Follow-up" },
                notes = state.description.trim().ifEmpty { null },
                contactDate = appClock.today(),
                contactStatus = status,
                createdAt = now,
                updatedAt = now,
            )
            followUpRepository.recordFollowUp(entry)
            _uiState.update { it.copy(isLogging = false) }
            _effects.emit(ComplaintDraftEffect.Message("Follow-up logged locally"))
        }
    }
}
