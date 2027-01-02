package com.three.tech.claimmate.feature.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.three.tech.claimmate.core.common.AppResult
import com.three.tech.claimmate.core.model.ThemePreference
import com.three.tech.claimmate.core.model.UserPreferences
import com.three.tech.claimmate.domain.repository.DataMaintenanceRepository
import com.three.tech.claimmate.domain.repository.ReminderRepository
import com.three.tech.claimmate.domain.repository.SettingsRepository
import com.three.tech.claimmate.domain.service.ExportService
import com.three.tech.claimmate.domain.service.ReminderScheduler
import com.three.tech.claimmate.domain.usecase.ObserveUserPreferencesUseCase
import com.three.tech.claimmate.domain.usecase.UpdateDynamicColorUseCase
import com.three.tech.claimmate.domain.usecase.UpdateThemePreferenceUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val hasNotificationPermission: Boolean = true,
    val isBusy: Boolean = false,
)

sealed interface SettingsUiEvent {
    data class ThemeSelected(val themePreference: ThemePreference) : SettingsUiEvent
    data class DynamicColorToggled(val enabled: Boolean) : SettingsUiEvent
    data class DefaultCurrencySelected(val currencyCode: String) : SettingsUiEvent
    data class RemindersEnabledToggled(val enabled: Boolean) : SettingsUiEvent
    data class ReminderTimeChanged(val hour: Int, val minute: Int) : SettingsUiEvent
    data class ExportToUri(val targetUri: String) : SettingsUiEvent
    data object DeleteAllDataConfirmed : SettingsUiEvent
    data object RefreshPermissionStatus : SettingsUiEvent
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    observeUserPreferencesUseCase: ObserveUserPreferencesUseCase,
    private val updateThemePreferenceUseCase: UpdateThemePreferenceUseCase,
    private val updateDynamicColorUseCase: UpdateDynamicColorUseCase,
    private val settingsRepository: SettingsRepository,
    private val reminderRepository: ReminderRepository,
    private val reminderScheduler: ReminderScheduler,
    private val exportService: ExportService,
    private val dataMaintenanceRepository: DataMaintenanceRepository,
) : ViewModel() {

    private val permissionGranted = MutableStateFlow(reminderScheduler.hasNotificationPermission())
    private val isBusy = MutableStateFlow(false)

    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        observeUserPreferencesUseCase(),
        permissionGranted,
        isBusy,
    ) { prefs, hasPerm, busy ->
        SettingsUiState(
            preferences = prefs,
            hasNotificationPermission = hasPerm,
            isBusy = busy,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(hasNotificationPermission = permissionGranted.value),
    )

    fun onEvent(event: SettingsUiEvent) {
        when (event) {
            is SettingsUiEvent.ThemeSelected -> viewModelScope.launch {
                updateThemePreferenceUseCase(event.themePreference)
            }
            is SettingsUiEvent.DynamicColorToggled -> viewModelScope.launch {
                updateDynamicColorUseCase(event.enabled)
            }
            is SettingsUiEvent.DefaultCurrencySelected -> viewModelScope.launch {
                settingsRepository.setDefaultCurrencyCode(event.currencyCode)
                _messages.emit("Default currency set to ${event.currencyCode}")
            }
            is SettingsUiEvent.RemindersEnabledToggled -> viewModelScope.launch {
                settingsRepository.setRemindersEnabled(event.enabled)
                if (!event.enabled) {
                    reminderScheduler.cancelAll()
                } else {
                    val rules = reminderRepository.observeAllRules().first()
                    reminderScheduler.reconcile(rules)
                }
            }
            is SettingsUiEvent.ReminderTimeChanged -> viewModelScope.launch {
                settingsRepository.setPreferredReminderTime(event.hour, event.minute)
                val updatedRules = reminderRepository.observeAllRules().first()
                    .map { it.copy(preferredHour = event.hour, preferredMinute = event.minute) }
                reminderRepository.upsertRules(updatedRules)
                if (uiState.value.preferences.remindersEnabled) {
                    reminderScheduler.reconcile(updatedRules)
                }
                _messages.emit("Reminder time updated")
            }
            is SettingsUiEvent.ExportToUri -> viewModelScope.launch {
                isBusy.value = true
                when (val result = exportService.exportAllData(event.targetUri)) {
                    is AppResult.Success -> _messages.emit("Exported ${result.value} items to ZIP")
                    is AppResult.Error -> _messages.emit("Export failed. Check available storage and try again.")
                }
                isBusy.value = false
            }
            SettingsUiEvent.DeleteAllDataConfirmed -> viewModelScope.launch {
                isBusy.value = true
                when (dataMaintenanceRepository.deleteAllData()) {
                    is AppResult.Success -> _messages.emit("All local data and reminders deleted")
                    is AppResult.Error -> _messages.emit("Could not clear all data. Please try again.")
                }
                isBusy.value = false
            }
            SettingsUiEvent.RefreshPermissionStatus -> {
                permissionGranted.value = reminderScheduler.hasNotificationPermission()
            }
        }
    }
}
