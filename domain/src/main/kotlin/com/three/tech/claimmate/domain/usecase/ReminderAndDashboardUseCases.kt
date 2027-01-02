package com.three.tech.claimmate.domain.usecase

import com.three.tech.claimmate.core.common.AppClock
import com.three.tech.claimmate.core.common.Money
import com.three.tech.claimmate.core.model.MaintenanceSchedule
import com.three.tech.claimmate.core.model.Purchase
import com.three.tech.claimmate.core.model.Refund
import com.three.tech.claimmate.core.model.RefundLifecycleStatus
import com.three.tech.claimmate.core.model.RefundReceipt
import com.three.tech.claimmate.core.model.ReminderOwnerType
import com.three.tech.claimmate.core.model.ReminderRule
import com.three.tech.claimmate.core.model.ReminderScheduleState
import com.three.tech.claimmate.core.model.ReturnLifecycleStatus
import com.three.tech.claimmate.core.model.ReturnRecord
import com.three.tech.claimmate.core.model.Warranty
import com.three.tech.claimmate.core.model.WarrantyStatus
import com.three.tech.claimmate.domain.repository.MaintenanceRepository
import com.three.tech.claimmate.domain.repository.PurchaseRepository
import com.three.tech.claimmate.domain.repository.RefundRepository
import com.three.tech.claimmate.domain.repository.ReturnRepository
import com.three.tech.claimmate.domain.repository.WarrantyRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

/**
 * Generates deterministic future reminder rules for warranties, returns, refunds, and maintenance.
 * Past dates are never scheduled as notification floods.
 */
class BuildReminderRulesUseCase @Inject constructor() {
    fun forWarranty(
        warranty: Warranty,
        today: LocalDate,
        hour: Int,
        minute: Int,
        now: java.time.Instant,
    ): List<ReminderRule> {
        val endDate = warranty.confirmedEndDate ?: return emptyList()
        return listOf(30L, 7L, 1L).mapNotNull { offset ->
            val due = endDate.minusDays(offset)
            if (due.isBefore(today)) return@mapNotNull null
            rule(ReminderOwnerType.WARRANTY, warranty.id, "before_${offset}d", due, hour, minute, now)
        }
    }

    fun forReturn(
        record: ReturnRecord,
        today: LocalDate,
        hour: Int,
        minute: Int,
        now: java.time.Instant,
    ): List<ReminderRule> {
        if (record.lifecycleStatus != ReturnLifecycleStatus.ELIGIBLE) return emptyList()
        val deadline = record.eligibilityDeadline ?: return emptyList()
        return listOf(3L, 1L).mapNotNull { offset ->
            val due = deadline.minusDays(offset)
            if (due.isBefore(today)) return@mapNotNull null
            rule(ReminderOwnerType.RETURN, record.id, "before_${offset}d", due, hour, minute, now)
        }
    }

    fun forRefund(
        refund: Refund,
        status: RefundLifecycleStatus,
        today: LocalDate,
        hour: Int,
        minute: Int,
        now: java.time.Instant,
    ): List<ReminderRule> {
        val isActive = status == RefundLifecycleStatus.PENDING ||
            status == RefundLifecycleStatus.PROCESSING ||
            status == RefundLifecycleStatus.PARTIALLY_RECEIVED
        if (!isActive) return emptyList()
        val expected = refund.expectedDate ?: return emptyList()
        val result = mutableListOf<ReminderRule>()
        if (!expected.isBefore(today)) {
            result += rule(ReminderOwnerType.REFUND, refund.id, "expected_date", expected, hour, minute, now)
        }
        val overdueFollowUp = expected.plusDays(2)
        if (!overdueFollowUp.isBefore(today)) {
            result += rule(ReminderOwnerType.REFUND, refund.id, "overdue_followup", overdueFollowUp, hour, minute, now)
        }
        return result
    }

    fun forMaintenance(
        schedule: MaintenanceSchedule,
        today: LocalDate,
        hour: Int,
        minute: Int,
        now: java.time.Instant,
    ): List<ReminderRule> {
        if (!schedule.active) return emptyList()
        val due = schedule.nextScheduledDate ?: return emptyList()
        if (due.isBefore(today)) return emptyList()
        return listOf(rule(ReminderOwnerType.MAINTENANCE, schedule.id, "due_date", due, hour, minute, now))
    }

    private fun rule(
        ownerType: ReminderOwnerType,
        ownerId: String,
        ruleKey: String,
        dueDate: LocalDate,
        hour: Int,
        minute: Int,
        now: java.time.Instant,
    ) = ReminderRule(
        id = UUID.nameUUIDFromBytes("${ownerType.name}:$ownerId:$ruleKey".toByteArray()).toString(),
        ownerType = ownerType,
        ownerId = ownerId,
        ruleKey = ruleKey,
        enabled = true,
        dueDate = dueDate,
        preferredHour = hour,
        preferredMinute = minute,
        scheduleState = ReminderScheduleState.PENDING_SCHEDULE,
        platformIdentifier = "${ownerType.name}:$ownerId:$ruleKey",
        createdAt = now,
        updatedAt = now,
    )
}

enum class AttentionType {
    OVERDUE_REFUND,
    RETURN_DEADLINE,
    EXPIRING_WARRANTY,
    MAINTENANCE_DUE,
}

data class AttentionItem(
    val id: String,
    val type: AttentionType,
    val targetOwnerId: String,
    val title: String,
    val dueDate: LocalDate,
    val isOverdue: Boolean,
)

