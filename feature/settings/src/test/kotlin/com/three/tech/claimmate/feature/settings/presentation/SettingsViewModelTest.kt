package com.three.tech.claimmate.feature.settings.presentation

import com.three.tech.claimmate.core.common.AppResult
import com.three.tech.claimmate.core.model.ThemePreference
import com.three.tech.claimmate.core.model.UserPreferences
import com.three.tech.claimmate.domain.repository.SettingsRepository
import com.three.tech.claimmate.domain.usecase.ObserveUserPreferencesUseCase
import com.three.tech.claimmate.domain.usecase.UpdateDynamicColorUseCase
import com.three.tech.claimmate.domain.usecase.UpdateThemePreferenceUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `selecting theme and toggling dynamic color updates state from repository`() = runTest {
        val repo = InMemorySettingsRepo()
        val viewModel = SettingsViewModel(
            observeUserPreferencesUseCase = ObserveUserPreferencesUseCase(repo),
            updateThemePreferenceUseCase = UpdateThemePreferenceUseCase(repo),
            updateDynamicColorUseCase = UpdateDynamicColorUseCase(repo),
        )
        val collectJob = launch { viewModel.uiState.collect() }

        viewModel.onEvent(SettingsUiEvent.ThemeSelected(ThemePreference.DARK))
        viewModel.onEvent(SettingsUiEvent.DynamicColorToggled(false))
        advanceUntilIdle()

        assertEquals(ThemePreference.DARK, viewModel.uiState.value.preferences.themePreference)
        assertFalse(viewModel.uiState.value.preferences.dynamicColorEnabled)
        collectJob.cancel()
    }
}

private class InMemorySettingsRepo : SettingsRepository {
    private val state = MutableStateFlow(UserPreferences())
    override fun observePreferences(): Flow<UserPreferences> = state
    override suspend fun setOnboardingCompleted(completed: Boolean) = AppResult.Success(Unit)
    override suspend fun setThemePreference(themePreference: ThemePreference): AppResult<Unit> {
        state.value = state.value.copy(themePreference = themePreference)
        return AppResult.Success(Unit)
    }
    override suspend fun setDynamicColorEnabled(enabled: Boolean): AppResult<Unit> {
        state.value = state.value.copy(dynamicColorEnabled = enabled)
        return AppResult.Success(Unit)
    }
    override suspend fun setDefaultCurrencyCode(currencyCode: String?) = AppResult.Success(Unit)
    override suspend fun setRemindersEnabled(enabled: Boolean) = AppResult.Success(Unit)
    override suspend fun setPreferredReminderTime(hour: Int, minute: Int) = AppResult.Success(Unit)
    override suspend fun clearAllPreferences() = AppResult.Success(Unit)
}
