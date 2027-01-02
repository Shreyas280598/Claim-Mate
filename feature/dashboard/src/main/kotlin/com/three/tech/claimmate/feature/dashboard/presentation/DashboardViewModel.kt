package com.three.tech.claimmate.feature.dashboard.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.three.tech.claimmate.domain.usecase.DashboardSummary
import com.three.tech.claimmate.domain.usecase.ObserveDashboardSummaryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class DashboardUiState(
    val isLoading: Boolean = true,
    val summary: DashboardSummary = DashboardSummary(),
)

sealed interface DashboardUiEvent {
    data object AddPurchaseClicked : DashboardUiEvent
    data object AddRefundClicked : DashboardUiEvent
}

@HiltViewModel
class DashboardViewModel @Inject constructor(
    observeDashboardSummary: ObserveDashboardSummaryUseCase,
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> = observeDashboardSummary()
        .map { summary -> DashboardUiState(isLoading = false, summary = summary) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DashboardUiState(),
        )
}
