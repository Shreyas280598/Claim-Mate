package com.three.tech.claimmate.domain.usecase

import com.three.tech.claimmate.core.common.AppResult
import com.three.tech.claimmate.core.common.DomainError
import com.three.tech.claimmate.core.common.ValidationReason
import com.three.tech.claimmate.core.model.DerivedReturnDisplayStatus
import com.three.tech.claimmate.core.model.ReturnLifecycleStatus
import com.three.tech.claimmate.core.model.ReturnRecord
import com.three.tech.claimmate.core.model.Warranty
import com.three.tech.claimmate.core.model.WarrantyStatus
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject

/**
 * Calculates warranty expiry using calendar months (e.g., Jan 31 + 1 month = Feb 28/29).
 * Users can always override the calculated date before saving.
 */
class CalculateWarrantyExpiryUseCase @Inject constructor() {
    operator fun invoke(startDate: LocalDate, durationMonths: Int): AppResult<LocalDate> {
        if (durationMonths <= 0) {
            return AppResult.Error(DomainError.Validation(mapOf("durationMonths" to ValidationReason.MUST_BE_POSITIVE)))
        }
        return AppResult.Success(startDate.plusMonths(durationMonths.toLong()))
    }
}

/**
 * Derives warranty display status relative to [today].
 * Expiry day is inclusive: on [Warranty.confirmedEndDate], warranty is EXPIRING_SOON (0 days left).
 */
class CalculateWarrantyStatusUseCase @Inject constructor() {
    operator fun invoke(warranty: Warranty, today: LocalDate): WarrantyStatus {
        val endDate = warranty.confirmedEndDate ?: return WarrantyStatus.UNKNOWN
        val startDate = warranty.confirmedStartDate
        if (startDate != null && today.isBefore(startDate)) {
            return WarrantyStatus.UPCOMING
        }
        if (today.isAfter(endDate)) {
            return WarrantyStatus.EXPIRED
        }
        val daysRemaining = ChronoUnit.DAYS.between(today, endDate)
        return if (daysRemaining <= EXPIRING_SOON_DAYS) {
            WarrantyStatus.EXPIRING_SOON
        } else {
            WarrantyStatus.ACTIVE
        }
    }

    companion object {
        const val EXPIRING_SOON_DAYS = 30L
    }
}

/**
 * Derives return display status. MISSED_DEADLINE is only derived when the return was never
 * requested and [today] is strictly after the user-confirmed [ReturnRecord.eligibilityDeadline].
 */
class CalculateReturnEligibilityUseCase @Inject constructor() {
    operator fun invoke(record: ReturnRecord, today: LocalDate): DerivedReturnDisplayStatus {
        val deadline = record.eligibilityDeadline
        return when (record.lifecycleStatus) {
            ReturnLifecycleStatus.ELIGIBLE -> {
                if (deadline != null && today.isAfter(deadline)) {
                    DerivedReturnDisplayStatus.MISSED_DEADLINE
                } else {
                    DerivedReturnDisplayStatus.ELIGIBLE
                }
            }
            ReturnLifecycleStatus.REQUESTED -> DerivedReturnDisplayStatus.REQUESTED
            ReturnLifecycleStatus.PICKUP_SCHEDULED -> DerivedReturnDisplayStatus.PICKUP_SCHEDULED
            ReturnLifecycleStatus.RETURNED -> DerivedReturnDisplayStatus.RETURNED
            ReturnLifecycleStatus.COMPLETED -> DerivedReturnDisplayStatus.COMPLETED
            ReturnLifecycleStatus.CANCELLED -> DerivedReturnDisplayStatus.CANCELLED
            ReturnLifecycleStatus.REJECTED -> DerivedReturnDisplayStatus.REJECTED
        }
    }
}

/**
 * Enforces the return lifecycle state machine unless the user explicitly confirms a manual correction.
 */
class ValidateReturnTransitionUseCase @Inject constructor() {
    private val allowedTransitions: Map<ReturnLifecycleStatus, Set<ReturnLifecycleStatus>> = mapOf(
        ReturnLifecycleStatus.ELIGIBLE to setOf(
            ReturnLifecycleStatus.REQUESTED,
            ReturnLifecycleStatus.CANCELLED,
        ),
        ReturnLifecycleStatus.REQUESTED to setOf(
            ReturnLifecycleStatus.PICKUP_SCHEDULED,
            ReturnLifecycleStatus.RETURNED,
            ReturnLifecycleStatus.CANCELLED,
            ReturnLifecycleStatus.REJECTED,
        ),
        ReturnLifecycleStatus.PICKUP_SCHEDULED to setOf(
            ReturnLifecycleStatus.RETURNED,
            ReturnLifecycleStatus.CANCELLED,
            ReturnLifecycleStatus.REJECTED,
        ),
        ReturnLifecycleStatus.RETURNED to setOf(
            ReturnLifecycleStatus.COMPLETED,
            ReturnLifecycleStatus.REJECTED,
        ),
        ReturnLifecycleStatus.COMPLETED to emptySet(),
        ReturnLifecycleStatus.CANCELLED to emptySet(),
        ReturnLifecycleStatus.REJECTED to emptySet(),
    )

    operator fun invoke(
        from: ReturnLifecycleStatus,
        to: ReturnLifecycleStatus,
        allowManualCorrection: Boolean = false,
    ): AppResult<Unit> {
        if (from == to || allowManualCorrection) return AppResult.Success(Unit)
        val allowed = allowedTransitions[from].orEmpty()
        return if (to in allowed) {
            AppResult.Success(Unit)
        } else {
            AppResult.Error(DomainError.Validation(mapOf("status" to ValidationReason.INVALID_STATE_TRANSITION)))
        }
    }

    fun nextAllowedStatuses(current: ReturnLifecycleStatus): Set<ReturnLifecycleStatus> =
        allowedTransitions[current].orEmpty()
}
