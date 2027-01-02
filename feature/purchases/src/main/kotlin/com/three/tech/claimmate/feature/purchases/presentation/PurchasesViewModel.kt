package com.three.tech.claimmate.feature.purchases.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.three.tech.claimmate.core.common.AppClock
import com.three.tech.claimmate.core.model.DerivedReturnDisplayStatus
import com.three.tech.claimmate.core.model.Purchase
import com.three.tech.claimmate.core.model.ReturnLifecycleStatus
import com.three.tech.claimmate.core.model.ReturnRecord
import com.three.tech.claimmate.core.model.Warranty
import com.three.tech.claimmate.core.model.WarrantyStatus
import com.three.tech.claimmate.domain.repository.PurchaseRepository
import com.three.tech.claimmate.domain.repository.ReturnRepository
import com.three.tech.claimmate.domain.repository.WarrantyRepository
import com.three.tech.claimmate.domain.usecase.CalculateReturnEligibilityUseCase
import com.three.tech.claimmate.domain.usecase.CalculateWarrantyStatusUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

enum class PurchaseFilter {
    ALL,
    WARRANTY,
    RETURNS,
    ARCHIVED,
}

data class PurchaseListItem(
    val purchase: Purchase,
    val bestWarrantyStatus: WarrantyStatus = WarrantyStatus.UNKNOWN,
    val activeReturnStatus: DerivedReturnDisplayStatus? = null,
)

data class PurchasesUiState(
    val isLoading: Boolean = true,
    val query: String = "",
    val filter: PurchaseFilter = PurchaseFilter.ALL,
    val items: List<PurchaseListItem> = emptyList(),
    val totalCount: Int = 0,
)

sealed interface PurchasesUiEvent {
    data class QueryChanged(val query: String) : PurchasesUiEvent
    data class FilterSelected(val filter: PurchaseFilter) : PurchasesUiEvent
    data object AddPurchaseClicked : PurchasesUiEvent
    data class PurchaseClicked(val purchaseId: String) : PurchasesUiEvent
}

@HiltViewModel
class PurchasesViewModel @Inject constructor(
    purchaseRepository: PurchaseRepository,
    warrantyRepository: WarrantyRepository,
    returnRepository: ReturnRepository,
    private val calculateWarrantyStatus: CalculateWarrantyStatusUseCase,
    private val calculateReturnEligibility: CalculateReturnEligibilityUseCase,
    private val appClock: AppClock,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedFilter = MutableStateFlow(PurchaseFilter.ALL)

    val uiState: StateFlow<PurchasesUiState> = combine(
        purchaseRepository.observePurchases(includeArchived = true),
        warrantyRepository.observeAllWarranties(),
        returnRepository.observeAllReturns(),
        searchQuery,
        selectedFilter,
    ) { purchases, warranties, returns, query, filter ->
        val today = appClock.today()
        val warrantiesByPurchase = warranties.groupBy { it.purchaseId }
        val returnsByPurchase = returns.groupBy { it.purchaseId }

        val mapped = purchases.map { purchase ->
            val pWarranties = warrantiesByPurchase[purchase.id].orEmpty()
            val bestStatus = pickBestWarrantyStatus(pWarranties.map { calculateWarrantyStatus(it, today) })
            val pReturns = returnsByPurchase[purchase.id].orEmpty()
            val activeReturn = pReturns
                .firstOrNull {
                    it.lifecycleStatus == ReturnLifecycleStatus.ELIGIBLE ||
                        it.lifecycleStatus == ReturnLifecycleStatus.REQUESTED ||
                        it.lifecycleStatus == ReturnLifecycleStatus.PICKUP_SCHEDULED
                }
                ?.let { calculateReturnEligibility(it, today) }
            PurchaseListItem(
                purchase = purchase,
                bestWarrantyStatus = bestStatus,
                activeReturnStatus = activeReturn,
            )
        }

        val normalizedQuery = query.trim().lowercase()
        val filtered = mapped.filter { item ->
            val p = item.purchase
            val matchesFilter = when (filter) {
                PurchaseFilter.ALL -> !p.isArchived
                PurchaseFilter.WARRANTY -> !p.isArchived && (
                    item.bestWarrantyStatus == WarrantyStatus.ACTIVE ||
                        item.bestWarrantyStatus == WarrantyStatus.EXPIRING_SOON ||
                        item.bestWarrantyStatus == WarrantyStatus.UPCOMING
                    )
                PurchaseFilter.RETURNS -> !p.isArchived && item.activeReturnStatus != null
                PurchaseFilter.ARCHIVED -> p.isArchived
            }
            val matchesQuery = normalizedQuery.isEmpty() ||
                p.name.lowercase().contains(normalizedQuery) ||
                p.retailer?.lowercase()?.contains(normalizedQuery) == true ||
                p.model?.lowercase()?.contains(normalizedQuery) == true ||
                p.brand?.lowercase()?.contains(normalizedQuery) == true ||
                p.orderReference?.lowercase()?.contains(normalizedQuery) == true ||
                p.invoiceNumber?.lowercase()?.contains(normalizedQuery) == true
            matchesFilter && matchesQuery
        }

        PurchasesUiState(
            isLoading = false,
            query = query,
            filter = filter,
            items = filtered,
            totalCount = purchases.count { !it.isArchived },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PurchasesUiState(),
    )

    fun onEvent(event: PurchasesUiEvent) {
        when (event) {
            is PurchasesUiEvent.QueryChanged -> searchQuery.update { event.query }
            is PurchasesUiEvent.FilterSelected -> selectedFilter.update { event.filter }
            PurchasesUiEvent.AddPurchaseClicked, is PurchasesUiEvent.PurchaseClicked -> Unit
        }
    }

    private fun pickBestWarrantyStatus(statuses: List<WarrantyStatus>): WarrantyStatus = when {
        WarrantyStatus.EXPIRING_SOON in statuses -> WarrantyStatus.EXPIRING_SOON
        WarrantyStatus.ACTIVE in statuses -> WarrantyStatus.ACTIVE
        WarrantyStatus.UPCOMING in statuses -> WarrantyStatus.UPCOMING
        WarrantyStatus.EXPIRED in statuses -> WarrantyStatus.EXPIRED
        else -> WarrantyStatus.UNKNOWN
    }
}
