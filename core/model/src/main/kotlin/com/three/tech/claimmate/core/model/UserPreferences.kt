package com.three.tech.claimmate.core.model

enum class ThemePreference {
    SYSTEM,
    LIGHT,
    DARK,
}

data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val dynamicColorEnabled: Boolean = true,
    val defaultCurrencyCode: String? = null,
    val remindersEnabled: Boolean = true,
    val preferredReminderHour: Int = 9,
    val preferredReminderMinute: Int = 0,
)
