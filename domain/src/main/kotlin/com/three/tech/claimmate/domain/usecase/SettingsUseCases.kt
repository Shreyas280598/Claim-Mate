package com.three.tech.claimmate.domain.usecase

import com.three.tech.claimmate.core.common.AppResult
import com.three.tech.claimmate.core.model.ThemePreference
import com.three.tech.claimmate.core.model.UserPreferences
import com.three.tech.claimmate.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveUserPreferencesUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository,
) {
    operator fun invoke(): Flow<UserPreferences> = settingsRepository.observePreferences()
}

class CompleteOnboardingUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository,
) {
    suspend operator fun invoke(): AppResult<Unit> =
        settingsRepository.setOnboardingCompleted(completed = true)
}

class UpdateThemePreferenceUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository,
) {
    suspend operator fun invoke(themePreference: ThemePreference): AppResult<Unit> =
        settingsRepository.setThemePreference(themePreference)
}

class UpdateDynamicColorUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository,
) {
    suspend operator fun invoke(enabled: Boolean): AppResult<Unit> =
        settingsRepository.setDynamicColorEnabled(enabled)
}
