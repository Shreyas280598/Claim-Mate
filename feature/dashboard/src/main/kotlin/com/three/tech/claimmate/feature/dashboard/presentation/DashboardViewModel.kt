package com.three.tech.claimmate.feature.dashboard.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.three.tech.claimmate.core.model.Purchase
import com.three.tech.claimmate.domain.repository.PurchaseRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class DashboardUiState(
    val isLoading: Boolean = true,
    val purchaseCount: Int = 0,
    val recentPurchases: List<Purchase> = emptyList(),
)

sealed interface DashboardUiEvent {
    data object AddPurchaseClicked : DashboardUiEvent
    data object AddRefundClicked : DashboardUiEvent
}

@HiltViewModel
class DashboardViewModel @Inject constructor(
    purchaseRepository: PurchaseRepository,
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = purchaseRepository
        .observePurchases(includeArchived = false)
        .map { purchases ->
            DashboardUiState(
                isLoading = false,
                purchaseCount = purchases.size,
                recentPurchases = purchases.take(5),
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DashboardUiState(),
        )
}
