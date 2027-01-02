package com.three.tech.claimmate.data.export

import android.content.Context
import android.net.Uri
import com.three.tech.claimmate.core.common.AppClock
import com.three.tech.claimmate.core.common.AppDispatchers
import com.three.tech.claimmate.core.common.AppResult
import com.three.tech.claimmate.core.common.DomainError
import com.three.tech.claimmate.core.common.StorageReason
import com.three.tech.claimmate.core.common.runCatchingDomain
import com.three.tech.claimmate.core.database.ClaimMateDatabase
import com.three.tech.claimmate.core.platform.PrivateFileStorageImpl
import com.three.tech.claimmate.domain.service.ExportService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Exports all ClaimMate records in documented JSON plus private attachments inside a single ZIP
 * written only to the user-selected SAF destination URI. Never uploads data anywhere.
 */
@Singleton
class ZipExportServiceImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: ClaimMateDatabase,
    private val fileStorage: PrivateFileStorageImpl,
    private val appClock: AppClock,
    private val dispatchers: AppDispatchers,
) : ExportService {

    override suspend fun exportAllData(targetUri: String): AppResult<Int> = withContext(dispatchers.io) {
        val uri = try {
            Uri.parse(targetUri)
        } catch (_: Exception) {
            return@withContext AppResult.Error(DomainError.Storage(StorageReason.CORRUPTED_OR_MISSING))
        }

        runCatchingDomain(mapError = { DomainError.Storage(StorageReason.IO_FAILURE) }) {
            val purchases = database.purchaseDao().getAllOnce()
            val warranties = database.warrantyDao().getAllOnce()
            val returns = database.returnDao().getAllOnce()
            val refunds = database.refundDao().getAllOnce()
            val receipts = database.refundDao().getAllReceiptsOnce()
            val attachments = database.attachmentDao().getAllOnce()
            val links = database.attachmentDao().getAllLinksOnce()
            val schedules = database.maintenanceDao().getAllSchedulesOnce()
            val serviceRecords = database.maintenanceDao().getAllServiceRecordsOnce()
            val followUps = database.followUpDao().getAllOnce()
            val reminders = database.reminderDao().getAllOnce()
            val activities = database.activityDao().getAllOnce()

            val rootJson = JSONObject().apply {
                put("schemaVersion", 1)
                put("exportedAt", appClock.now().toString())
                put("purchases", JSONArray().apply {
                    purchases.forEach { p ->
                        put(JSONObject().apply {
                            put("id", p.id)
                            put("name", p.name)
                            put("purchaseDate", p.purchaseDate.toString())
                            put("amountMinor", p.amountMinor)
                            put("currencyCode", p.currencyCode)
                            put("retailer", p.retailer)
                            put("category", p.category)
                            put("brand", p.brand)
                            put("model", p.model)
                            put("serialNumber", p.serialNumber)
                            put("orderReference", p.orderReference)
                            put("invoiceNumber", p.invoiceNumber)
                            put("notes", p.notes)
                            put("archivedAt", p.archivedAt?.toString())
                            put("createdAt", p.createdAt.toString())
                            put("updatedAt", p.updatedAt.toString())
                        })
                    }
                })
                put("warranties", JSONArray().apply {
                    warranties.forEach { w ->
                        put(JSONObject().apply {
                            put("id", w.id)
                            put("purchaseId", w.purchaseId)
                            put("coverageType", w.coverageType)
                            put("confirmedStartDate", w.confirmedStartDate?.toString())
                            put("confirmedEndDate", w.confirmedEndDate?.toString())
                            put("durationMonths", w.durationMonths)
                            put("notes", w.notes)
                            put("createdAt", w.createdAt.toString())
                            put("updatedAt", w.updatedAt.toString())
                        })
                    }
                })
                put("returns", JSONArray().apply {
                    returns.forEach { r ->
                        put(JSONObject().apply {
                            put("id", r.id)
                            put("purchaseId", r.purchaseId)
                            put("eligibilityDeadline", r.eligibilityDeadline?.toString())
                            put("lifecycleStatus", r.lifecycleStatus)
                            put("policyNote", r.policyNote)
                            put("requestDate", r.requestDate?.toString())
                            put("pickupDate", r.pickupDate?.toString())
                            put("returnedDate", r.returnedDate?.toString())
                            put("notes", r.notes)
                        })
                    }
                })
                put("refunds", JSONArray().apply {
                    refunds.forEach { r ->
                        put(JSONObject().apply {
                            put("id", r.id)
                            put("purchaseId", r.purchaseId)
                            put("returnId", r.returnId)
                            put("merchant", r.merchant)
                            put("expectedAmountMinor", r.expectedAmountMinor)
                            put("currencyCode", r.currencyCode)
                            put("requestDate", r.requestDate.toString())
                            put("expectedDate", r.expectedDate?.toString())
                            put("lifecycleOverride", r.lifecycleOverride)
                            put("orderReference", r.orderReference)
                            put("refundReference", r.refundReference)
                            put("notes", r.notes)
                        })
                    }
                })
                put("refundReceipts", JSONArray().apply {
                    receipts.forEach { rr ->
                        put(JSONObject().apply {
                            put("id", rr.id)
                            put("refundId", rr.refundId)
                            put("receivedAmountMinor", rr.receivedAmountMinor)
                            put("currencyCode", rr.currencyCode)
                            put("receiptDate", rr.receiptDate.toString())
                            put("note", rr.note)
                            put("reversedAt", rr.reversedAt?.toString())
                        })
                    }
                })
                put("attachments", JSONArray().apply {
                    attachments.forEach { a ->
                        put(JSONObject().apply {
                            put("id", a.id)
                            put("relativePath", a.relativePath)
                            put("originalName", a.originalName)
                            put("mimeType", a.mimeType)
                            put("byteSize", a.byteSize)
                            put("contentHash", a.contentHash)
                        })
                    }
                })
                put("attachmentLinks", JSONArray().apply {
                    links.forEach { l ->
                        put(JSONObject().apply {
                            put("id", l.id)
                            put("attachmentId", l.attachmentId)
                            put("ownerType", l.ownerType)
                            put("ownerId", l.ownerId)
                        })
                    }
                })
                put("maintenanceSchedules", JSONArray().apply {
                    schedules.forEach { s ->
                        put(JSONObject().apply {
                            put("id", s.id)
                            put("purchaseId", s.purchaseId)
                            put("title", s.title)
                            put("nextScheduledDate", s.nextScheduledDate?.toString())
                            put("recurrenceInterval", s.recurrenceInterval)
                            put("recurrenceUnit", s.recurrenceUnit)
                            put("active", s.active)
                            put("notes", s.notes)
                        })
                    }
                })
                put("serviceRecords", JSONArray().apply {
                    serviceRecords.forEach { sr ->
                        put(JSONObject().apply {
                            put("id", sr.id)
                            put("purchaseId", sr.purchaseId)
                            put("maintenanceId", sr.maintenanceId)
                            put("performedDate", sr.performedDate.toString())
                            put("provider", sr.provider)
                            put("costMinor", sr.costMinor)
                            put("currencyCode", sr.currencyCode)
                            put("notes", sr.notes)
                        })
                    }
                })
                put("followUps", JSONArray().apply {
                    followUps.forEach { f ->
                        put(JSONObject().apply {
                            put("id", f.id)
                            put("refundId", f.refundId)
                            put("purchaseId", f.purchaseId)
                            put("category", f.category)
                            put("subject", f.subject)
                            put("requestedResolution", f.requestedResolution)
                            put("notes", f.notes)
                            put("contactDate", f.contactDate.toString())
                            put("contactStatus", f.contactStatus)
                        })
                    }
                })
                put("reminders", JSONArray().apply {
                    reminders.forEach { r ->
                        put(JSONObject().apply {
                            put("id", r.id)
                            put("ownerType", r.ownerType)
                            put("ownerId", r.ownerId)
                            put("ruleKey", r.ruleKey)
                            put("dueDate", r.dueDate.toString())
                            put("scheduleState", r.scheduleState)
                        })
                    }
                })
                put("activitiesCount", activities.size)
            }

            val outStream = context.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("Unable to open export destination")

            outStream.use { raw ->
                ZipOutputStream(raw).use { zip ->
                    zip.putNextEntry(ZipEntry("claimmate_export.json"))
                    zip.write(rootJson.toString(2).toByteArray(Charsets.UTF_8))
                    zip.closeEntry()

                    attachments.forEach { attachment ->
                        val file = fileStorage.resolveSafeFile(attachment.relativePath) ?: return@forEach
                        if (file.exists()) {
                            zip.putNextEntry(ZipEntry("attachments/${file.name}"))
                            file.inputStream().use { input -> input.copyTo(zip) }
                            zip.closeEntry()
                        }
                    }
                }
            }
            purchases.size + refunds.size + attachments.size
        }
    }
}
