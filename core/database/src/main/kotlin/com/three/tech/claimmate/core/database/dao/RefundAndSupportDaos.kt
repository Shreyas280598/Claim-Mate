package com.three.tech.claimmate.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.three.tech.claimmate.core.database.entity.ActivityEntryEntity
import com.three.tech.claimmate.core.database.entity.AttachmentEntity
import com.three.tech.claimmate.core.database.entity.AttachmentLinkEntity
import com.three.tech.claimmate.core.database.entity.FollowUpEntity
import com.three.tech.claimmate.core.database.entity.MaintenanceScheduleEntity
import com.three.tech.claimmate.core.database.entity.RefundEntity
import com.three.tech.claimmate.core.database.entity.RefundReceiptEntity
import com.three.tech.claimmate.core.database.entity.ReminderRuleEntity
import com.three.tech.claimmate.core.database.entity.ServiceRecordEntity
import kotlinx.coroutines.flow.Flow
import java.time.Instant

@Dao
interface RefundDao {
    @Query("SELECT * FROM refunds ORDER BY requestDate DESC, createdAt DESC")
    fun observeAll(): Flow<List<RefundEntity>>

    @Query("SELECT * FROM refunds ORDER BY requestDate DESC, createdAt DESC")
    suspend fun getAllOnce(): List<RefundEntity>

