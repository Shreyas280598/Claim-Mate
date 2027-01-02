package com.three.tech.claimmate.core.platform

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.three.tech.claimmate.core.common.AppDispatchers
import com.three.tech.claimmate.core.common.AppResult
import com.three.tech.claimmate.core.common.DomainError
import com.three.tech.claimmate.core.common.StorageReason
import com.three.tech.claimmate.core.common.runCatchingDomain
import com.three.tech.claimmate.domain.service.OcrExtractionResult
import com.three.tech.claimmate.domain.service.OcrService
import com.three.tech.claimmate.domain.service.PdfDocumentService
import com.three.tech.claimmate.domain.usecase.ParseInvoiceTextUseCase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.coroutineContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Singleton
class PdfDocumentServiceImpl @Inject constructor(
    private val fileStorage: PrivateFileStorageImpl,
    private val dispatchers: AppDispatchers,
) : PdfDocumentService {

    override suspend fun pageCount(relativePath: String): AppResult<Int> = withContext(dispatchers.io) {
        val file = fileStorage.resolveSafeFile(relativePath)
            ?: return@withContext AppResult.Error(DomainError.Storage(StorageReason.CORRUPTED_OR_MISSING))
        runCatchingDomain(mapError = { DomainError.Storage(StorageReason.CORRUPTED_OR_MISSING) }) {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    renderer.pageCount
                }
            }
        }
    }
}

/**
 * Bundled on-device ML Kit text recognizer. Never sends document content off-device.
 * Processes images directly and PDFs incrementally (up to [MAX_PDF_PAGES] pages) with bounded bitmaps.
 */
@Singleton
class MlKitOcrService @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fileStorage: PrivateFileStorageImpl,
    private val parseInvoiceText: ParseInvoiceTextUseCase,
    private val dispatchers: AppDispatchers,
) : OcrService {

    override suspend fun extractText(
        relativePath: String,
        mimeType: String,
    ): AppResult<OcrExtractionResult> = withContext(dispatchers.io) {
        val file = fileStorage.resolveSafeFile(relativePath)
            ?: return@withContext AppResult.Error(DomainError.Storage(StorageReason.CORRUPTED_OR_MISSING))
        if (!file.exists()) {
            return@withContext AppResult.Error(DomainError.Storage(StorageReason.CORRUPTED_OR_MISSING))
        }

        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            val rawText = if (mimeType.equals("application/pdf", ignoreCase = true)) {
                extractPdfText(file, recognizer)
            } else {
                extractImageText(file, recognizer)
            }
            AppResult.Success(parseInvoiceText(rawText))
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            AppResult.Error(DomainError.Unexpected)
        } finally {
            recognizer.close()
        }
    }

    private suspend fun extractImageText(
        file: File,
        recognizer: com.google.mlkit.vision.text.TextRecognizer,
    ): String {
        val bitmap = decodeBoundedBitmap(file, MAX_IMAGE_DIM)
        if (bitmap != null) {
            return try {
                recognizeBitmap(recognizer, bitmap)
            } finally {
                bitmap.recycle()
            }
        }
        val image = InputImage.fromFilePath(context, Uri.fromFile(file))
        return suspendCancellableCoroutine { cont ->
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    if (cont.isActive) cont.resume(result.text)
                }
                .addOnFailureListener { e ->
                    if (cont.isActive) cont.resumeWithException(e)
                }
        }
    }

    private suspend fun extractPdfText(
        file: File,
        recognizer: com.google.mlkit.vision.text.TextRecognizer,
    ): String {
        val builder = StringBuilder()
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val pagesToScan = renderer.pageCount.coerceAtMost(MAX_PDF_PAGES)
                for (index in 0 until pagesToScan) {
                    coroutineContext.ensureActive()
                    renderer.openPage(index).use { page ->
                        val scale = (MAX_PDF_WIDTH.toFloat() / page.width.coerceAtLeast(1)).coerceIn(1f, 2f)
                        val width = (page.width * scale).toInt().coerceAtMost(MAX_PDF_WIDTH)
                        val height = (page.height * scale).toInt().coerceAtMost(MAX_IMAGE_DIM)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(Color.WHITE)
                        try {
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            val pageText = recognizeBitmap(recognizer, bitmap)
                            if (pageText.isNotBlank()) {
                                builder.appendLine(pageText)
                            }
                        } finally {
                            bitmap.recycle()
                        }
                    }
                }
            }
        }
        return builder.toString()
    }

    private suspend fun recognizeBitmap(
        recognizer: com.google.mlkit.vision.text.TextRecognizer,
        bitmap: Bitmap,
    ): String = suspendCancellableCoroutine { cont ->
        val inputImage = InputImage.fromBitmap(bitmap, 0)
        recognizer.process(inputImage)
            .addOnSuccessListener { result ->
                if (cont.isActive) cont.resume(result.text)
            }
            .addOnFailureListener { e ->
                if (cont.isActive) cont.resumeWithException(e)
            }
    }

    private fun decodeBoundedBitmap(file: File, maxDim: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        val rawW = opts.outWidth
        val rawH = opts.outHeight
        if (rawW <= 0 || rawH <= 0) return null
        var sample = 1
        while (rawW / sample > maxDim || rawH / sample > maxDim) {
            sample *= 2
        }
        return BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample },
        )
    }

    companion object {
        private const val MAX_PDF_PAGES = 5
        private const val MAX_PDF_WIDTH = 1400
        private const val MAX_IMAGE_DIM = 2000
    }
}
