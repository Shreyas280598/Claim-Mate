package com.three.tech.claimmate.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate

@Entity(
    tableName = "attachments",
    indices = [
        Index(value = ["contentHash"]),
    ],
)
data class AttachmentEntity(
    @PrimaryKey val id: String,
    val relativePath: String,
    val originalName: String,
    val mimeType: String,
    val byteSize: Long,
    val contentHash: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)

@Entity(
    tableName = "attachment_links",
    foreignKeys = [
        ForeignKey(
            entity = AttachmentEntity::class,
            parentColumns = ["id"],
            childColumns = ["attachmentId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["attachmentId", "ownerType", "ownerId"], unique = true),
        Index(value = ["ownerType", "ownerId"]),
    ],
)
data class AttachmentLinkEntity(
    @PrimaryKey val id: String,
    val attachmentId: String,
    val ownerType: String,
    val ownerId: String,
    val createdAt: Instant,
    val updatedAt: Instant,
)

@Entity(
    tableName = "maintenance_schedules",
    foreignKeys = [
        ForeignKey(
            entity = PurchaseEntity::class,
            parentColumns = ["id"],
            childColumns = ["purchaseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["purchaseId"]),
        Index(value = ["nextScheduledDate"]),
        Index(value = ["active"]),
    ],
)
data class MaintenanceScheduleEntity(
    @PrimaryKey val id: String,
    val purchaseId: String,
    val title: String,
    val nextScheduledDate: LocalDate?,
    val recurrenceInterval: Int?,
    val recurrenceUnit: String?,
    val active: Boolean,
    val notes: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)

@Entity(
    tableName = "service_records",
    foreignKeys = [
        ForeignKey(
            entity = PurchaseEntity::class,
            parentColumns = ["id"],
            childColumns = ["purchaseId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = MaintenanceScheduleEntity::class,
            parentColumns = ["id"],
            childColumns = ["maintenanceId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["purchaseId"]),
        Index(value = ["maintenanceId"]),
        Index(value = ["performedDate"]),
    ],
)
data class ServiceRecordEntity(
    @PrimaryKey val id: String,
    val purchaseId: String,
    val maintenanceId: String?,
    val performedDate: LocalDate,
    val provider: String?,
    val costMinor: Long?,
    val currencyCode: String?,
    val notes: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)

@Entity(
    tableName = "reminders",
    indices = [
        Index(value = ["ownerType", "ownerId", "ruleKey"], unique = true),
        Index(value = ["dueDate"]),
        Index(value = ["scheduleState"]),
    ],
)
data class ReminderRuleEntity(
    @PrimaryKey val id: String,
    val ownerType: String,
    val ownerId: String,
    val ruleKey: String,
    val enabled: Boolean,
    val dueDate: LocalDate,
    val preferredHour: Int,
    val preferredMinute: Int,
    val scheduleState: String,
    val platformIdentifier: String,
    val createdAt: Instant,
    val updatedAt: Instant,
)

@Entity(
    tableName = "activity_entries",
    indices = [
        Index(value = ["ownerType", "ownerId"]),
        Index(value = ["createdAt"]),
    ],
)
data class ActivityEntryEntity(
    @PrimaryKey val id: String,
    val ownerType: String,
    val ownerId: String,
    val type: String,
    val metadataJson: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)
