package com.three.tech.claimmate.core.platform

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.three.tech.claimmate.core.common.AppDispatchers
import com.three.tech.claimmate.core.common.AppResult
import com.three.tech.claimmate.core.common.DomainError
import com.three.tech.claimmate.core.common.StorageReason
import com.three.tech.claimmate.core.common.runCatchingDomain
import com.three.tech.claimmate.domain.service.PrivateFileStorage
import com.three.tech.claimmate.domain.service.StagedFile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PrivateFileStorageImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dispatchers: AppDispatchers,
) : PrivateFileStorage {

    private val authority: String get() = "${context.packageName}.fileprovider"

    private val rootDir: File
        get() = File(context.filesDir, "claimmate_files").apply { mkdirs() }

    private val stagingDir: File
        get() = File(rootDir, STAGING_DIR).apply { mkdirs() }

    private val invoicesDir: File
        get() = File(rootDir, INVOICES_DIR).apply { mkdirs() }

    override suspend fun stageFromUri(sourceUri: String): AppResult<StagedFile> =
        withContext(dispatchers.io) {
            val uri = try {
                Uri.parse(sourceUri)
            } catch (_: Exception) {
                return@withContext AppResult.Error(DomainError.Storage(StorageReason.CORRUPTED_OR_MISSING))
            }

            val resolver = context.contentResolver
            val detectedMime = resolver.getType(uri)?.lowercase() ?: guessMimeFromName(uri.lastPathSegment)
            if (detectedMime !in ALLOWED_MIME_TYPES) {
                return@withContext AppResult.Error(DomainError.Storage(StorageReason.UNSUPPORTED_FILE_TYPE))
            }

            val originalName = queryDisplayName(uri) ?: "document${extensionForMime(detectedMime)}"
            val safeName = "${UUID.randomUUID()}${extensionForMime(detectedMime)}"
            val targetFile = File(stagingDir, safeName)

            val result = runCatchingDomain(mapError = { DomainError.Storage(StorageReason.IO_FAILURE) }) {
                val digest = MessageDigest.getInstance("SHA-256")
                var totalBytes = 0L
                val input = resolver.openInputStream(uri)
                    ?: throw IllegalStateException("Unable to open input stream")

                input.use { stream ->
                    targetFile.outputStream().use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        while (true) {
                            val read = stream.read(buffer)
                            if (read <= 0) break
                            totalBytes += read
                            if (totalBytes > MAX_FILE_BYTES) {
                                throw FileTooLargeException()
                            }
                            digest.update(buffer, 0, read)
                            output.write(buffer, 0, read)
                        }
                    }
                }
                val hash = digest.digest().joinToString("") { "%02x".format(it) }
                StagedFile(
                    stagingRelativePath = "$STAGING_DIR/$safeName",
                    originalName = originalName,
                    mimeType = detectedMime,
                    byteSize = totalBytes,
                    contentHash = hash,
                )
            }

            if (result is AppResult.Error) {
                targetFile.delete()
            }
            result
        }

    override suspend fun createTempCaptureFile(): AppResult<Pair<String, String>> =
        withContext(dispatchers.io) {
            runCatchingDomain(mapError = { DomainError.Storage(StorageReason.IO_FAILURE) }) {
                val safeName = "capture_${UUID.randomUUID()}.jpg"
                val file = File(stagingDir, safeName)
                file.createNewFile()
                val uri = FileProvider.getUriForFile(context, authority, file)
                "$STAGING_DIR/$safeName" to uri.toString()
            }
        }

    override suspend fun finalizeTempCapture(relativePath: String): AppResult<StagedFile> =
        withContext(dispatchers.io) {
            val file = resolveSafeFile(relativePath)
                ?: return@withContext AppResult.Error(DomainError.Storage(StorageReason.CORRUPTED_OR_MISSING))
            if (!file.exists() || file.length() == 0L) {
                file.delete()
                return@withContext AppResult.Error(DomainError.Storage(StorageReason.CORRUPTED_OR_MISSING))
            }
            if (file.length() > MAX_FILE_BYTES) {
                file.delete()
                return@withContext AppResult.Error(DomainError.Storage(StorageReason.FILE_TOO_LARGE))
            }
            runCatchingDomain(mapError = { DomainError.Storage(StorageReason.IO_FAILURE) }) {
                val hash = sha256(file)
                StagedFile(
                    stagingRelativePath = relativePath,
                    originalName = "Camera_${System.currentTimeMillis()}.jpg",
                    mimeType = "image/jpeg",
                    byteSize = file.length(),
                    contentHash = hash,
                )
            }
        }

    override suspend fun promoteStagedFile(
        stagingRelativePath: String,
        targetId: String,
    ): AppResult<String> = withContext(dispatchers.io) {
        val sourceFile = resolveSafeFile(stagingRelativePath)
            ?: return@withContext AppResult.Error(DomainError.Storage(StorageReason.CORRUPTED_OR_MISSING))
        if (!sourceFile.exists()) {
            return@withContext AppResult.Error(DomainError.Storage(StorageReason.CORRUPTED_OR_MISSING))
        }
        val extension = sourceFile.extension.takeIf { it.isNotBlank() }?.let { ".$it" }.orEmpty()
        val destName = "${sanitizeId(targetId)}$extension"
        val destFile = File(invoicesDir, destName)
        runCatchingDomain(mapError = { DomainError.Storage(StorageReason.IO_FAILURE) }) {
            sourceFile.copyTo(destFile, overwrite = true)
            sourceFile.delete()
            "$INVOICES_DIR/$destName"
        }
    }

    override suspend fun resolveShareableUri(relativePath: String): AppResult<String> =
        withContext(dispatchers.io) {
            val file = resolveSafeFile(relativePath)
                ?: return@withContext AppResult.Error(DomainError.Storage(StorageReason.CORRUPTED_OR_MISSING))
            if (!file.exists()) {
                return@withContext AppResult.Error(DomainError.Storage(StorageReason.CORRUPTED_OR_MISSING))
            }
            runCatchingDomain(mapError = { DomainError.Storage(StorageReason.IO_FAILURE) }) {
                FileProvider.getUriForFile(context, authority, file).toString()
            }
        }

    override suspend fun fileExists(relativePath: String): Boolean = withContext(dispatchers.io) {
        resolveSafeFile(relativePath)?.exists() == true
    }

    override suspend fun deleteRelativePath(relativePath: String): AppResult<Unit> =
        withContext(dispatchers.io) {
            runCatchingDomain(mapError = { DomainError.Storage(StorageReason.IO_FAILURE) }) {
                resolveSafeFile(relativePath)?.delete()
                Unit
            }
        }

    override suspend fun deleteStagingFiles(): AppResult<Unit> = withContext(dispatchers.io) {
        runCatchingDomain(mapError = { DomainError.Storage(StorageReason.IO_FAILURE) }) {
            stagingDir.listFiles()?.forEach { it.delete() }
            Unit
        }
    }

    override suspend fun deleteAllManagedFiles(): AppResult<Unit> = withContext(dispatchers.io) {
        runCatchingDomain(mapError = { DomainError.Storage(StorageReason.IO_FAILURE) }) {
            rootDir.deleteRecursively()
            Unit
        }
    }

    fun resolveSafeFile(relativePath: String): File? {
        if (relativePath.isBlank() || relativePath.contains("..")) return null
        val candidate = File(rootDir, relativePath).canonicalFile
        val rootCanonical = rootDir.canonicalFile
        return if (candidate.path.startsWith(rootCanonical.path + File.separator)) candidate else null
    }

    private fun queryDisplayName(uri: Uri): String? = try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0)?.takeIf { it.isNotBlank() } else null
            }
    } catch (_: Exception) {
        null
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { stream ->
            val buf = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val read = stream.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun guessMimeFromName(name: String?): String = when (name?.substringAfterLast('.', "")?.lowercase()) {
        "pdf" -> "application/pdf"
        "png" -> "image/png"
        "webp" -> "image/webp"
        "jpg", "jpeg" -> "image/jpeg"
        else -> ""
    }

    private fun extensionForMime(mime: String): String = when (mime) {
        "application/pdf" -> ".pdf"
        "image/png" -> ".png"
        "image/webp" -> ".webp"
        else -> ".jpg"
    }

    private fun sanitizeId(id: String): String = id.replace(Regex("[^a-zA-Z0-9_-]"), "_")

    private class FileTooLargeException : RuntimeException()

    companion object {
        const val STAGING_DIR = "staging"
        const val INVOICES_DIR = "invoices"
        const val MAX_FILE_BYTES = 25L * 1024L * 1024L // 25 MB limit
        val ALLOWED_MIME_TYPES = setOf(
            "image/jpeg",
            "image/png",
            "image/webp",
            "application/pdf",
        )
    }
}
