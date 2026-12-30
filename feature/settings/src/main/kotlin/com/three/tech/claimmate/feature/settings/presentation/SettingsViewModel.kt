package com.three.tech.claimmate.feature.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.three.tech.claimmate.core.model.ThemePreference
import com.three.tech.claimmate.core.model.UserPreferences
import com.three.tech.claimmate.domain.usecase.ObserveUserPreferencesUseCase
import com.three.tech.claimmate.domain.usecase.UpdateDynamicColorUseCase
import com.three.tech.claimmate.domain.usecase.UpdateThemePreferenceUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
)

sealed interface SettingsUiEvent {
    data class ThemeSelected(val themePreference: ThemePreference) : SettingsUiEvent
    data class DynamicColorToggled(val enabled: Boolean) : SettingsUiEvent
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    observeUserPreferencesUseCase: ObserveUserPreferencesUseCase,
    private val updateThemePreferenceUseCase: UpdateThemePreferenceUseCase,
    private val updateDynamicColorUseCase: UpdateDynamicColorUseCase,
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = observeUserPreferencesUseCase()
        .map { SettingsUiState(preferences = it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SettingsUiState(),
        )

    fun onEvent(event: SettingsUiEvent) {
        when (event) {
            is SettingsUiEvent.ThemeSelected -> {
                viewModelScope.launch {
                    updateThemePreferenceUseCase(event.themePreference)
                }
            }
            is SettingsUiEvent.DynamicColorToggled -> {
                viewModelScope.launch {
                    updateDynamicColorUseCase(event.enabled)
                }
            }
        }
    }
}
