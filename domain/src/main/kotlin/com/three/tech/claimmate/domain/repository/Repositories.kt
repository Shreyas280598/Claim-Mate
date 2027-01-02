package com.three.tech.claimmate.domain.repository

import com.three.tech.claimmate.core.common.AppResult
import com.three.tech.claimmate.core.model.ActivityEntry
import com.three.tech.claimmate.core.model.ActivityOwnerType
import com.three.tech.claimmate.core.model.Attachment
import com.three.tech.claimmate.core.model.AttachmentLink
import com.three.tech.claimmate.core.model.AttachmentOwnerType
import com.three.tech.claimmate.core.model.FollowUpRecord
import com.three.tech.claimmate.core.model.MaintenanceSchedule
import com.three.tech.claimmate.core.model.Purchase
import com.three.tech.claimmate.core.model.Refund
import com.three.tech.claimmate.core.model.RefundReceipt
import com.three.tech.claimmate.core.model.ReminderOwnerType
import com.three.tech.claimmate.core.model.ReminderRule
import com.three.tech.claimmate.core.model.ReminderScheduleState
import com.three.tech.claimmate.core.model.ReturnRecord
import com.three.tech.claimmate.core.model.ServiceRecord
import com.three.tech.claimmate.core.model.ThemePreference
import com.three.tech.claimmate.core.model.UserPreferences
import com.three.tech.claimmate.core.model.Warranty
import kotlinx.coroutines.flow.Flow
import java.time.Instant

interface PurchaseRepository {
    fun observePurchases(includeArchived: Boolean = false): Flow<List<Purchase>>
    fun observePurchase(id: String): Flow<Purchase?>
    suspend fun getPurchase(id: String): Purchase?
    suspend fun createPurchase(purchase: Purchase): AppResult<Purchase>
    suspend fun updatePurchase(purchase: Purchase): AppResult<Purchase>
    suspend fun archivePurchase(id: String, archivedAt: Instant?): AppResult<Unit>
    suspend fun deletePurchase(id: String): AppResult<Unit>
}

interface WarrantyRepository {
    fun observeWarrantiesForPurchase(purchaseId: String): Flow<List<Warranty>>
    fun observeAllWarranties(): Flow<List<Warranty>>
    suspend fun saveWarranty(warranty: Warranty): AppResult<Warranty>
    suspend fun deleteWarranty(id: String): AppResult<Unit>
}

interface ReturnRepository {
    fun observeReturnsForPurchase(purchaseId: String): Flow<List<ReturnRecord>>
    fun observeAllReturns(): Flow<List<ReturnRecord>>
    suspend fun saveReturn(returnRecord: ReturnRecord): AppResult<ReturnRecord>
    suspend fun deleteReturn(id: String): AppResult<Unit>
}

interface RefundRepository {
    fun observeRefunds(): Flow<List<Refund>>
    fun observeRefund(id: String): Flow<Refund?>
    fun observeRefundsForPurchase(purchaseId: String): Flow<List<Refund>>
    fun observeReceiptsForRefund(refundId: String): Flow<List<RefundReceipt>>
    fun observeAllReceipts(): Flow<List<RefundReceipt>>
    suspend fun getRefund(id: String): Refund?
    suspend fun getReceiptsForRefund(refundId: String): List<RefundReceipt>
    suspend fun createRefund(refund: Refund): AppResult<Refund>
    suspend fun updateRefund(refund: Refund): AppResult<Refund>
    suspend fun recordReceipt(receipt: RefundReceipt): AppResult<RefundReceipt>
    suspend fun reverseReceipt(receiptId: String, reversedAt: Instant): AppResult<Unit>
    suspend fun unlinkPurchase(purchaseId: String): AppResult<Unit>
    suspend fun deleteRefund(id: String): AppResult<Unit>
}

interface AttachmentRepository {
    fun observeAttachmentsForOwner(ownerType: AttachmentOwnerType, ownerId: String): Flow<List<Attachment>>
    suspend fun findByContentHash(contentHash: String): List<Attachment>
    suspend fun getAttachment(attachmentId: String): Attachment?
    suspend fun saveAttachmentAndLink(attachment: Attachment, link: AttachmentLink): AppResult<Attachment>
    suspend fun linkAttachment(link: AttachmentLink): AppResult<Unit>
    suspend fun unlinkAttachment(attachmentId: String, ownerType: AttachmentOwnerType, ownerId: String): AppResult<Unit>
    suspend fun cleanupOwnerAttachments(ownerType: AttachmentOwnerType, ownerId: String): AppResult<Unit>
}

interface MaintenanceRepository {
    fun observeSchedulesForPurchase(purchaseId: String): Flow<List<MaintenanceSchedule>>
    fun observeAllActiveSchedules(): Flow<List<MaintenanceSchedule>>
    fun observeServiceRecordsForPurchase(purchaseId: String): Flow<List<ServiceRecord>>
    fun observeAllServiceRecords(): Flow<List<ServiceRecord>>
    suspend fun getSchedule(id: String): MaintenanceSchedule?
    suspend fun saveSchedule(schedule: MaintenanceSchedule): AppResult<MaintenanceSchedule>
    suspend fun saveServiceRecord(record: ServiceRecord): AppResult<ServiceRecord>
    suspend fun deleteSchedule(id: String): AppResult<Unit>
}

interface FollowUpRepository {
    fun observeFollowUpsForRefund(refundId: String): Flow<List<FollowUpRecord>>
    fun observeFollowUpsForPurchase(purchaseId: String): Flow<List<FollowUpRecord>>
    fun observeAllFollowUps(): Flow<List<FollowUpRecord>>
    suspend fun recordFollowUp(record: FollowUpRecord): AppResult<FollowUpRecord>
}

interface ReminderRepository {
    fun observeAllRules(): Flow<List<ReminderRule>>
    fun observeRulesForOwner(ownerType: ReminderOwnerType, ownerId: String): Flow<List<ReminderRule>>
    suspend fun upsertRules(rules: List<ReminderRule>): AppResult<Unit>
    suspend fun updateScheduleState(id: String, state: ReminderScheduleState): AppResult<Unit>
    suspend fun disableRulesForOwner(ownerType: ReminderOwnerType, ownerId: String): AppResult<Unit>
    suspend fun replaceRulesForOwner(ownerType: ReminderOwnerType, ownerId: String, rules: List<ReminderRule>): AppResult<Unit>
    suspend fun deleteRulesForOwner(ownerType: ReminderOwnerType, ownerId: String): AppResult<Unit>
}

interface ActivityRepository {
    fun observeActivitiesForOwner(ownerType: ActivityOwnerType, ownerId: String): Flow<List<ActivityEntry>>
    fun observeRecentActivities(limit: Int): Flow<List<ActivityEntry>>
    suspend fun appendActivity(entry: ActivityEntry): AppResult<Unit>
}

interface SettingsRepository {
    fun observePreferences(): Flow<UserPreferences>
    suspend fun setOnboardingCompleted(completed: Boolean): AppResult<Unit>
    suspend fun setThemePreference(themePreference: ThemePreference): AppResult<Unit>
    suspend fun setDynamicColorEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setDefaultCurrencyCode(currencyCode: String?): AppResult<Unit>
    suspend fun setRemindersEnabled(enabled: Boolean): AppResult<Unit>
    suspend fun setPreferredReminderTime(hour: Int, minute: Int): AppResult<Unit>
    suspend fun clearAllPreferences(): AppResult<Unit>
}

interface DataMaintenanceRepository {
    suspend fun deleteAllData(): AppResult<Unit>
}
