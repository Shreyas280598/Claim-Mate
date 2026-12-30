package com.three.tech.claimmate.domain.service

import com.three.tech.claimmate.core.common.AppResult
import com.three.tech.claimmate.core.model.ReminderRule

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
)

/**
 * On-device text extraction contract (implemented in :core:platform using bundled ML Kit).
 */
interface OcrService {
    suspend fun extractText(relativePath: String, mimeType: String): AppResult<OcrExtractionResult>
}

/**
 * PDF page count and bitmap/text extraction contract.
 */
interface PdfDocumentService {
    suspend fun extractEmbeddedText(relativePath: String): AppResult<String>
    suspend fun pageCount(relativePath: String): AppResult<Int>
}

/**
 * App-private attachment storage with staged imports and orphan cleanup.
 */
interface PrivateFileStorage {
    suspend fun stageFromUri(sourceUri: String): AppResult<StagedFile>
    suspend fun promoteStagedFile(stagingRelativePath: String, targetId: String): AppResult<String>
    suspend fun deleteRelativePath(relativePath: String): AppResult<Unit>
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
 * User-initiated JSON and attachment export contract.
 */
interface ExportService {
    suspend fun exportAllData(targetUri: String): AppResult<Unit>
}
