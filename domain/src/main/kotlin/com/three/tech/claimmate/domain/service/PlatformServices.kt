package com.three.tech.claimmate.domain.service

import com.three.tech.claimmate.core.common.AppResult
import com.three.tech.claimmate.core.model.ReminderRule
import java.time.LocalDate

data class StagedFile(
    val stagingRelativePath: String,
    val originalName: String,
    val mimeType: String,
    val byteSize: Long,
    val contentHash: String?,
)

data class OcrExtractionResult(
    val rawText: String,
    val candidateMerchant: String? = null,
    val candidateInvoiceNumber: String? = null,
    val candidateOrderReference: String? = null,
    val candidatePurchaseDate: LocalDate? = null,
    val candidateAmountText: String? = null,
    val candidateCurrencyCode: String? = null,
)

/**
 * On-device text extraction contract (implemented in :core:platform using bundled ML Kit).
 */
interface OcrService {
    suspend fun extractText(relativePath: String, mimeType: String): AppResult<OcrExtractionResult>
}

/**
 * PDF page count and rendering contract.
 */
interface PdfDocumentService {
    suspend fun pageCount(relativePath: String): AppResult<Int>
}

/**
 * App-private attachment storage with staged imports, URI sharing and orphan cleanup.
 */
interface PrivateFileStorage {
    suspend fun stageFromUri(sourceUri: String): AppResult<StagedFile>
    suspend fun createTempCaptureFile(): AppResult<Pair<String, String>> // (relativePath, contentUri)
    suspend fun finalizeTempCapture(relativePath: String): AppResult<StagedFile>
    suspend fun promoteStagedFile(stagingRelativePath: String, targetId: String): AppResult<String>
    suspend fun resolveShareableUri(relativePath: String): AppResult<String>
    suspend fun fileExists(relativePath: String): Boolean
    suspend fun deleteRelativePath(relativePath: String): AppResult<Unit>
    suspend fun deleteStagingFiles(): AppResult<Unit>
    suspend fun deleteAllManagedFiles(): AppResult<Unit>
}

/**
 * Native local notification scheduler contract (implemented via WorkManager).
 */
interface ReminderScheduler {
    fun hasNotificationPermission(): Boolean
    suspend fun reconcile(rules: List<ReminderRule>): AppResult<Unit>
    suspend fun cancelForOwner(ownerId: String): AppResult<Unit>
    suspend fun cancelAll(): AppResult<Unit>
}

/**
 * User-initiated JSON + attachment ZIP export contract.
 */
interface ExportService {
    suspend fun exportAllData(targetUri: String): AppResult<Int>
}