data class DashboardSummary(
    val productCount: Int = 0,
    val activeWarrantyCount: Int = 0,
    val expiringWarrantyCount: Int = 0,
    val upcomingReturnCount: Int = 0,
    val overdueRefundCount: Int = 0,
    val activeRefundCount: Int = 0,
    val outstandingByCurrency: Map<String, Money> = emptyMap(),
    val nextMaintenance: MaintenanceSchedule? = null,
    val attentionItems: List<AttentionItem> = emptyList(),
    val recentPurchases: List<Purchase> = emptyList(),
)

class ObserveDashboardSummaryUseCase @Inject constructor(
    private val purchaseRepository: PurchaseRepository,
    private val warrantyRepository: WarrantyRepository,
    private val returnRepository: ReturnRepository,
    private val refundRepository: RefundRepository,
    private val maintenanceRepository: MaintenanceRepository,
    private val calculateWarrantyStatus: CalculateWarrantyStatusUseCase,
    private val isRefundOverdue: IsRefundOverdueUseCase,
    private val deriveRefundStatus: DeriveRefundStatusUseCase,
    private val groupOutstandingByCurrency: GroupOutstandingByCurrencyUseCase,
    private val appClock: AppClock,
) {
    operator fun invoke(): Flow<DashboardSummary> = combine(
        purchaseRepository.observePurchases(includeArchived = false),
        warrantyRepository.observeAllWarranties(),
        returnRepository.observeAllReturns(),
        refundRepository.observeRefunds(),
        refundRepository.observeAllReceipts(),
        maintenanceRepository.observeAllActiveSchedules(),
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val purchases = values[0] as List<Purchase>
        @Suppress("UNCHECKED_CAST")
        val warranties = values[1] as List<Warranty>
        @Suppress("UNCHECKED_CAST")
        val returns = values[2] as List<ReturnRecord>
        @Suppress("UNCHECKED_CAST")
        val refunds = values[3] as List<Refund>
        @Suppress("UNCHECKED_CAST")
        val receipts = values[4] as List<RefundReceipt>
        @Suppress("UNCHECKED_CAST")
        val schedules = values[5] as List<MaintenanceSchedule>

        val today = appClock.today()
        val purchasesById = purchases.associateBy { it.id }
        val receiptsByRefund = receipts.groupBy { it.refundId }

        var activeWarranties = 0
        var expiringWarranties = 0
        val attention = mutableListOf<AttentionItem>()

        warranties.forEach { w ->
            val purchase = purchasesById[w.purchaseId] ?: return@forEach
            when (calculateWarrantyStatus(w, today)) {
                WarrantyStatus.ACTIVE -> activeWarranties++
                WarrantyStatus.EXPIRING_SOON -> {
                    expiringWarranties++
                    w.confirmedEndDate?.let { due ->
                        attention += AttentionItem(
                            id = "w:${w.id}",
                            type = AttentionType.EXPIRING_WARRANTY,
                            targetOwnerId = purchase.id,
                            title = purchase.name,
                            dueDate = due,
                            isOverdue = false,
                        )
                    }
                }
                else -> Unit
            }
        }

        var upcomingReturns = 0
        returns.forEach { r ->
            val purchase = purchasesById[r.purchaseId] ?: return@forEach
            if (r.lifecycleStatus == ReturnLifecycleStatus.ELIGIBLE && r.eligibilityDeadline != null) {
                val deadline = r.eligibilityDeadline!!
                if (!today.isAfter(deadline) && deadline <= today.plusDays(14)) {
                    upcomingReturns++
                    attention += AttentionItem(
                        id = "ret:${r.id}",
                        type = AttentionType.RETURN_DEADLINE,
                        targetOwnerId = purchase.id,
                        title = purchase.name,
                        dueDate = deadline,
                        isOverdue = false,
                    )
                }
            }
        }

        var activeRefunds = 0
        var overdueRefunds = 0
        refunds.forEach { refund ->
            val refundReceipts = receiptsByRefund[refund.id].orEmpty()
            val status = deriveRefundStatus(refund, refundReceipts)
            val isActive = status == RefundLifecycleStatus.PENDING ||
                status == RefundLifecycleStatus.PROCESSING ||
                status == RefundLifecycleStatus.PARTIALLY_RECEIVED
            if (isActive) {
                activeRefunds++
                if (isRefundOverdue(refund, refundReceipts, today)) {
                    overdueRefunds++
                    refund.expectedDate?.let { due ->
                        attention += AttentionItem(
                            id = "ref:${refund.id}",
                            type = AttentionType.OVERDUE_REFUND,
                            targetOwnerId = refund.id,
                            title = refund.merchant,
                            dueDate = due,
                            isOverdue = true,
                        )
                    }
                }
            }
        }

        val nextMaint = schedules
            .filter { it.active && it.nextScheduledDate != null }
            .minByOrNull { it.nextScheduledDate!! }

        nextMaint?.nextScheduledDate?.let { due ->
            if (!due.isAfter(today.plusDays(14))) {
                attention += AttentionItem(
                    id = "mnt:${nextMaint.id}",
                    type = AttentionType.MAINTENANCE_DUE,
                    targetOwnerId = nextMaint.purchaseId,
                    title = nextMaint.title,
                    dueDate = due,
                    isOverdue = today.isAfter(due),
                )
            }
        }

        DashboardSummary(
            productCount = purchases.size,
            activeWarrantyCount = activeWarranties,
            expiringWarrantyCount = expiringWarranties,
            upcomingReturnCount = upcomingReturns,
            overdueRefundCount = overdueRefunds,
            activeRefundCount = activeRefunds,
            outstandingByCurrency = groupOutstandingByCurrency(refunds, receiptsByRefund),
            nextMaintenance = nextMaint,
            attentionItems = attention.sortedWith(
                compareByDescending<AttentionItem> { it.isOverdue }.thenBy { it.dueDate },
            ).take(6),
            recentPurchases = purchases.take(4),
        )
    }
}
