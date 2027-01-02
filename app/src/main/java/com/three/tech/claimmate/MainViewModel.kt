package com.three.tech.claimmate

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.three.tech.claimmate.core.model.ThemePreference
import com.three.tech.claimmate.domain.repository.ReminderRepository
import com.three.tech.claimmate.domain.service.ReminderScheduler
import com.three.tech.claimmate.domain.usecase.ObserveUserPreferencesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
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
    private val observeUserPreferencesUseCase: ObserveUserPreferencesUseCase,
    private val reminderRepository: ReminderRepository,
    private val reminderScheduler: ReminderScheduler,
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

    fun reconcileReminders() {
        viewModelScope.launch {
            val prefs = observeUserPreferencesUseCase().first()
            if (prefs.remindersEnabled && reminderScheduler.hasNotificationPermission()) {
                val rules = reminderRepository.observeAllRules().first()
                if (rules.isNotEmpty()) {
                    reminderScheduler.reconcile(rules)
                }
            }
        }
    }
}
