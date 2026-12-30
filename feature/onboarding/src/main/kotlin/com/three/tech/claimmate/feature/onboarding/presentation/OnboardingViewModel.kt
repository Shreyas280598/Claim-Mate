package com.three.tech.claimmate.feature.onboarding.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.three.tech.claimmate.core.common.AppResult
import com.three.tech.claimmate.domain.usecase.CompleteOnboardingUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OnboardingUiState(
    val currentPage: Int = 0,
    val totalPages: Int = 3,
    val isSubmitting: Boolean = false,
)

sealed interface OnboardingUiEvent {
    data class PageChanged(val page: Int) : OnboardingUiEvent
    data object NextClicked : OnboardingUiEvent
    data object SkipClicked : OnboardingUiEvent
    data object GetStartedClicked : OnboardingUiEvent
}

sealed interface OnboardingUiEffect {
    data object NavigateHome : OnboardingUiEffect
}

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val completeOnboardingUseCase: CompleteOnboardingUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<OnboardingUiEffect>()
    val effects: SharedFlow<OnboardingUiEffect> = _effects.asSharedFlow()

    fun onEvent(event: OnboardingUiEvent) {
        when (event) {
            is OnboardingUiEvent.PageChanged -> {
                _uiState.update { it.copy(currentPage = event.page.coerceIn(0, it.totalPages - 1)) }
            }
            OnboardingUiEvent.NextClicked -> {
                val state = _uiState.value
                if (state.currentPage < state.totalPages - 1) {
                    _uiState.update { it.copy(currentPage = state.currentPage + 1) }
                } else {
                    finishOnboarding()
                }
            }
            OnboardingUiEvent.SkipClicked, OnboardingUiEvent.GetStartedClicked -> finishOnboarding()
        }
    }

    private fun finishOnboarding() {
        if (_uiState.value.isSubmitting) return
        _uiState.update { it.copy(isSubmitting = true) }
        viewModelScope.launch {
            when (completeOnboardingUseCase()) {
                is AppResult.Success -> _effects.emit(OnboardingUiEffect.NavigateHome)
                is AppResult.Error -> _uiState.update { it.copy(isSubmitting = false) }
            }
        }
    }
}
