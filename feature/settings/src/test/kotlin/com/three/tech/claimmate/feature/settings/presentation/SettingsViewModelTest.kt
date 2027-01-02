package com.three.tech.claimmate.feature.settings.presentation

import com.three.tech.claimmate.core.common.AppResult
import com.three.tech.claimmate.core.model.ReminderOwnerType
import com.three.tech.claimmate.core.model.ReminderRule
import com.three.tech.claimmate.core.model.ReminderScheduleState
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
import org.junit.Assert.assertTrue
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
    fun `selecting theme, toggling dynamic color and deleting all data work`() = runTest {
        val repo = InMemorySettingsRepo()
        val maintenance = FakeDataMaintenanceRepo()
        val scheduler = FakeReminderScheduler()
        val viewModel = SettingsViewModel(
            observeUserPreferencesUseCase = ObserveUserPreferencesUseCase(repo),
            updateThemePreferenceUseCase = UpdateThemePreferenceUseCase(repo),
            updateDynamicColorUseCase = UpdateDynamicColorUseCase(repo),
            settingsRepository = repo,
            reminderRepository = FakeReminderRepo(),
            reminderScheduler = scheduler,
            exportService = FakeExportService(),
            dataMaintenanceRepository = maintenance,
        )
        val collectJob = launch { viewModel.uiState.collect() }

        viewModel.onEvent(SettingsUiEvent.ThemeSelected(ThemePreference.DARK))
        viewModel.onEvent(SettingsUiEvent.DynamicColorToggled(false))
        advanceUntilIdle()

        assertEquals(ThemePreference.DARK, viewModel.uiState.value.preferences.themePreference)
        assertFalse(viewModel.uiState.value.preferences.dynamicColorEnabled)

        viewModel.onEvent(SettingsUiEvent.DeleteAllDataConfirmed)
        advanceUntilIdle()
        assertTrue(maintenance.deleted)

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
    override suspend fun setDefaultCurrencyCode(currencyCode: String?): AppResult<Unit> {
        state.value = state.value.copy(defaultCurrencyCode = currencyCode)
        return AppResult.Success(Unit)
    }
    override suspend fun setRemindersEnabled(enabled: Boolean): AppResult<Unit> {
        state.value = state.value.copy(remindersEnabled = enabled)
        return AppResult.Success(Unit)
    }
    override suspend fun setPreferredReminderTime(hour: Int, minute: Int) = AppResult.Success(Unit)
    override suspend fun clearAllPreferences() = AppResult.Success(Unit)
}

private class FakeReminderRepo : ReminderRepository {
    override fun observeAllRules(): Flow<List<ReminderRule>> = MutableStateFlow(emptyList())
    override fun observeRulesForOwner(ownerType: ReminderOwnerType, ownerId: String): Flow<List<ReminderRule>> = MutableStateFlow(emptyList())
    override suspend fun upsertRules(rules: List<ReminderRule>) = AppResult.Success(Unit)
    override suspend fun updateScheduleState(id: String, state: ReminderScheduleState) = AppResult.Success(Unit)
    override suspend fun disableRulesForOwner(ownerType: ReminderOwnerType, ownerId: String) = AppResult.Success(Unit)
    override suspend fun replaceRulesForOwner(ownerType: ReminderOwnerType, ownerId: String, rules: List<ReminderRule>) = AppResult.Success(Unit)
    override suspend fun deleteRulesForOwner(ownerType: ReminderOwnerType, ownerId: String) = AppResult.Success(Unit)
}

private class FakeReminderScheduler : ReminderScheduler {
    override fun hasNotificationPermission(): Boolean = true
    override suspend fun reconcile(rules: List<ReminderRule>) = AppResult.Success(Unit)
    override suspend fun cancelForOwner(ownerId: String) = AppResult.Success(Unit)
    override suspend fun cancelAll() = AppResult.Success(Unit)
}

private class FakeExportService : ExportService {
    override suspend fun exportAllData(targetUri: String) = AppResult.Success(0)
}

private class FakeDataMaintenanceRepo : DataMaintenanceRepository {
    var deleted = false
    override suspend fun deleteAllData(): AppResult<Unit> {
        deleted = true
        return AppResult.Success(Unit)
    }
}
