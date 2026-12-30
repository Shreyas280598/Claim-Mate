package com.three.tech.claimmate.core.model

import com.three.tech.claimmate.core.common.Money
import java.time.Instant
import java.time.LocalDate

enum class AttachmentOwnerType {
    PURCHASE,
    WARRANTY,
    RETURN,
    REFUND,
    SERVICE_RECORD,
    FOLLOW_UP,
}

data class Attachment(
    val id: String,
    val relativePath: String,
    val originalName: String,
    val mimeType: String,
    val byteSize: Long,
    val contentHash: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)

data class AttachmentLink(
    val id: String,
    val attachmentId: String,
    val ownerType: AttachmentOwnerType,
    val ownerId: String,
    val createdAt: Instant,
    val updatedAt: Instant,
)

enum class RecurrenceUnit {
    DAYS,
    MONTHS,
    YEARS,
}

data class MaintenanceRecurrence(
    val interval: Int,
    val unit: RecurrenceUnit,
) {
    init {
        require(interval > 0) { "Maintenance recurrence interval must be positive" }
    }
}

data class MaintenanceSchedule(
    val id: String,
    val purchaseId: String,
    val title: String,
    val nextScheduledDate: LocalDate?,
    val recurrence: MaintenanceRecurrence?,
    val active: Boolean,
    val notes: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)

data class ServiceRecord(
    val id: String,
    val purchaseId: String,
    val maintenanceId: String?,
    val performedDate: LocalDate,
    val provider: String?,
    val cost: Money?,
    val notes: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)

enum class ReminderOwnerType {
    WARRANTY,
    RETURN,
    REFUND,
    MAINTENANCE,
}

enum class ReminderScheduleState {
    PENDING_SCHEDULE,
    SCHEDULED,
    PERMISSION_DENIED,
    SCHEDULE_FAILED,
    CANCELLED,
    COMPLETED,
}

data class ReminderRule(
    val id: String,
    val ownerType: ReminderOwnerType,
    val ownerId: String,
    val ruleKey: String,
    val enabled: Boolean,
    val dueDate: LocalDate,
    val preferredHour: Int,
    val preferredMinute: Int,
    val scheduleState: ReminderScheduleState,
    val platformIdentifier: String,
    val createdAt: Instant,
    val updatedAt: Instant,
)

enum class ActivityOwnerType {
    PURCHASE,
    WARRANTY,
    RETURN,
    REFUND,
    MAINTENANCE,
    FOLLOW_UP,
}

enum class ActivityType {
    CREATED,
    UPDATED,
    ARCHIVED,
    RESTORED,
    STATUS_CHANGED,
    RECEIPT_RECORDED,
    RECEIPT_REVERSED,
    ATTACHMENT_ADDED,
    SERVICE_COMPLETED,
    FOLLOW_UP_LOGGED,
}

data class ActivityEntry(
    val id: String,
    val ownerType: ActivityOwnerType,
    val ownerId: String,
    val type: ActivityType,
    val metadataJson: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)
