package com.three.tech.claimmate

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.three.tech.claimmate.core.model.ThemePreference
import com.three.tech.claimmate.domain.usecase.ObserveUserPreferencesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface MainUiState {
    data object Loading : MainUiState
    data class Ready(
        val onboardingCompleted: Boolean,
        val themePreference: ThemePreference,
        val dynamicColorEnabled: Boolean,
    ) : MainUiState
}

@HiltViewModel
class MainViewModel @Inject constructor(
    observeUserPreferencesUseCase: ObserveUserPreferencesUseCase,
) : ViewModel() {

    val uiState: StateFlow<MainUiState> = observeUserPreferencesUseCase()
        .map<_, MainUiState> { prefs ->
            MainUiState.Ready(
                onboardingCompleted = prefs.onboardingCompleted,
                themePreference = prefs.themePreference,
                dynamicColorEnabled = prefs.dynamicColorEnabled,
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MainUiState.Loading,
        )
}