    @Query("SELECT * FROM refunds WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<RefundEntity?>

    @Query("SELECT * FROM refunds WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): RefundEntity?

    @Query("SELECT * FROM refunds WHERE purchaseId = :purchaseId ORDER BY requestDate DESC")
    fun observeForPurchase(purchaseId: String): Flow<List<RefundEntity>>

    @Query("SELECT * FROM refund_receipts WHERE refundId = :refundId ORDER BY receiptDate DESC, createdAt DESC")
    fun observeReceipts(refundId: String): Flow<List<RefundReceiptEntity>>

    @Query("SELECT * FROM refund_receipts ORDER BY receiptDate DESC, createdAt DESC")
    fun observeAllReceipts(): Flow<List<RefundReceiptEntity>>

    @Query("SELECT * FROM refund_receipts ORDER BY receiptDate DESC, createdAt DESC")
    suspend fun getAllReceiptsOnce(): List<RefundReceiptEntity>

    @Query("SELECT * FROM refund_receipts WHERE refundId = :refundId")
    suspend fun getReceiptsForRefundOnce(refundId: String): List<RefundReceiptEntity>

    @Query("SELECT * FROM refund_receipts WHERE id = :receiptId LIMIT 1")
    suspend fun getReceiptById(receiptId: String): RefundReceiptEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRefund(entity: RefundEntity)

    @Update
    suspend fun updateRefund(entity: RefundEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReceipt(entity: RefundReceiptEntity)

    @Query("UPDATE refund_receipts SET reversedAt = :reversedAt, updatedAt = :updatedAt WHERE id = :receiptId AND reversedAt IS NULL")
    suspend fun reverseReceipt(receiptId: String, reversedAt: Instant, updatedAt: Instant)

    @Query("UPDATE refunds SET purchaseId = NULL, returnId = NULL, updatedAt = :updatedAt WHERE purchaseId = :purchaseId")
    suspend fun unlinkPurchase(purchaseId: String, updatedAt: Instant)

    @Query("DELETE FROM refunds WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM refunds")
    suspend fun deleteAll()
}

@Dao
interface AttachmentDao {
    @Query(
        """
        SELECT a.* FROM attachments a
        INNER JOIN attachment_links l ON a.id = l.attachmentId
        WHERE l.ownerType = :ownerType AND l.ownerId = :ownerId
        ORDER BY a.createdAt DESC
        """,
    )
    fun observeForOwner(ownerType: String, ownerId: String): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments ORDER BY createdAt DESC")
    suspend fun getAllOnce(): List<AttachmentEntity>

    @Query("SELECT * FROM attachment_links")
    suspend fun getAllLinksOnce(): List<AttachmentLinkEntity>

    @Query("SELECT * FROM attachments WHERE contentHash = :contentHash")
    suspend fun findByContentHash(contentHash: String): List<AttachmentEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAttachment(entity: AttachmentEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLink(link: AttachmentLinkEntity)

    @Query("DELETE FROM attachment_links WHERE attachmentId = :attachmentId AND ownerType = :ownerType AND ownerId = :ownerId")
    suspend fun deleteLink(attachmentId: String, ownerType: String, ownerId: String)

    @Query("SELECT attachmentId FROM attachment_links WHERE ownerType = :ownerType AND ownerId = :ownerId")
    suspend fun getAttachmentIdsForOwner(ownerType: String, ownerId: String): List<String>

    @Query("SELECT COUNT(*) FROM attachment_links WHERE attachmentId = :attachmentId")
    suspend fun countLinks(attachmentId: String): Int

    @Query("SELECT * FROM attachments WHERE id = :attachmentId LIMIT 1")
    suspend fun getAttachment(attachmentId: String): AttachmentEntity?

    @Query("DELETE FROM attachments WHERE id = :attachmentId")
    suspend fun deleteAttachmentById(attachmentId: String)

    @Query("DELETE FROM attachment_links")
    suspend fun deleteAllLinks()

    @Query("DELETE FROM attachments")
    suspend fun deleteAll()
}

@Dao
interface MaintenanceDao {
    @Query("SELECT * FROM maintenance_schedules WHERE purchaseId = :purchaseId ORDER BY nextScheduledDate ASC")
    fun observeSchedulesForPurchase(purchaseId: String): Flow<List<MaintenanceScheduleEntity>>

    @Query("SELECT * FROM maintenance_schedules WHERE active = 1 ORDER BY nextScheduledDate ASC")
    fun observeAllActiveSchedules(): Flow<List<MaintenanceScheduleEntity>>

    @Query("SELECT * FROM maintenance_schedules ORDER BY nextScheduledDate ASC")
    suspend fun getAllSchedulesOnce(): List<MaintenanceScheduleEntity>

    @Query("SELECT * FROM maintenance_schedules WHERE id = :id LIMIT 1")
    suspend fun getScheduleById(id: String): MaintenanceScheduleEntity?

    @Query("SELECT * FROM service_records WHERE purchaseId = :purchaseId ORDER BY performedDate DESC")
    fun observeServiceRecordsForPurchase(purchaseId: String): Flow<List<ServiceRecordEntity>>

    @Query("SELECT * FROM service_records ORDER BY performedDate DESC")
    fun observeAllServiceRecords(): Flow<List<ServiceRecordEntity>>

    @Query("SELECT * FROM service_records ORDER BY performedDate DESC")
    suspend fun getAllServiceRecordsOnce(): List<ServiceRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchedule(entity: MaintenanceScheduleEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertServiceRecord(entity: ServiceRecordEntity)

    @Query("DELETE FROM maintenance_schedules WHERE id = :id")
    suspend fun deleteScheduleById(id: String)

    @Query("DELETE FROM service_records")
    suspend fun deleteAllServiceRecords()

    @Query("DELETE FROM maintenance_schedules")
    suspend fun deleteAllSchedules()
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY dueDate ASC")
    fun observeAll(): Flow<List<ReminderRuleEntity>>

    @Query("SELECT * FROM reminders ORDER BY dueDate ASC")
    suspend fun getAllOnce(): List<ReminderRuleEntity>

    @Query("SELECT * FROM reminders WHERE ownerType = :ownerType AND ownerId = :ownerId ORDER BY dueDate ASC")
    fun observeForOwner(ownerType: String, ownerId: String): Flow<List<ReminderRuleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rules: List<ReminderRuleEntity>)

    @Query("UPDATE reminders SET scheduleState = :state, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateScheduleState(id: String, state: String, updatedAt: Instant)

    @Query("UPDATE reminders SET enabled = 0, scheduleState = 'CANCELLED', updatedAt = :updatedAt WHERE ownerType = :ownerType AND ownerId = :ownerId")
    suspend fun disableForOwner(ownerType: String, ownerId: String, updatedAt: Instant)

    @Query("DELETE FROM reminders WHERE ownerType = :ownerType AND ownerId = :ownerId")
    suspend fun deleteForOwner(ownerType: String, ownerId: String)

    @Query("DELETE FROM reminders")
    suspend fun deleteAll()
}

@Dao
interface FollowUpDao {
    @Query("SELECT * FROM follow_ups WHERE refundId = :refundId ORDER BY contactDate DESC, createdAt DESC")
    fun observeForRefund(refundId: String): Flow<List<FollowUpEntity>>

    @Query("SELECT * FROM follow_ups WHERE purchaseId = :purchaseId ORDER BY contactDate DESC, createdAt DESC")
    fun observeForPurchase(purchaseId: String): Flow<List<FollowUpEntity>>

    @Query("SELECT * FROM follow_ups ORDER BY contactDate DESC, createdAt DESC")
    fun observeAll(): Flow<List<FollowUpEntity>>

    @Query("SELECT * FROM follow_ups ORDER BY contactDate DESC, createdAt DESC")
    suspend fun getAllOnce(): List<FollowUpEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: FollowUpEntity)

    @Query("DELETE FROM follow_ups")
    suspend fun deleteAll()
}

@Dao
interface ActivityDao {
    @Query("SELECT * FROM activity_entries WHERE ownerType = :ownerType AND ownerId = :ownerId ORDER BY createdAt DESC")
    fun observeForOwner(ownerType: String, ownerId: String): Flow<List<ActivityEntryEntity>>

    @Query("SELECT * FROM activity_entries ORDER BY createdAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<ActivityEntryEntity>>

    @Query("SELECT * FROM activity_entries ORDER BY createdAt DESC")
    suspend fun getAllOnce(): List<ActivityEntryEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: ActivityEntryEntity)

    @Query("DELETE FROM activity_entries")
    suspend fun deleteAll()
}
