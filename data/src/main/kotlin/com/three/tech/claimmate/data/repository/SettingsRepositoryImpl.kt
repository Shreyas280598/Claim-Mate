package com.three.tech.claimmate.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.three.tech.claimmate.core.common.AppResult
import com.three.tech.claimmate.core.common.DomainError
import com.three.tech.claimmate.core.common.StorageReason
import com.three.tech.claimmate.core.common.runCatchingDomain
import com.three.tech.claimmate.core.model.ThemePreference
import com.three.tech.claimmate.core.model.UserPreferences
import com.three.tech.claimmate.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "claimmate_settings",
)

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : SettingsRepository {

    override fun observePreferences(): Flow<UserPreferences> =
        context.settingsDataStore.data
            .catch { exception ->
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }
            .map { prefs ->
                val theme = prefs[KEY_THEME]
                    ?.let { raw -> ThemePreference.entries.firstOrNull { it.name == raw } }
                    ?: ThemePreference.SYSTEM

                UserPreferences(
                    onboardingCompleted = prefs[KEY_ONBOARDING_COMPLETED] ?: false,
                    themePreference = theme,
                    dynamicColorEnabled = prefs[KEY_DYNAMIC_COLOR] ?: true,
                    defaultCurrencyCode = prefs[KEY_DEFAULT_CURRENCY],
                    remindersEnabled = prefs[KEY_REMINDERS_ENABLED] ?: true,
                    preferredReminderHour = prefs[KEY_REMINDER_HOUR] ?: 9,
                    preferredReminderMinute = prefs[KEY_REMINDER_MINUTE] ?: 0,
                )
            }

    override suspend fun setOnboardingCompleted(completed: Boolean): AppResult<Unit> =
        runCatchingDomain(mapError = { DomainError.Storage(StorageReason.IO_FAILURE) }) {
            context.settingsDataStore.edit { prefs ->
                prefs[KEY_ONBOARDING_COMPLETED] = completed
            }
        }

    override suspend fun setThemePreference(themePreference: ThemePreference): AppResult<Unit> =
        runCatchingDomain(mapError = { DomainError.Storage(StorageReason.IO_FAILURE) }) {
            context.settingsDataStore.edit { prefs ->
                prefs[KEY_THEME] = themePreference.name
            }
        }

    override suspend fun setDynamicColorEnabled(enabled: Boolean): AppResult<Unit> =
        runCatchingDomain(mapError = { DomainError.Storage(StorageReason.IO_FAILURE) }) {
            context.settingsDataStore.edit { prefs ->
                prefs[KEY_DYNAMIC_COLOR] = enabled
            }
        }

    override suspend fun setDefaultCurrencyCode(currencyCode: String?): AppResult<Unit> =
        runCatchingDomain(mapError = { DomainError.Storage(StorageReason.IO_FAILURE) }) {
            context.settingsDataStore.edit { prefs ->
                if (currencyCode == null) {
                    prefs.remove(KEY_DEFAULT_CURRENCY)
                } else {
                    prefs[KEY_DEFAULT_CURRENCY] = currencyCode
                }
            }
        }

    override suspend fun setRemindersEnabled(enabled: Boolean): AppResult<Unit> =
        runCatchingDomain(mapError = { DomainError.Storage(StorageReason.IO_FAILURE) }) {
            context.settingsDataStore.edit { prefs ->
                prefs[KEY_REMINDERS_ENABLED] = enabled
            }
        }

    override suspend fun setPreferredReminderTime(hour: Int, minute: Int): AppResult<Unit> =
        runCatchingDomain(mapError = { DomainError.Storage(StorageReason.IO_FAILURE) }) {
            context.settingsDataStore.edit { prefs ->
                prefs[KEY_REMINDER_HOUR] = hour.coerceIn(0, 23)
                prefs[KEY_REMINDER_MINUTE] = minute.coerceIn(0, 59)
            }
        }

    override suspend fun clearAllPreferences(): AppResult<Unit> =
        runCatchingDomain(mapError = { DomainError.Storage(StorageReason.IO_FAILURE) }) {
            context.settingsDataStore.edit { prefs ->
                prefs.clear()
            }
        }

    private companion object {
        val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val KEY_THEME = stringPreferencesKey("theme_preference")
        val KEY_DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color_enabled")
        val KEY_DEFAULT_CURRENCY = stringPreferencesKey("default_currency_code")
        val KEY_REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val KEY_REMINDER_HOUR = intPreferencesKey("preferred_reminder_hour")
        val KEY_REMINDER_MINUTE = intPreferencesKey("preferred_reminder_minute")
    }
}
