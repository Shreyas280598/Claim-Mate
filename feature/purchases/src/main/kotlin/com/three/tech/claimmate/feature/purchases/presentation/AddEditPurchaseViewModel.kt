package com.three.tech.claimmate.feature.purchases.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.three.tech.claimmate.core.common.AppClock
import com.three.tech.claimmate.core.common.AppResult
import com.three.tech.claimmate.core.common.DomainError
import com.three.tech.claimmate.core.common.Money
import com.three.tech.claimmate.core.model.ActivityEntry
import com.three.tech.claimmate.core.model.ActivityOwnerType
import com.three.tech.claimmate.core.model.ActivityType
import com.three.tech.claimmate.core.model.Attachment
import com.three.tech.claimmate.core.model.AttachmentLink
import com.three.tech.claimmate.core.model.AttachmentOwnerType
import com.three.tech.claimmate.core.model.Purchase
import com.three.tech.claimmate.core.model.ReminderOwnerType
import com.three.tech.claimmate.core.model.ReturnLifecycleStatus
import com.three.tech.claimmate.core.model.ReturnRecord
import com.three.tech.claimmate.core.model.Warranty
import com.three.tech.claimmate.core.model.WarrantyCoverageType
import com.three.tech.claimmate.domain.repository.ActivityRepository
import com.three.tech.claimmate.domain.repository.AttachmentRepository
import com.three.tech.claimmate.domain.repository.PurchaseRepository
import com.three.tech.claimmate.domain.repository.ReminderRepository
import com.three.tech.claimmate.domain.repository.ReturnRepository
import com.three.tech.claimmate.domain.repository.SettingsRepository
import com.three.tech.claimmate.domain.repository.WarrantyRepository
import com.three.tech.claimmate.domain.service.OcrExtractionResult
import com.three.tech.claimmate.domain.service.OcrService
import com.three.tech.claimmate.domain.service.PrivateFileStorage
import com.three.tech.claimmate.domain.service.ReminderScheduler
import com.three.tech.claimmate.domain.service.StagedFile
import com.three.tech.claimmate.domain.usecase.BuildReminderRulesUseCase
import com.three.tech.claimmate.feature.purchases.navigation.AddPurchaseRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

data class AddEditPurchaseUiState(
    val isEditing: Boolean = false,
    val isLoading: Boolean = false,
    val name: String = "",
    val purchaseDate: LocalDate = LocalDate.now(),
    val amountText: String = "",
    val currencyCode: String = Money.defaultCurrencyCode(),
    val retailer: String = "",
    val category: String = "",
    val brand: String = "",
    val model: String = "",
    val serialNumber: String = "",
    val orderReference: String = "",
    val invoiceNumber: String = "",
    val notes: String = "",
    val confirmedWarrantyEndDate: LocalDate? = null,
    val confirmedReturnDeadline: LocalDate? = null,
    val stagedFiles: List<StagedFile> = emptyList(),
    val duplicateWarning: String? = null,
    val isScanningOcr: Boolean = false,
    val ocrResult: OcrExtractionResult? = null,
    val ocrErrorMessage: String? = null,
    val nameError: String? = null,
    val amountError: String? = null,
    val errorMessage: String? = null,
    val isSaving: Boolean = false,
)

sealed interface AddEditPurchaseEffect {
    data class Saved(val purchaseId: String) : AddEditPurchaseEffect
    data object Cancelled : AddEditPurchaseEffect
}

