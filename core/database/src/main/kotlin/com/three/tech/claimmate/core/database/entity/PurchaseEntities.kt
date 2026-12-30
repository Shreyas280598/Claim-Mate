package com.three.tech.claimmate.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate

@Entity(
    tableName = "purchases",
    indices = [
        Index(value = ["purchaseDate"]),
        Index(value = ["archivedAt"]),
        Index(value = ["retailer"]),
        Index(value = ["category"]),
    ],
)
data class PurchaseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val purchaseDate: LocalDate,
    val amountMinor: Long?,
    val currencyCode: String?,
    val retailer: String?,
    val category: String?,
    val brand: String?,
    val model: String?,
    val serialNumber: String?,
    val orderReference: String?,
    val invoiceNumber: String?,
    val notes: String?,
    val archivedAt: Instant?,
    val createdAt: Instant,
    val updatedAt: Instant,
)

@Entity(
    tableName = "warranties",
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
        Index(value = ["confirmedEndDate"]),
    ],
)
data class WarrantyEntity(
    @PrimaryKey val id: String,
    val purchaseId: String,
    val coverageType: String,
    val confirmedStartDate: LocalDate?,
    val confirmedEndDate: LocalDate?,
    val durationMonths: Int?,
    val notes: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)

@Entity(
    tableName = "returns",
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
        Index(value = ["eligibilityDeadline"]),
        Index(value = ["lifecycleStatus"]),
    ],
)
data class ReturnEntity(
    @PrimaryKey val id: String,
    val purchaseId: String,
    val eligibilityDeadline: LocalDate?,
    val lifecycleStatus: String,
    val policyNote: String?,
    val requestDate: LocalDate?,
    val pickupDate: LocalDate?,
    val returnedDate: LocalDate?,
    val notes: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)
