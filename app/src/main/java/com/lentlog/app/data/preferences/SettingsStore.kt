package com.lentlog.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

data class CurrencyOption(
    val symbol: String,
    val name: String
)

data class UserSettings(
    val currencySymbol: String = "₹",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val remindersEnabled: Boolean = false,
    val hasCompletedSetup: Boolean = false
)

val SUPPORTED_CURRENCY_OPTIONS = listOf(
    CurrencyOption(symbol = "₹", name = "Indian Rupee"),
    CurrencyOption(symbol = "$", name = "US Dollar"),
    CurrencyOption(symbol = "€", name = "Euro"),
    CurrencyOption(symbol = "£", name = "British Pound"),
    CurrencyOption(symbol = "¥", name = "Japanese Yen"),
    CurrencyOption(symbol = "A$", name = "Australian Dollar"),
    CurrencyOption(symbol = "C$", name = "Canadian Dollar")
)

val SUPPORTED_CURRENCIES = SUPPORTED_CURRENCY_OPTIONS.map { it.symbol }

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "lentlog_settings")

class SettingsStore(private val context: Context) {

    private object Keys {
        val CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val HAS_COMPLETED_SETUP = booleanPreferencesKey("has_completed_setup")
    }

    val settings: Flow<UserSettings> = context.settingsDataStore.data.map { prefs ->
        val themeModeRaw = prefs[Keys.THEME_MODE]
        val themeMode = ThemeMode.entries.firstOrNull { it.name == themeModeRaw } ?: ThemeMode.SYSTEM
        UserSettings(
            currencySymbol = prefs[Keys.CURRENCY_SYMBOL] ?: "₹",
            themeMode = themeMode,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: true,
            remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: false,
            hasCompletedSetup = prefs[Keys.HAS_COMPLETED_SETUP] ?: false
        )
    }

    suspend fun setCurrencySymbol(symbol: String) {
        context.settingsDataStore.edit { it[Keys.CURRENCY_SYMBOL] = symbol }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setRemindersEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.REMINDERS_ENABLED] = enabled }
    }

    suspend fun setHasCompletedSetup(completed: Boolean) {
        context.settingsDataStore.edit { it[Keys.HAS_COMPLETED_SETUP] = completed }
    }
}
