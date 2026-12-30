package com.three.tech.claimmate.feature.onboarding.presentation

import com.three.tech.claimmate.core.common.AppResult
import com.three.tech.claimmate.core.model.ThemePreference
import com.three.tech.claimmate.core.model.UserPreferences
import com.three.tech.claimmate.domain.repository.SettingsRepository
import com.three.tech.claimmate.domain.usecase.CompleteOnboardingUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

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
    fun `skip completes onboarding and emits NavigateHome effect`() = runTest {
        val repo = InMemoryOnboardingSettingsRepository()
        val viewModel = OnboardingViewModel(CompleteOnboardingUseCase(repo))
        val effects = mutableListOf<OnboardingUiEffect>()
        val job = launch { viewModel.effects.collect { effects.add(it) } }

        viewModel.onEvent(OnboardingUiEvent.SkipClicked)
        advanceUntilIdle()

        assertTrue(repo.observePreferences().first().onboardingCompleted)
        assertEquals(listOf(OnboardingUiEffect.NavigateHome), effects)
        job.cancel()
    }

    @Test
    fun `next advances page before finishing on last page`() = runTest {
        val repo = InMemoryOnboardingSettingsRepository()
        val viewModel = OnboardingViewModel(CompleteOnboardingUseCase(repo))

        viewModel.onEvent(OnboardingUiEvent.NextClicked)
        assertEquals(1, viewModel.uiState.value.currentPage)

        viewModel.onEvent(OnboardingUiEvent.NextClicked)
        assertEquals(2, viewModel.uiState.value.currentPage)
    }
}

private class InMemoryOnboardingSettingsRepository : SettingsRepository {
    private val state = MutableStateFlow(UserPreferences())
    override fun observePreferences(): Flow<UserPreferences> = state
    override suspend fun setOnboardingCompleted(completed: Boolean): AppResult<Unit> {
        state.value = state.value.copy(onboardingCompleted = completed)
        return AppResult.Success(Unit)
    }
    override suspend fun setThemePreference(themePreference: ThemePreference) = AppResult.Success(Unit)
    override suspend fun setDynamicColorEnabled(enabled: Boolean) = AppResult.Success(Unit)
    override suspend fun setDefaultCurrencyCode(currencyCode: String?) = AppResult.Success(Unit)
    override suspend fun setRemindersEnabled(enabled: Boolean) = AppResult.Success(Unit)
    override suspend fun setPreferredReminderTime(hour: Int, minute: Int) = AppResult.Success(Unit)
    override suspend fun clearAllPreferences() = AppResult.Success(Unit)
}
