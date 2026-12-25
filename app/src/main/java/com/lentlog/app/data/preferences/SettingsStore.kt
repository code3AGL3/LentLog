package com.lentlog.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.lentlog.app.domain.NumberFormatMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    AMOLED("AMOLED");

    fun isDarkTheme(systemDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemDark
        LIGHT -> false
        DARK, AMOLED -> true
    }

    companion object {
        fun fromStorage(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class AccentColor(val label: String, val swatchHex: Long) {
    BLUE("Blue", 0xFF2F5FD0L),
    EMERALD("Emerald", 0xFF1B7A52L),
    TEAL("Teal", 0xFF0E7480L),
    VIOLET("Violet", 0xFF6B4EC7L),
    AMBER("Amber", 0xFFB8760EL),
    CORAL("Coral", 0xFFC04E6BL),
    MONO("Mono", 0xFF5A6472L);

    companion object {
        fun fromStorage(raw: String?): AccentColor =
            entries.firstOrNull { it.name == raw } ?: BLUE
    }
}

data class CurrencyOption(
    val symbol: String,
    val name: String
)

data class AppLockTimeoutOption(
    val seconds: Int,
    val label: String
)

val APP_LOCK_TIMEOUT_OPTIONS = listOf(
    AppLockTimeoutOption(seconds = 0, label = "Immediately"),
    AppLockTimeoutOption(seconds = 60, label = "1 min"),
    AppLockTimeoutOption(seconds = 300, label = "5 min")
)

data class UserSettings(
    val currencySymbol: String = "₹",
    val numberFormatMode: NumberFormatMode = NumberFormatMode.AUTO,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentColor: AccentColor = AccentColor.BLUE,
    val dynamicColor: Boolean = true,
    val remindersEnabled: Boolean = false,
    val hasCompletedSetup: Boolean = false,
    val appLockEnabled: Boolean = false,
    val appLockTimeoutSeconds: Int = 0,
    val blurInRecents: Boolean = true,
    val lastSeenVersionCode: Int = 0,
    val lastSeenVersionName: String? = null,
    val lastSeenChangelogVersion: String? = null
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
        val NUMBER_FORMAT_MODE = stringPreferencesKey("number_format_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val HAS_COMPLETED_SETUP = booleanPreferencesKey("has_completed_setup")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val APP_LOCK_TIMEOUT_SECONDS = intPreferencesKey("app_lock_timeout_seconds")
        val BLUR_IN_RECENTS = booleanPreferencesKey("blur_in_recents")
        val LAST_SEEN_VERSION_CODE = intPreferencesKey("last_seen_version_code")
        val LAST_SEEN_VERSION_NAME = stringPreferencesKey("last_seen_version_name")
        val LAST_SEEN_CHANGELOG_VERSION = stringPreferencesKey("last_seen_changelog_version")
    }

    val settings: Flow<UserSettings> = context.settingsDataStore.data.map { prefs ->
        val themeMode = ThemeMode.fromStorage(prefs[Keys.THEME_MODE])
        val accentColor = AccentColor.fromStorage(prefs[Keys.ACCENT_COLOR])
        val numberFormatRaw = prefs[Keys.NUMBER_FORMAT_MODE]
        val numberFormatMode = NumberFormatMode.entries.firstOrNull { it.name == numberFormatRaw }
            ?: NumberFormatMode.AUTO
        UserSettings(
            currencySymbol = prefs[Keys.CURRENCY_SYMBOL] ?: "₹",
            numberFormatMode = numberFormatMode,
            themeMode = themeMode,
            accentColor = accentColor,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: true,
            remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: false,
            hasCompletedSetup = prefs[Keys.HAS_COMPLETED_SETUP] ?: false,
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            appLockTimeoutSeconds = prefs[Keys.APP_LOCK_TIMEOUT_SECONDS] ?: 0,
            blurInRecents = prefs[Keys.BLUR_IN_RECENTS] ?: true,
            lastSeenVersionCode = prefs[Keys.LAST_SEEN_VERSION_CODE] ?: 0,
            lastSeenVersionName = prefs[Keys.LAST_SEEN_VERSION_NAME],
            lastSeenChangelogVersion = prefs[Keys.LAST_SEEN_CHANGELOG_VERSION]
        )
    }

    suspend fun setCurrencySymbol(symbol: String) {
        context.settingsDataStore.edit { it[Keys.CURRENCY_SYMBOL] = symbol }
    }

    suspend fun setNumberFormatMode(mode: NumberFormatMode) {
        context.settingsDataStore.edit { it[Keys.NUMBER_FORMAT_MODE] = mode.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentColor(accent: AccentColor) {
        context.settingsDataStore.edit { it[Keys.ACCENT_COLOR] = accent.name }
    }

    suspend fun selectAccentColorAndDisableDynamic(accent: AccentColor) {
        context.settingsDataStore.edit {
            it[Keys.ACCENT_COLOR] = accent.name
            it[Keys.DYNAMIC_COLOR] = false
        }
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

    suspend fun completeSetupAndMarkVersionSeen(versionCode: Int, versionName: String) {
        context.settingsDataStore.edit {
            it[Keys.HAS_COMPLETED_SETUP] = true
            it[Keys.LAST_SEEN_VERSION_CODE] = versionCode
            it[Keys.LAST_SEEN_VERSION_NAME] = versionName
            it[Keys.LAST_SEEN_CHANGELOG_VERSION] = versionName
        }
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.APP_LOCK_ENABLED] = enabled }
    }

    suspend fun setAppLockTimeoutSeconds(seconds: Int) {
        context.settingsDataStore.edit { it[Keys.APP_LOCK_TIMEOUT_SECONDS] = seconds }
    }

    suspend fun setBlurInRecents(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.BLUR_IN_RECENTS] = enabled }
    }

    suspend fun markVersionSeen(versionCode: Int, versionName: String) {
        context.settingsDataStore.edit {
            it[Keys.LAST_SEEN_VERSION_CODE] = versionCode
            it[Keys.LAST_SEEN_VERSION_NAME] = versionName
            it[Keys.LAST_SEEN_CHANGELOG_VERSION] = versionName
        }
    }
}
