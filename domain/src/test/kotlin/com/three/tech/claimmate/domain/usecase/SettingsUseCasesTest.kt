package com.three.tech.claimmate.domain.usecase

import com.three.tech.claimmate.core.common.AppResult
import com.three.tech.claimmate.core.model.ThemePreference
import com.three.tech.claimmate.core.model.UserPreferences
import com.three.tech.claimmate.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsUseCasesTest {

    @Test
    fun `completeOnboarding and updateThemePreference update observed preferences`() = runTest {
        val fakeRepo = FakeSettingsRepository()
        val observe = ObserveUserPreferencesUseCase(fakeRepo)
        val completeOnboarding = CompleteOnboardingUseCase(fakeRepo)
        val updateTheme = UpdateThemePreferenceUseCase(fakeRepo)

        assertEquals(UserPreferences(), observe().first())

        assertTrue(completeOnboarding() is AppResult.Success)
        assertTrue(updateTheme(ThemePreference.DARK) is AppResult.Success)

        val updated = observe().first()
        assertTrue(updated.onboardingCompleted)
        assertEquals(ThemePreference.DARK, updated.themePreference)
    }
}

private class FakeSettingsRepository : SettingsRepository {
    private val state = MutableStateFlow(UserPreferences())

    override fun observePreferences(): Flow<UserPreferences> = state

    override suspend fun setOnboardingCompleted(completed: Boolean): AppResult<Unit> {
        state.value = state.value.copy(onboardingCompleted = completed)
        return AppResult.Success(Unit)
    }

    override suspend fun setThemePreference(themePreference: ThemePreference): AppResult<Unit> {
        state.value = state.value.copy(themePreference = themePreference)
        return AppResult.Success(Unit)
    }

    override suspend fun setDynamicColorEnabled(enabled: Boolean): AppResult<Unit> {
        state.value = state.value.copy(dynamicColorEnabled = enabled)
        return AppResult.Success(Unit)
    }

    override suspend fun setDefaultCurrencyCode(currencyCode: String?): AppResult<Unit> {
        state.value = state.value.copy(defaultCurrencyCode = currencyCode)
        return AppResult.Success(Unit)
    }

    override suspend fun setRemindersEnabled(enabled: Boolean): AppResult<Unit> {
        state.value = state.value.copy(remindersEnabled = enabled)
        return AppResult.Success(Unit)
    }

    override suspend fun setPreferredReminderTime(hour: Int, minute: Int): AppResult<Unit> {
        state.value = state.value.copy(preferredReminderHour = hour, preferredReminderMinute = minute)
        return AppResult.Success(Unit)
    }

    override suspend fun clearAllPreferences(): AppResult<Unit> {
        state.value = UserPreferences()
        return AppResult.Success(Unit)
    }
}
