package com.three.tech.claimmate.domain.usecase

import com.three.tech.claimmate.core.common.AppResult
import com.three.tech.claimmate.core.common.DomainError
import com.three.tech.claimmate.core.common.Money
import com.three.tech.claimmate.core.common.ValidationReason
import com.three.tech.claimmate.core.model.DerivedReturnDisplayStatus
import com.three.tech.claimmate.core.model.FollowUpCategory
import com.three.tech.claimmate.core.model.MaintenanceRecurrence
import com.three.tech.claimmate.core.model.RecurrenceUnit
import com.three.tech.claimmate.core.model.Refund
import com.three.tech.claimmate.core.model.RefundLifecycleOverride
import com.three.tech.claimmate.core.model.RefundLifecycleStatus
import com.three.tech.claimmate.core.model.RefundReceipt
import com.three.tech.claimmate.core.model.ReturnLifecycleStatus
import com.three.tech.claimmate.core.model.ReturnRecord
import com.three.tech.claimmate.core.model.Warranty
import com.three.tech.claimmate.core.model.WarrantyCoverageType
import com.three.tech.claimmate.core.model.WarrantyStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class DomainRulesTest {

    private val now = Instant.parse("2026-12-30T08:00:00Z")

    @Test
    fun `warranty expiry handles month-end and leap years`() {
        val calc = CalculateWarrantyExpiryUseCase()
        assertEquals(
            AppResult.Success(LocalDate.of(2025, 2, 28)),
            calc(LocalDate.of(2025, 1, 31), 1),
        )
        assertEquals(
            AppResult.Success(LocalDate.of(2024, 2, 29)),
            calc(LocalDate.of(2024, 1, 31), 1),
        )
        assertTrue(calc(LocalDate.of(2025, 1, 1), 0) is AppResult.Error)
    }

    @Test
    fun `warranty status derives unknown, upcoming, active, expiring soon and expired inclusively`() {
        val status = CalculateWarrantyStatusUseCase()
        val today = LocalDate.of(2026, 6, 1)

        fun warranty(start: LocalDate?, end: LocalDate?) = Warranty(
            id = "w1",
            purchaseId = "p1",
            coverageType = WarrantyCoverageType.MANUFACTURER,
            confirmedStartDate = start,
            confirmedEndDate = end,
            durationMonths = null,
            notes = null,
            createdAt = now,
            updatedAt = now,
        )

        assertEquals(WarrantyStatus.UNKNOWN, status(warranty(today, null), today))
        assertEquals(WarrantyStatus.UPCOMING, status(warranty(today.plusDays(1), today.plusDays(100)), today))
        assertEquals(WarrantyStatus.ACTIVE, status(warranty(today.minusDays(10), today.plusDays(31)), today))
        assertEquals(WarrantyStatus.EXPIRING_SOON, status(warranty(today.minusDays(10), today.plusDays(30)), today))
        assertEquals(WarrantyStatus.EXPIRING_SOON, status(warranty(today.minusDays(10), today), today))
        assertEquals(WarrantyStatus.EXPIRED, status(warranty(today.minusDays(10), today.minusDays(1)), today))
    }

    @Test
    fun `return eligibility marks missed only when still eligible and enforces transitions`() {
        val eligibility = CalculateReturnEligibilityUseCase()
        val validate = ValidateReturnTransitionUseCase()
        val today = LocalDate.of(2026, 6, 10)

        val unrequested = ReturnRecord("r1", "p1", today.minusDays(1), ReturnLifecycleStatus.ELIGIBLE, null, null, null, null, null, now, now)
        val requested = unrequested.copy(lifecycleStatus = ReturnLifecycleStatus.REQUESTED)

        assertEquals(DerivedReturnDisplayStatus.MISSED_DEADLINE, eligibility(unrequested, today))
        assertEquals(DerivedReturnDisplayStatus.REQUESTED, eligibility(requested, today))

        assertTrue(validate(ReturnLifecycleStatus.ELIGIBLE, ReturnLifecycleStatus.REQUESTED) is AppResult.Success)
        assertTrue(validate(ReturnLifecycleStatus.ELIGIBLE, ReturnLifecycleStatus.COMPLETED) is AppResult.Error)
        assertTrue(validate(ReturnLifecycleStatus.COMPLETED, ReturnLifecycleStatus.ELIGIBLE) is AppResult.Error)
        assertTrue(validate(ReturnLifecycleStatus.COMPLETED, ReturnLifecycleStatus.ELIGIBLE, allowManualCorrection = true) is AppResult.Success)
    }

    @Test
    fun `refund partial receipt, full receipt, reversal, overpayment and overdue rules`() {
        val outstanding = CalculateOutstandingRefundUseCase()
        val deriveStatus = DeriveRefundStatusUseCase(outstanding)
        val overdue = IsRefundOverdueUseCase(outstanding, deriveStatus)
        val validateReceipt = ValidateRefundReceiptUseCase(outstanding)
        val today = LocalDate.of(2026, 6, 15)

        val refund = Refund(
            id = "ref1",
            purchaseId = null,
            returnId = null,
            merchant = "Store",
            expectedAmount = Money(499_900L, "INR"),
            requestDate = today.minusDays(10),
            expectedDate = today.minusDays(1),
            lifecycleOverride = RefundLifecycleOverride.NONE,
            orderReference = "ORD-123",
            refundReference = null,
            notes = null,
            createdAt = now,
            updatedAt = now,
        )

        val firstReceipt = RefundReceipt("rc1", "ref1", Money(200_000L, "INR"), today.minusDays(2), null, null, now, now)
        assertEquals(Money(299_900L, "INR"), outstanding(refund, listOf(firstReceipt)))
        assertEquals(RefundLifecycleStatus.PARTIALLY_RECEIVED, deriveStatus(refund, listOf(firstReceipt)))
        assertTrue(overdue(refund, listOf(firstReceipt), today))

        // Overpayment rejected
        assertEquals(
            AppResult.Error(DomainError.Validation(mapOf("amount" to ValidationReason.EXCEEDS_EXPECTED_AMOUNT))),
            validateReceipt(refund, listOf(firstReceipt), Money(300_000L, "INR")),
        )

        // Exact remaining resolves it and clears overdue
        val finalReceipt = RefundReceipt("rc2", "ref1", Money(299_900L, "INR"), today, null, null, now, now)
        assertEquals(Money(0L, "INR"), outstanding(refund, listOf(firstReceipt, finalReceipt)))
        assertEquals(RefundLifecycleStatus.RECEIVED, deriveStatus(refund, listOf(firstReceipt, finalReceipt)))
        assertFalse(overdue(refund, listOf(firstReceipt, finalReceipt), today))

        // Reversed receipt restores outstanding amount
        val reversed = finalReceipt.copy(reversedAt = now)
        assertEquals(Money(299_900L, "INR"), outstanding(refund, listOf(firstReceipt, reversed)))

        // No expected date is never overdue
        assertFalse(overdue(refund.copy(expectedDate = null), emptyList(), today))
    }

    @Test
    fun `multi-currency grouping keeps currencies separate and excludes cancelled refunds`() {
        val outstanding = CalculateOutstandingRefundUseCase()
        val deriveStatus = DeriveRefundStatusUseCase(outstanding)
        val group = GroupOutstandingByCurrencyUseCase(outstanding, deriveStatus)
        val date = LocalDate.of(2026, 6, 1)

        val rInr = Refund("1", null, null, "A", Money(100_00L, "INR"), date, null, RefundLifecycleOverride.NONE, null, null, null, now, now)
        val rUsd = Refund("2", null, null, "B", Money(50_00L, "USD"), date, null, RefundLifecycleOverride.NONE, null, null, null, now, now)
        val rCancelled = Refund("3", null, null, "C", Money(999_00L, "INR"), date, null, RefundLifecycleOverride.CANCELLED, null, null, null, now, now)

        val grouped = group(listOf(rInr, rUsd, rCancelled), emptyMap())
        assertEquals(Money(100_00L, "INR"), grouped["INR"])
        assertEquals(Money(50_00L, "USD"), grouped["USD"])
    }

    @Test
    fun `maintenance recurrence uses calendar arithmetic and complaint draft uses placeholders`() {
        val nextDate = CalculateNextMaintenanceDateUseCase()
        assertEquals(
            LocalDate.of(2025, 2, 28),
            nextDate(LocalDate.of(2025, 1, 31), MaintenanceRecurrence(1, RecurrenceUnit.MONTHS)),
        )
        assertEquals(
            LocalDate.of(2025, 2, 28),
            nextDate(LocalDate.of(2024, 2, 29), MaintenanceRecurrence(1, RecurrenceUnit.YEARS)),
        )

        val draft = GenerateComplaintDraftUseCase()(
            category = FollowUpCategory.MISSING_REFUND,
            purchase = null,
            refund = null,
            outstandingFormatted = null,
            requestedResolution = "",
            description = "",
            today = LocalDate.of(2026, 6, 1),
        )
        assertTrue(draft.subject.contains("[Product / Service Name]"))
        assertTrue(draft.body.contains("[Merchant Name]"))
        assertTrue(draft.body.contains("[Your Name]"))
    }

    @Test
    fun `ocr parser extracts clear invoice candidates conservatively`() {
        val parse = ParseInvoiceTextUseCase()
        val result = parse(
            """
            Acme Electronics
            Invoice No: INV-2026-88
            Order ID: ORD-77123
            Date: 2026-05-12
            Grand Total: ₹4,999.00
            """.trimIndent(),
        )
        assertEquals("Acme Electronics", result.candidateMerchant)
        assertEquals("INV-2026-88", result.candidateInvoiceNumber)
        assertEquals("ORD-77123", result.candidateOrderReference)
        assertEquals(LocalDate.of(2026, 5, 12), result.candidatePurchaseDate)
        assertEquals("4999.00", result.candidateAmountText)
        assertEquals("INR", result.candidateCurrencyCode)
    }

    @Test
    fun `reminder rules skip past dates and cancel for resolved refunds`() {
        val builder = BuildReminderRulesUseCase()
        val today = LocalDate.of(2026, 6, 10)
        val warranty = Warranty("w1", "p1", WarrantyCoverageType.MANUFACTURER, today.minusMonths(6), today.plusDays(10), null, null, now, now)
        val rules = builder.forWarranty(warranty, today, 9, 0, now)
        // 30 days before is in the past; only 7d and 1d should be emitted
        assertEquals(2, rules.size)
        assertEquals(listOf("before_7d", "before_1d"), rules.map { it.ruleKey })

        val refund = Refund("r1", null, null, "Store", Money(1000L, "INR"), today, today.plusDays(5), RefundLifecycleOverride.NONE, null, null, null, now, now)
        assertTrue(builder.forRefund(refund, RefundLifecycleStatus.RECEIVED, today, 9, 0, now).isEmpty())
        assertEquals(2, builder.forRefund(refund, RefundLifecycleStatus.PENDING, today, 9, 0, now).size)
    }
}
