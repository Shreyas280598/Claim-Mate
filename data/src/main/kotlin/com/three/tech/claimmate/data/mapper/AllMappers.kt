package com.three.tech.claimmate.data.mapper

import com.three.tech.claimmate.core.common.Money
import com.three.tech.claimmate.core.database.entity.ActivityEntryEntity
import com.three.tech.claimmate.core.database.entity.AttachmentEntity
import com.three.tech.claimmate.core.database.entity.AttachmentLinkEntity
import com.three.tech.claimmate.core.database.entity.FollowUpEntity
import com.three.tech.claimmate.core.database.entity.MaintenanceScheduleEntity
import com.three.tech.claimmate.core.database.entity.RefundEntity
import com.three.tech.claimmate.core.database.entity.RefundReceiptEntity
import com.three.tech.claimmate.core.database.entity.ReminderRuleEntity
import com.three.tech.claimmate.core.database.entity.ReturnEntity
import com.three.tech.claimmate.core.database.entity.ServiceRecordEntity
import com.three.tech.claimmate.core.database.entity.WarrantyEntity
import com.three.tech.claimmate.core.model.ActivityEntry
import com.three.tech.claimmate.core.model.ActivityOwnerType
import com.three.tech.claimmate.core.model.ActivityType
import com.three.tech.claimmate.core.model.Attachment
import com.three.tech.claimmate.core.model.AttachmentLink
import com.three.tech.claimmate.core.model.ContactStatus
import com.three.tech.claimmate.core.model.FollowUpCategory
import com.three.tech.claimmate.core.model.FollowUpRecord
import com.three.tech.claimmate.core.model.MaintenanceRecurrence
import com.three.tech.claimmate.core.model.MaintenanceSchedule
import com.three.tech.claimmate.core.model.RecurrenceUnit
import com.three.tech.claimmate.core.model.Refund
import com.three.tech.claimmate.core.model.RefundLifecycleOverride
import com.three.tech.claimmate.core.model.RefundReceipt
import com.three.tech.claimmate.core.model.ReminderOwnerType
import com.three.tech.claimmate.core.model.ReminderRule
import com.three.tech.claimmate.core.model.ReminderScheduleState
import com.three.tech.claimmate.core.model.ReturnLifecycleStatus
import com.three.tech.claimmate.core.model.ReturnRecord
import com.three.tech.claimmate.core.model.ServiceRecord
import com.three.tech.claimmate.core.model.Warranty
import com.three.tech.claimmate.core.model.WarrantyCoverageType

