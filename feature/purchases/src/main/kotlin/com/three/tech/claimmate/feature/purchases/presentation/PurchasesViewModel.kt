package com.three.tech.claimmate.feature.purchases.presentation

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

data class PurchasesUiState(
    val isLoading: Boolean = true,
    val purchases: List<Purchase> = emptyList(),
)

sealed interface PurchasesUiEvent {
    data object AddPurchaseClicked : PurchasesUiEvent
    data class PurchaseClicked(val purchaseId: String) : PurchasesUiEvent
}

@HiltViewModel
class PurchasesViewModel @Inject constructor(
    purchaseRepository: PurchaseRepository,
) : ViewModel() {

    val uiState: StateFlow<PurchasesUiState> = purchaseRepository
        .observePurchases(includeArchived = false)
        .map { PurchasesUiState(isLoading = false, purchases = it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PurchasesUiState(),
        )
}
