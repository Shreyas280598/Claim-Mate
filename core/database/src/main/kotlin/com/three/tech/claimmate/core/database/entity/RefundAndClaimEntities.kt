package com.three.tech.claimmate.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate

@Entity(
    tableName = "refunds",
    foreignKeys = [
        ForeignKey(
            entity = PurchaseEntity::class,
            parentColumns = ["id"],
            childColumns = ["purchaseId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = ReturnEntity::class,
            parentColumns = ["id"],
            childColumns = ["returnId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["purchaseId"]),
        Index(value = ["returnId"]),
        Index(value = ["requestDate"]),
        Index(value = ["expectedDate"]),
    ],
)
data class RefundEntity(
    @PrimaryKey val id: String,
    val purchaseId: String?,
    val returnId: String?,
    val merchant: String,
    val expectedAmountMinor: Long,
    val currencyCode: String,
    val requestDate: LocalDate,
    val expectedDate: LocalDate?,
    val lifecycleOverride: String,
    val orderReference: String?,
    val refundReference: String?,
    val notes: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)

@Entity(
    tableName = "refund_receipts",
    foreignKeys = [
        ForeignKey(
            entity = RefundEntity::class,
            parentColumns = ["id"],
            childColumns = ["refundId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["refundId"]),
        Index(value = ["receiptDate"]),
    ],
)
data class RefundReceiptEntity(
    @PrimaryKey val id: String,
    val refundId: String,
    val receivedAmountMinor: Long,
    val currencyCode: String,
    val receiptDate: LocalDate,
    val note: String?,
    val reversedAt: Instant?,
    val createdAt: Instant,
    val updatedAt: Instant,
)

@Entity(
    tableName = "follow_ups",
    foreignKeys = [
        ForeignKey(
            entity = RefundEntity::class,
            parentColumns = ["id"],
            childColumns = ["refundId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = PurchaseEntity::class,
            parentColumns = ["id"],
            childColumns = ["purchaseId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["refundId"]),
        Index(value = ["purchaseId"]),
        Index(value = ["contactDate"]),
    ],
)
data class FollowUpEntity(
    @PrimaryKey val id: String,
    val refundId: String?,
    val purchaseId: String?,
    val category: String,
    val requestedResolution: String?,
    val subject: String,
    val notes: String?,
    val contactDate: LocalDate,
    val contactStatus: String,
    val createdAt: Instant,
    val updatedAt: Instant,
)