fun WarrantyEntity.toDomain(): Warranty = Warranty(
    id = id,
    purchaseId = purchaseId,
    coverageType = WarrantyCoverageType.entries.firstOrNull { it.name == coverageType } ?: WarrantyCoverageType.OTHER,
    confirmedStartDate = confirmedStartDate,
    confirmedEndDate = confirmedEndDate,
    durationMonths = durationMonths,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun Warranty.toEntity(): WarrantyEntity = WarrantyEntity(
    id = id,
    purchaseId = purchaseId,
    coverageType = coverageType.name,
    confirmedStartDate = confirmedStartDate,
    confirmedEndDate = confirmedEndDate,
    durationMonths = durationMonths,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun ReturnEntity.toDomain(): ReturnRecord = ReturnRecord(
    id = id,
    purchaseId = purchaseId,
    eligibilityDeadline = eligibilityDeadline,
    lifecycleStatus = ReturnLifecycleStatus.entries.firstOrNull { it.name == lifecycleStatus } ?: ReturnLifecycleStatus.ELIGIBLE,
    policyNote = policyNote,
    requestDate = requestDate,
    pickupDate = pickupDate,
    returnedDate = returnedDate,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun ReturnRecord.toEntity(): ReturnEntity = ReturnEntity(
    id = id,
    purchaseId = purchaseId,
    eligibilityDeadline = eligibilityDeadline,
    lifecycleStatus = lifecycleStatus.name,
    policyNote = policyNote,
    requestDate = requestDate,
    pickupDate = pickupDate,
    returnedDate = returnedDate,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun RefundEntity.toDomain(): Refund = Refund(
    id = id,
    purchaseId = purchaseId,
    returnId = returnId,
    merchant = merchant,
    expectedAmount = Money(expectedAmountMinor, currencyCode),
    requestDate = requestDate,
    expectedDate = expectedDate,
    lifecycleOverride = RefundLifecycleOverride.entries.firstOrNull { it.name == lifecycleOverride }
        ?: RefundLifecycleOverride.NONE,
    orderReference = orderReference,
    refundReference = refundReference,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun Refund.toEntity(): RefundEntity = RefundEntity(
    id = id,
    purchaseId = purchaseId,
    returnId = returnId,
    merchant = merchant,
    expectedAmountMinor = expectedAmount.amountMinor,
    currencyCode = expectedAmount.currencyCode,
    requestDate = requestDate,
    expectedDate = expectedDate,
    lifecycleOverride = lifecycleOverride.name,
    orderReference = orderReference,
    refundReference = refundReference,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun RefundReceiptEntity.toDomain(): RefundReceipt = RefundReceipt(
    id = id,
    refundId = refundId,
    receivedAmount = Money(receivedAmountMinor, currencyCode),
    receiptDate = receiptDate,
    note = note,
    reversedAt = reversedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun RefundReceipt.toEntity(): RefundReceiptEntity = RefundReceiptEntity(
    id = id,
    refundId = refundId,
    receivedAmountMinor = receivedAmount.amountMinor,
    currencyCode = receivedAmount.currencyCode,
    receiptDate = receiptDate,
    note = note,
    reversedAt = reversedAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun AttachmentEntity.toDomain(): Attachment = Attachment(
    id = id,
    relativePath = relativePath,
    originalName = originalName,
    mimeType = mimeType,
    byteSize = byteSize,
    contentHash = contentHash,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun Attachment.toEntity(): AttachmentEntity = AttachmentEntity(
    id = id,
    relativePath = relativePath,
    originalName = originalName,
    mimeType = mimeType,
    byteSize = byteSize,
    contentHash = contentHash,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun AttachmentLink.toEntity(): AttachmentLinkEntity = AttachmentLinkEntity(
    id = id,
    attachmentId = attachmentId,
    ownerType = ownerType.name,
    ownerId = ownerId,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun MaintenanceScheduleEntity.toDomain(): MaintenanceSchedule {
    val interval = recurrenceInterval
    val unitName = recurrenceUnit
    val recurrence = if (interval != null && interval > 0 && unitName != null) {
        RecurrenceUnit.entries.firstOrNull { it.name == unitName }?.let { unit ->
            MaintenanceRecurrence(interval = interval, unit = unit)
        }
    } else {
        null
    }
    return MaintenanceSchedule(
        id = id,
        purchaseId = purchaseId,
        title = title,
        nextScheduledDate = nextScheduledDate,
        recurrence = recurrence,
        active = active,
        notes = notes,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}

fun MaintenanceSchedule.toEntity(): MaintenanceScheduleEntity = MaintenanceScheduleEntity(
    id = id,
    purchaseId = purchaseId,
    title = title,
    nextScheduledDate = nextScheduledDate,
    recurrenceInterval = recurrence?.interval,
    recurrenceUnit = recurrence?.unit?.name,
    active = active,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun ServiceRecordEntity.toDomain(): ServiceRecord {
    val minor = costMinor
    val code = currencyCode
    val cost = if (minor != null && code != null) Money(minor, code) else null
    return ServiceRecord(
        id = id,
        purchaseId = purchaseId,
        maintenanceId = maintenanceId,
        performedDate = performedDate,
        provider = provider,
        cost = cost,
        notes = notes,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}

fun ServiceRecord.toEntity(): ServiceRecordEntity = ServiceRecordEntity(
    id = id,
    purchaseId = purchaseId,
    maintenanceId = maintenanceId,
    performedDate = performedDate,
    provider = provider,
    costMinor = cost?.amountMinor,
    currencyCode = cost?.currencyCode,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun ReminderRuleEntity.toDomain(): ReminderRule = ReminderRule(
    id = id,
    ownerType = ReminderOwnerType.entries.firstOrNull { it.name == ownerType } ?: ReminderOwnerType.WARRANTY,
    ownerId = ownerId,
    ruleKey = ruleKey,
    enabled = enabled,
    dueDate = dueDate,
    preferredHour = preferredHour,
    preferredMinute = preferredMinute,
    scheduleState = ReminderScheduleState.entries.firstOrNull { it.name == scheduleState }
        ?: ReminderScheduleState.PENDING_SCHEDULE,
    platformIdentifier = platformIdentifier,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun ReminderRule.toEntity(): ReminderRuleEntity = ReminderRuleEntity(
    id = id,
    ownerType = ownerType.name,
    ownerId = ownerId,
    ruleKey = ruleKey,
    enabled = enabled,
    dueDate = dueDate,
    preferredHour = preferredHour,
    preferredMinute = preferredMinute,
    scheduleState = scheduleState.name,
    platformIdentifier = platformIdentifier,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun FollowUpEntity.toDomain(): FollowUpRecord = FollowUpRecord(
    id = id,
    refundId = refundId,
    purchaseId = purchaseId,
    category = FollowUpCategory.entries.firstOrNull { it.name == category } ?: FollowUpCategory.OTHER,
    requestedResolution = requestedResolution,
    subject = subject,
    notes = notes,
    contactDate = contactDate,
    contactStatus = ContactStatus.entries.firstOrNull { it.name == contactStatus } ?: ContactStatus.DRAFT_PREPARED,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun FollowUpRecord.toEntity(): FollowUpEntity = FollowUpEntity(
    id = id,
    refundId = refundId,
    purchaseId = purchaseId,
    category = category.name,
    requestedResolution = requestedResolution,
    subject = subject,
    notes = notes,
    contactDate = contactDate,
    contactStatus = contactStatus.name,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun ActivityEntryEntity.toDomain(): ActivityEntry = ActivityEntry(
    id = id,
    ownerType = ActivityOwnerType.entries.firstOrNull { it.name == ownerType } ?: ActivityOwnerType.PURCHASE,
    ownerId = ownerId,
    type = ActivityType.entries.firstOrNull { it.name == type } ?: ActivityType.UPDATED,
    metadataJson = metadataJson,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun ActivityEntry.toEntity(): ActivityEntryEntity = ActivityEntryEntity(
    id = id,
    ownerType = ownerType.name,
    ownerId = ownerId,
    type = type.name,
    metadataJson = metadataJson,
    createdAt = createdAt,
    updatedAt = updatedAt,
)