@HiltViewModel
class AddEditPurchaseViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val purchaseRepository: PurchaseRepository,
    private val warrantyRepository: WarrantyRepository,
    private val returnRepository: ReturnRepository,
    private val attachmentRepository: AttachmentRepository,
    private val activityRepository: ActivityRepository,
    private val reminderRepository: ReminderRepository,
    private val settingsRepository: SettingsRepository,
    private val fileStorage: PrivateFileStorage,
    private val ocrService: OcrService,
    private val reminderScheduler: ReminderScheduler,
    private val buildReminderRules: BuildReminderRulesUseCase,
    private val appClock: AppClock,
) : ViewModel() {

    private val route: AddPurchaseRoute = savedStateHandle.toRoute()
    private val editPurchaseId: String? = route.editPurchaseId
    private var ocrJob: Job? = null
    private var tempCapturePath: String? = null

    private val _uiState = MutableStateFlow(
        AddEditPurchaseUiState(
            isEditing = editPurchaseId != null,
            purchaseDate = appClock.today(),
            currencyCode = Money.defaultCurrencyCode(),
        ),
    )
    val uiState: StateFlow<AddEditPurchaseUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<AddEditPurchaseEffect>()
    val effects: SharedFlow<AddEditPurchaseEffect> = _effects.asSharedFlow()

    init {
        viewModelScope.launch {
            val prefs = settingsRepository.observePreferences().first()
            prefs.defaultCurrencyCode?.let { defaultCode ->
                if (editPurchaseId == null) {
                    _uiState.update { it.copy(currencyCode = defaultCode) }
                }
            }
            if (editPurchaseId != null) {
                loadExisting(editPurchaseId)
            }
            route.sharedUri?.let { uriString ->
                importFromUri(uriString)
            }
        }
    }

    private suspend fun loadExisting(id: String) {
        _uiState.update { it.copy(isLoading = true) }
        val existing = purchaseRepository.getPurchase(id)
        if (existing == null) {
            _uiState.update { it.copy(isLoading = false, errorMessage = "Purchase not found.") }
            return
        }
        val fractionDigits = existing.amount?.let { Money.fractionDigits(it.currencyCode) } ?: 2
        val amountDisplay = existing.amount?.let { money ->
            java.math.BigDecimal.valueOf(money.amountMinor).movePointLeft(fractionDigits).toPlainString()
        }.orEmpty()
        _uiState.update {
            it.copy(
                isLoading = false,
                name = existing.name,
                purchaseDate = existing.purchaseDate,
                amountText = amountDisplay,
                currencyCode = existing.amount?.currencyCode ?: it.currencyCode,
                retailer = existing.retailer.orEmpty(),
                category = existing.category.orEmpty(),
                brand = existing.brand.orEmpty(),
                model = existing.model.orEmpty(),
                serialNumber = existing.serialNumber.orEmpty(),
                orderReference = existing.orderReference.orEmpty(),
                invoiceNumber = existing.invoiceNumber.orEmpty(),
                notes = existing.notes.orEmpty(),
            )
        }
    }

    fun updateName(value: String) = _uiState.update { it.copy(name = value, nameError = null) }
    fun updateDate(value: LocalDate?) = value?.let { date -> _uiState.update { it.copy(purchaseDate = date) } }
    fun updateAmount(value: String) = _uiState.update { it.copy(amountText = value, amountError = null) }
    fun updateCurrency(value: String) = _uiState.update { it.copy(currencyCode = value, amountError = null) }
    fun updateRetailer(value: String) = _uiState.update { it.copy(retailer = value) }
    fun updateCategory(value: String) = _uiState.update { it.copy(category = value) }
    fun updateBrand(value: String) = _uiState.update { it.copy(brand = value) }
    fun updateModel(value: String) = _uiState.update { it.copy(model = value) }
    fun updateSerial(value: String) = _uiState.update { it.copy(serialNumber = value) }
    fun updateOrderRef(value: String) = _uiState.update { it.copy(orderReference = value) }
    fun updateInvoiceNo(value: String) = _uiState.update { it.copy(invoiceNumber = value) }
    fun updateNotes(value: String) = _uiState.update { it.copy(notes = value) }
    fun updateWarrantyEnd(value: LocalDate?) = _uiState.update { it.copy(confirmedWarrantyEndDate = value) }
    fun updateReturnDeadline(value: LocalDate?) = _uiState.update { it.copy(confirmedReturnDeadline = value) }
    fun dismissError() = _uiState.update { it.copy(errorMessage = null, ocrErrorMessage = null) }

    suspend fun prepareCameraCaptureUri(): String? {
        return when (val result = fileStorage.createTempCaptureFile()) {
            is AppResult.Success -> {
                tempCapturePath = result.value.first
                result.value.second
            }
            is AppResult.Error -> {
                _uiState.update { it.copy(errorMessage = "Could not prepare camera file.") }
                null
            }
        }
    }

    fun onCameraCaptureResult(captured: Boolean) {
        val path = tempCapturePath ?: return
        tempCapturePath = null
        viewModelScope.launch {
            if (!captured) {
                fileStorage.deleteRelativePath(path)
                return@launch
            }
            when (val staged = fileStorage.finalizeTempCapture(path)) {
                is AppResult.Success -> handleStagedFile(staged.value)
                is AppResult.Error -> _uiState.update {
                    it.copy(errorMessage = "Could not read captured photo.")
                }
            }
        }
    }

    fun importFromUri(sourceUri: String) {
        viewModelScope.launch {
            when (val staged = fileStorage.stageFromUri(sourceUri)) {
                is AppResult.Success -> handleStagedFile(staged.value)
                is AppResult.Error -> _uiState.update {
                    it.copy(errorMessage = "Unsupported or unreadable file. Max 25 MB (PDF, JPG, PNG, WebP).")
                }
            }
        }
    }

    private suspend fun handleStagedFile(file: StagedFile) {
        val duplicateNote = file.contentHash?.let { hash ->
            val existing = attachmentRepository.findByContentHash(hash)
            if (existing.isNotEmpty()) {
                "A matching file (${existing.first().originalName}) is already saved. You can still attach it."
            } else {
                null
            }
        }
        _uiState.update {
            it.copy(
                stagedFiles = it.stagedFiles + file,
                duplicateWarning = duplicateNote ?: it.duplicateWarning,
                ocrErrorMessage = null,
            )
        }
        runOcr(file)
    }

    fun runOcr(file: StagedFile) {
        ocrJob?.cancel()
        ocrJob = viewModelScope.launch {
            _uiState.update { it.copy(isScanningOcr = true, ocrErrorMessage = null) }
            when (val result = ocrService.extractText(file.stagingRelativePath, file.mimeType)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(isScanningOcr = false, ocrResult = result.value)
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(
                        isScanningOcr = false,
                        ocrErrorMessage = "Could not read text on-device. File is kept attached—enter details manually.",
                    )
                }
            }
        }
    }

    fun cancelOcr() {
        ocrJob?.cancel()
        _uiState.update { it.copy(isScanningOcr = false) }
    }

    fun applyOcrSuggestions() {
        val ocr = _uiState.value.ocrResult ?: return
        _uiState.update { state ->
            state.copy(
                retailer = state.retailer.ifBlank { ocr.candidateMerchant.orEmpty() },
                invoiceNumber = state.invoiceNumber.ifBlank { ocr.candidateInvoiceNumber.orEmpty() },
                orderReference = state.orderReference.ifBlank { ocr.candidateOrderReference.orEmpty() },
                purchaseDate = ocr.candidatePurchaseDate ?: state.purchaseDate,
                amountText = state.amountText.ifBlank { ocr.candidateAmountText.orEmpty() },
                currencyCode = ocr.candidateCurrencyCode ?: state.currencyCode,
                ocrResult = null,
            )
        }
    }

    fun dismissOcrSuggestions() = _uiState.update { it.copy(ocrResult = null) }

    fun removeStagedFile(file: StagedFile) {
        viewModelScope.launch {
            fileStorage.deleteRelativePath(file.stagingRelativePath)
            _uiState.update { it.copy(stagedFiles = it.stagedFiles - file) }
        }
    }

    fun cancelAndCleanup() {
        ocrJob?.cancel()
        viewModelScope.launch {
            _uiState.value.stagedFiles.forEach { fileStorage.deleteRelativePath(it.stagingRelativePath) }
            _effects.emit(AddEditPurchaseEffect.Cancelled)
        }
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving) return

        val trimmedName = state.name.trim()
        if (trimmedName.isEmpty()) {
            _uiState.update { it.copy(nameError = "Product name is required") }
            return
        }

        val parsedMoney: Money? = if (state.amountText.isNotBlank()) {
            when (val parsed = Money.parseMajorToMinor(state.amountText, state.currencyCode)) {
                is AppResult.Success -> {
                    if (parsed.value.amountMinor < 0L) {
                        _uiState.update { it.copy(amountError = "Amount cannot be negative") }
                        return
                    }
                    parsed.value
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(amountError = "Enter a valid amount for ${state.currencyCode}") }
                    return
                }
            }
        } else {
            null
        }

        _uiState.update { it.copy(isSaving = true, errorMessage = null) }

        viewModelScope.launch {
            val now = appClock.now()
            val purchaseId = editPurchaseId ?: UUID.randomUUID().toString()
            val purchase = Purchase(
                id = purchaseId,
                name = trimmedName,
                purchaseDate = state.purchaseDate,
                amount = parsedMoney,
                retailer = state.retailer.trim().ifEmpty { null },
                category = state.category.trim().ifEmpty { null },
                brand = state.brand.trim().ifEmpty { null },
                model = state.model.trim().ifEmpty { null },
                serialNumber = state.serialNumber.trim().ifEmpty { null },
                orderReference = state.orderReference.trim().ifEmpty { null },
                invoiceNumber = state.invoiceNumber.trim().ifEmpty { null },
                notes = state.notes.trim().ifEmpty { null },
                archivedAt = null,
                createdAt = now,
                updatedAt = now,
            )

            val saveResult = if (editPurchaseId == null) {
                purchaseRepository.createPurchase(purchase)
            } else {
                purchaseRepository.updatePurchase(purchase)
            }

            if (saveResult is AppResult.Error) {
                _uiState.update { it.copy(isSaving = false, errorMessage = mapError(saveResult.error)) }
                return@launch
            }

            // Promote & link any staged documents
            state.stagedFiles.forEach { staged ->
                val attachmentId = UUID.randomUUID().toString()
                when (val promoted = fileStorage.promoteStagedFile(staged.stagingRelativePath, attachmentId)) {
                    is AppResult.Success -> {
                        val attachment = Attachment(
                            id = attachmentId,
                            relativePath = promoted.value,
                            originalName = staged.originalName,
                            mimeType = staged.mimeType,
                            byteSize = staged.byteSize,
                            contentHash = staged.contentHash,
                            createdAt = now,
                            updatedAt = now,
                        )
                        val link = AttachmentLink(
                            id = UUID.randomUUID().toString(),
                            attachmentId = attachmentId,
                            ownerType = AttachmentOwnerType.PURCHASE,
                            ownerId = purchaseId,
                            createdAt = now,
                            updatedAt = now,
                        )
                        attachmentRepository.saveAttachmentAndLink(attachment, link)
                    }
                    is AppResult.Error -> Unit
                }
            }

            // Save optional confirmed warranty & return deadline on creation
            val prefs = settingsRepository.observePreferences().first()
            val today = appClock.today()
            if (editPurchaseId == null) {
                state.confirmedWarrantyEndDate?.let { endDate ->
                    val warranty = Warranty(
                        id = UUID.randomUUID().toString(),
                        purchaseId = purchaseId,
                        coverageType = WarrantyCoverageType.MANUFACTURER,
                        confirmedStartDate = state.purchaseDate,
                        confirmedEndDate = endDate,
                        durationMonths = null,
                        notes = null,
                        createdAt = now,
                        updatedAt = now,
                    )
                    warrantyRepository.saveWarranty(warranty)
                    if (prefs.remindersEnabled) {
                        val rules = buildReminderRules.forWarranty(
                            warranty, today, prefs.preferredReminderHour, prefs.preferredReminderMinute, now,
                        )
                        reminderRepository.replaceRulesForOwner(ReminderOwnerType.WARRANTY, warranty.id, rules)
                        reminderScheduler.reconcile(rules)
                    }
                }
                state.confirmedReturnDeadline?.let { deadline ->
                    val returnRecord = ReturnRecord(
                        id = UUID.randomUUID().toString(),
                        purchaseId = purchaseId,
                        eligibilityDeadline = deadline,
                        lifecycleStatus = ReturnLifecycleStatus.ELIGIBLE,
                        policyNote = null,
                        requestDate = null,
                        pickupDate = null,
                        returnedDate = null,
                        notes = null,
                        createdAt = now,
                        updatedAt = now,
                    )
                    returnRepository.saveReturn(returnRecord)
                    if (prefs.remindersEnabled) {
                        val rules = buildReminderRules.forReturn(
                            returnRecord, today, prefs.preferredReminderHour, prefs.preferredReminderMinute, now,
                        )
                        reminderRepository.replaceRulesForOwner(ReminderOwnerType.RETURN, returnRecord.id, rules)
                        reminderScheduler.reconcile(rules)
                    }
                }
            }

            activityRepository.appendActivity(
                ActivityEntry(
                    id = UUID.randomUUID().toString(),
                    ownerType = ActivityOwnerType.PURCHASE,
                    ownerId = purchaseId,
                    type = if (editPurchaseId == null) ActivityType.CREATED else ActivityType.UPDATED,
                    metadataJson = null,
                    createdAt = now,
                    updatedAt = now,
                ),
            )

            _uiState.update { it.copy(isSaving = false) }
            _effects.emit(AddEditPurchaseEffect.Saved(purchaseId))
        }
    }

    private fun mapError(error: DomainError): String = when (error) {
        DomainError.NotFound -> "Purchase not found."
        else -> "Could not save purchase. Please try again."
    }
}
