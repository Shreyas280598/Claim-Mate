package com.three.tech.claimmate.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.three.tech.claimmate.core.database.dao.ActivityDao
import com.three.tech.claimmate.core.database.dao.AttachmentDao
import com.three.tech.claimmate.core.database.dao.FollowUpDao
import com.three.tech.claimmate.core.database.dao.MaintenanceDao
import com.three.tech.claimmate.core.database.dao.PurchaseDao
import com.three.tech.claimmate.core.database.dao.RefundDao
import com.three.tech.claimmate.core.database.dao.ReminderDao
import com.three.tech.claimmate.core.database.dao.ReturnDao
import com.three.tech.claimmate.core.database.dao.WarrantyDao
import com.three.tech.claimmate.core.database.entity.ActivityEntryEntity
import com.three.tech.claimmate.core.database.entity.AttachmentEntity
import com.three.tech.claimmate.core.database.entity.AttachmentLinkEntity
import com.three.tech.claimmate.core.database.entity.FollowUpEntity
import com.three.tech.claimmate.core.database.entity.MaintenanceScheduleEntity
import com.three.tech.claimmate.core.database.entity.PurchaseEntity
import com.three.tech.claimmate.core.database.entity.RefundEntity
import com.three.tech.claimmate.core.database.entity.RefundReceiptEntity
import com.three.tech.claimmate.core.database.entity.ReminderRuleEntity
import com.three.tech.claimmate.core.database.entity.ReturnEntity
import com.three.tech.claimmate.core.database.entity.ServiceRecordEntity
import com.three.tech.claimmate.core.database.entity.WarrantyEntity

@Database(
    entities = [
        PurchaseEntity::class,
        WarrantyEntity::class,
        ReturnEntity::class,
        RefundEntity::class,
        RefundReceiptEntity::class,
        AttachmentEntity::class,
        AttachmentLinkEntity::class,
        MaintenanceScheduleEntity::class,
        ServiceRecordEntity::class,
        ReminderRuleEntity::class,
        FollowUpEntity::class,
        ActivityEntryEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(RoomConverters::class)
abstract class ClaimMateDatabase : RoomDatabase() {
    abstract fun purchaseDao(): PurchaseDao
    abstract fun warrantyDao(): WarrantyDao
    abstract fun returnDao(): ReturnDao
    abstract fun refundDao(): RefundDao
    abstract fun attachmentDao(): AttachmentDao
    abstract fun maintenanceDao(): MaintenanceDao
    abstract fun reminderDao(): ReminderDao
    abstract fun followUpDao(): FollowUpDao
    abstract fun activityDao(): ActivityDao

    companion object {
        const val DATABASE_NAME = "claimmate.db"
    }
}
