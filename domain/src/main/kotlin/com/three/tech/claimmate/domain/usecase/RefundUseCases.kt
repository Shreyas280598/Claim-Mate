package com.three.tech.claimmate.domain.usecase

import com.three.tech.claimmate.core.common.AppResult
import com.three.tech.claimmate.core.common.DomainError
import com.three.tech.claimmate.core.common.Money
import com.three.tech.claimmate.core.common.ValidationReason
import com.three.tech.claimmate.core.model.Refund
import com.three.tech.claimmate.core.model.RefundLifecycleOverride
import com.three.tech.claimmate.core.model.RefundLifecycleStatus
import com.three.tech.claimmate.core.model.RefundReceipt
import java.time.LocalDate
import javax.inject.Inject

/**
 * Computes received and outstanding totals strictly in integer minor units for a single refund.
 */
class CalculateOutstandingRefundUseCase @Inject constructor() {
    operator fun invoke(refund: Refund, receipts: List<RefundReceipt>): Money {
        val currency = refund.expectedAmount.currencyCode
        val totalReceivedMinor = receipts
            .asSequence()
            .filter { !it.isReversed && it.receivedAmount.currencyCode == currency }
            .fold(0L) { acc, entry -> Math.addExact(acc, entry.receivedAmount.amountMinor) }
        val outstandingMinor = (refund.expectedAmount.amountMinor - totalReceivedMinor).coerceAtLeast(0L)
        return Money(amountMinor = outstandingMinor, currencyCode = currency)
    }

    fun totalReceived(refund: Refund, receipts: List<RefundReceipt>): Money {
        val currency = refund.expectedAmount.currencyCode
        val totalReceivedMinor = receipts
            .asSequence()
            .filter { !it.isReversed && it.receivedAmount.currencyCode == currency }
            .fold(0L) { acc, entry -> Math.addExact(acc, entry.receivedAmount.amountMinor) }
        return Money(amountMinor = totalReceivedMinor, currencyCode = currency)
    }
}

/**
 * Derives the effective refund status from user overrides and non-reversed receipts.
 */
class DeriveRefundStatusUseCase @Inject constructor(
    private val calculateOutstanding: CalculateOutstandingRefundUseCase,
) {
    operator fun invoke(refund: Refund, receipts: List<RefundReceipt>): RefundLifecycleStatus {
        when (refund.lifecycleOverride) {
            RefundLifecycleOverride.REJECTED -> return RefundLifecycleStatus.REJECTED
            RefundLifecycleOverride.CANCELLED -> return RefundLifecycleStatus.CANCELLED
            else -> Unit
        }
        val received = calculateOutstanding.totalReceived(refund, receipts).amountMinor
        val expected = refund.expectedAmount.amountMinor
        return when {
            received >= expected && expected > 0L -> RefundLifecycleStatus.RECEIVED
            received > 0L -> RefundLifecycleStatus.PARTIALLY_RECEIVED
            refund.lifecycleOverride == RefundLifecycleOverride.PROCESSING -> RefundLifecycleStatus.PROCESSING
            else -> RefundLifecycleStatus.PENDING
        }
    }
}

/**
 * Overdue is strictly derived: outstanding > 0 AND active AND expected date exists AND today > expectedDate.
 */
class IsRefundOverdueUseCase @Inject constructor(
    private val calculateOutstanding: CalculateOutstandingRefundUseCase,
    private val deriveStatus: DeriveRefundStatusUseCase,
) {
    operator fun invoke(refund: Refund, receipts: List<RefundReceipt>, today: LocalDate): Boolean {
        val expectedDate = refund.expectedDate ?: return false
        val status = deriveStatus(refund, receipts)
        val isActive = status == RefundLifecycleStatus.PENDING ||
            status == RefundLifecycleStatus.PROCESSING ||
            status == RefundLifecycleStatus.PARTIALLY_RECEIVED
        val outstanding = calculateOutstanding(refund, receipts).amountMinor
        return isActive && outstanding > 0L && today.isAfter(expectedDate)
    }
}

/**
 * Validates a new receipt entry against currency, sign, and remaining expected amount.
 */
class ValidateRefundReceiptUseCase @Inject constructor(
    private val calculateOutstanding: CalculateOutstandingRefundUseCase,
) {
    operator fun invoke(
        refund: Refund,
        existingReceipts: List<RefundReceipt>,
        newAmount: Money,
    ): AppResult<Unit> {
        if (newAmount.currencyCode != refund.expectedAmount.currencyCode) {
            return AppResult.Error(DomainError.Validation(mapOf("currency" to ValidationReason.INVALID_CURRENCY)))
        }
        if (newAmount.amountMinor <= 0L) {
            return AppResult.Error(DomainError.Validation(mapOf("amount" to ValidationReason.MUST_BE_POSITIVE)))
        }
        val statusOverride = refund.lifecycleOverride
        if (statusOverride == RefundLifecycleOverride.CANCELLED || statusOverride == RefundLifecycleOverride.REJECTED) {
            return AppResult.Error(DomainError.Validation(mapOf("status" to ValidationReason.INVALID_STATE_TRANSITION)))
        }
        val outstanding = calculateOutstanding(refund, existingReceipts).amountMinor
        if (newAmount.amountMinor > outstanding) {
            return AppResult.Error(DomainError.Validation(mapOf("amount" to ValidationReason.EXCEEDS_EXPECTED_AMOUNT)))
        }
        return AppResult.Success(Unit)
    }
}

/**
 * Groups active outstanding refund totals strictly by ISO currency code (never mixes currencies).
 */
class GroupOutstandingByCurrencyUseCase @Inject constructor(
    private val calculateOutstanding: CalculateOutstandingRefundUseCase,
    private val deriveStatus: DeriveRefundStatusUseCase,
) {
    operator fun invoke(
        refunds: List<Refund>,
        receiptsByRefundId: Map<String, List<RefundReceipt>>,
    ): Map<String, Money> {
        val totals = sortedMapOf<String, Long>()
        refunds.forEach { refund ->
            val receipts = receiptsByRefundId[refund.id].orEmpty()
            val status = deriveStatus(refund, receipts)
            val isActive = status == RefundLifecycleStatus.PENDING ||
                status == RefundLifecycleStatus.PROCESSING ||
                status == RefundLifecycleStatus.PARTIALLY_RECEIVED
            if (isActive) {
                val outstanding = calculateOutstanding(refund, receipts)
                if (outstanding.amountMinor > 0L) {
                    val prev = totals[outstanding.currencyCode] ?: 0L
                    totals[outstanding.currencyCode] = Math.addExact(prev, outstanding.amountMinor)
                }
            }
        }
        return totals.mapValues { (code, minor) -> Money(amountMinor = minor, currencyCode = code) }
    }
}
