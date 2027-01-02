package com.three.tech.claimmate.feature.refunds.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.three.tech.claimmate.core.common.AppClock
import com.three.tech.claimmate.core.common.Money
import com.three.tech.claimmate.core.model.Refund
import com.three.tech.claimmate.core.model.RefundLifecycleStatus
import com.three.tech.claimmate.domain.repository.RefundRepository
import com.three.tech.claimmate.domain.usecase.CalculateOutstandingRefundUseCase
import com.three.tech.claimmate.domain.usecase.DeriveRefundStatusUseCase
import com.three.tech.claimmate.domain.usecase.GroupOutstandingByCurrencyUseCase
import com.three.tech.claimmate.domain.usecase.IsRefundOverdueUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

enum class RefundFilter {
    ALL,
    ACTIVE,
    OVERDUE,
    RECEIVED,
    CLOSED,
}

data class RefundListItem(
    val refund: Refund,
    val status: RefundLifecycleStatus,
    val outstanding: Money,
    val received: Money,
    val isOverdue: Boolean,
)

data class RefundsUiState(
    val isLoading: Boolean = true,
    val filter: RefundFilter = RefundFilter.ALL,
    val items: List<RefundListItem> = emptyList(),
    val outstandingByCurrency: Map<String, Money> = emptyMap(),
    val overdueCount: Int = 0,
    val totalCount: Int = 0,
)

@HiltViewModel
class RefundsViewModel @Inject constructor(
    refundRepository: RefundRepository,
    private val calculateOutstanding: CalculateOutstandingRefundUseCase,
    private val deriveStatus: DeriveRefundStatusUseCase,
    private val isRefundOverdue: IsRefundOverdueUseCase,
    private val groupOutstandingByCurrency: GroupOutstandingByCurrencyUseCase,
    private val appClock: AppClock,
) : ViewModel() {

    private val selectedFilter = MutableStateFlow(RefundFilter.ALL)

    val uiState: StateFlow<RefundsUiState> = combine(
        refundRepository.observeRefunds(),
        refundRepository.observeAllReceipts(),
        selectedFilter,
    ) { refunds, allReceipts, filter ->
        val today = appClock.today()
        val receiptsByRefund = allReceipts.groupBy { it.refundId }
        val totals = groupOutstandingByCurrency(refunds, receiptsByRefund)

        val mapped = refunds.map { refund ->
            val receipts = receiptsByRefund[refund.id].orEmpty()
            RefundListItem(
                refund = refund,
                status = deriveStatus(refund, receipts),
                outstanding = calculateOutstanding(refund, receipts),
                received = calculateOutstanding.totalReceived(refund, receipts),
                isOverdue = isRefundOverdue(refund, receipts, today),
            )
        }

        val filtered = mapped.filter { item ->
            when (filter) {
                RefundFilter.ALL -> true
                RefundFilter.ACTIVE -> item.status == RefundLifecycleStatus.PENDING ||
                    item.status == RefundLifecycleStatus.PROCESSING ||
                    item.status == RefundLifecycleStatus.PARTIALLY_RECEIVED
                RefundFilter.OVERDUE -> item.isOverdue
                RefundFilter.RECEIVED -> item.status == RefundLifecycleStatus.RECEIVED
                RefundFilter.CLOSED -> item.status == RefundLifecycleStatus.REJECTED ||
                    item.status == RefundLifecycleStatus.CANCELLED
            }
        }

        RefundsUiState(
            isLoading = false,
            filter = filter,
            items = filtered,
            outstandingByCurrency = totals,
            overdueCount = mapped.count { it.isOverdue },
            totalCount = refunds.size,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RefundsUiState(),
    )

    fun selectFilter(filter: RefundFilter) = selectedFilter.update { filter }
}
