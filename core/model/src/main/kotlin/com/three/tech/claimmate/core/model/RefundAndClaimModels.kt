package com.three.tech.claimmate.core.model

import com.three.tech.claimmate.core.common.Money
import java.time.Instant
import java.time.LocalDate

enum class RefundLifecycleOverride {
    NONE,
    PROCESSING,
    REJECTED,
    CANCELLED,
}

enum class RefundLifecycleStatus {
    PENDING,
    PROCESSING,
    PARTIALLY_RECEIVED,
    RECEIVED,
    REJECTED,
    CANCELLED,
}

data class Refund(
    val id: String,
    val purchaseId: String?,
    val returnId: String?,
    val merchant: String,
    val expectedAmount: Money,
    val requestDate: LocalDate,
    val expectedDate: LocalDate?,
    val lifecycleOverride: RefundLifecycleOverride,
    val orderReference: String?,
    val refundReference: String?,
    val notes: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)

data class RefundReceipt(
    val id: String,
    val refundId: String,
    val receivedAmount: Money,
    val receiptDate: LocalDate,
    val note: String?,
    val reversedAt: Instant?,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    val isReversed: Boolean get() = reversedAt != null
}

enum class FollowUpCategory {
    MISSING_REFUND,
    DAMAGED_PRODUCT,
    REJECTED_WARRANTY,
    REJECTED_RETURN,
    DELAYED_SERVICE,
    WRONG_ITEM,
    OTHER,
}

enum class ContactStatus {
    DRAFT_PREPARED,
    USER_SENT_EMAIL,
    USER_SHARED,
    MERCHANT_REPLIED,
    RESOLVED,
}

data class FollowUpRecord(
    val id: String,
    val refundId: String?,
    val purchaseId: String?,
    val category: FollowUpCategory,
    val requestedResolution: String?,
    val subject: String,
    val notes: String?,
    val contactDate: LocalDate,
    val contactStatus: ContactStatus,
    val createdAt: Instant,
    val updatedAt: Instant,
)
