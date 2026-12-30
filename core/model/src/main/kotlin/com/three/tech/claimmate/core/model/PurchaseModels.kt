package com.three.tech.claimmate.core.model

import com.three.tech.claimmate.core.common.Money
import java.time.Instant
import java.time.LocalDate

data class Purchase(
    val id: String,
    val name: String,
    val purchaseDate: LocalDate,
    val amount: Money?,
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
) {
    val isArchived: Boolean get() = archivedAt != null
}

enum class WarrantyCoverageType {
    MANUFACTURER,
    EXTENDED,
    SELLER,
    OTHER,
}

enum class WarrantyStatus {
    UNKNOWN,
    UPCOMING,
    ACTIVE,
    EXPIRING_SOON,
    EXPIRED,
}

data class Warranty(
    val id: String,
    val purchaseId: String,
    val coverageType: WarrantyCoverageType,
    val confirmedStartDate: LocalDate?,
    val confirmedEndDate: LocalDate?,
    val durationMonths: Int?,
    val notes: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)

enum class ReturnLifecycleStatus {
    ELIGIBLE,
    REQUESTED,
    PICKUP_SCHEDULED,
    RETURNED,
    COMPLETED,
    CANCELLED,
    REJECTED,
}

enum class DerivedReturnDisplayStatus {
    ELIGIBLE,
    MISSED_DEADLINE,
    REQUESTED,
    PICKUP_SCHEDULED,
    RETURNED,
    COMPLETED,
    CANCELLED,
    REJECTED,
}

data class ReturnRecord(
    val id: String,
    val purchaseId: String,
    val eligibilityDeadline: LocalDate?,
    val lifecycleStatus: ReturnLifecycleStatus,
    val policyNote: String?,
    val requestDate: LocalDate?,
    val pickupDate: LocalDate?,
    val returnedDate: LocalDate?,
    val notes: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
)
