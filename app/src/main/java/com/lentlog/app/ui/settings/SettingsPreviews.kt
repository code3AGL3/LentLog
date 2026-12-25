package com.lentlog.app.ui.settings

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.lentlog.app.data.preferences.AccentColor
import com.lentlog.app.data.preferences.ThemeMode
import com.lentlog.app.data.preferences.UserSettings
import com.lentlog.app.ui.theme.LentLogTheme

@Preview(
    name = "Settings 360dp - Light (Blue)",
    showBackground = true,
    widthDp = 360,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun SettingsLightPreview() {
    LentLogTheme(themeMode = ThemeMode.LIGHT, accentColor = AccentColor.BLUE, dynamicColor = false) {
        SettingsScreen(
            uiState = SettingsUiState(
                settings = UserSettings(
                    currencySymbol = "₹",
                    themeMode = ThemeMode.LIGHT,
                    accentColor = AccentColor.BLUE,
                    dynamicColor = false,
                    remindersEnabled = false
                )
            ),
            onNavigateBack = {},
            onSelectCurrency = {},
            onSelectTheme = {},
            onToggleDynamicColor = {},
            onToggleReminders = {},
            onNotificationPermissionDenied = {},
            onExportBackup = { _, _ -> },
            onImportUriSelected = {},
            onConfirmImport = {},
            onDismissImport = {},
            onStatusMessageShown = {},
            onReplaySetup = {}
        )
    }
}

@Preview(
    name = "Settings 360dp - Dark (Amber, 1.3x)",
    showBackground = true,
    widthDp = 360,
    fontScale = 1.3f,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun SettingsDarkAmberLargeFontPreview() {
    LentLogTheme(themeMode = ThemeMode.DARK, accentColor = AccentColor.AMBER, dynamicColor = false) {
        SettingsScreen(
            uiState = SettingsUiState(
                settings = UserSettings(
                    currencySymbol = "₹",
                    themeMode = ThemeMode.DARK,
                    accentColor = AccentColor.AMBER,
                    dynamicColor = false,
                    remindersEnabled = true
                )
            ),
            onNavigateBack = {},
            onSelectCurrency = {},
            onSelectTheme = {},
            onToggleDynamicColor = {},
            onToggleReminders = {},
            onNotificationPermissionDenied = {},
            onExportBackup = { _, _ -> },
            onImportUriSelected = {},
            onConfirmImport = {},
            onDismissImport = {},
            onStatusMessageShown = {},
            onReplaySetup = {}
        )
    }
}

@Preview(
    name = "Settings 360dp - AMOLED (Mono)",
    showBackground = true,
    widthDp = 360,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun SettingsAmoledMonoPreview() {
    LentLogTheme(themeMode = ThemeMode.AMOLED, accentColor = AccentColor.MONO, dynamicColor = false) {
        SettingsScreen(
            uiState = SettingsUiState(
                settings = UserSettings(
                    currencySymbol = "₹",
                    themeMode = ThemeMode.AMOLED,
                    accentColor = AccentColor.MONO,
                    dynamicColor = false,
                    remindersEnabled = true
                )
            ),
            onNavigateBack = {},
            onSelectCurrency = {},
            onSelectTheme = {},
            onToggleDynamicColor = {},
            onToggleReminders = {},
            onNotificationPermissionDenied = {},
            onExportBackup = { _, _ -> },
            onImportUriSelected = {},
            onConfirmImport = {},
            onDismissImport = {},
            onStatusMessageShown = {},
            onReplaySetup = {}
        )
    }
}

@Preview(
    name = "Settings 360dp - Light (Dynamic helper)",
    showBackground = true,
    widthDp = 360,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun SettingsDynamicHelperPreview() {
    LentLogTheme(themeMode = ThemeMode.LIGHT, accentColor = AccentColor.BLUE, dynamicColor = true) {
        SettingsScreen(
            uiState = SettingsUiState(
                settings = UserSettings(
                    currencySymbol = "₹",
                    themeMode = ThemeMode.SYSTEM,
                    accentColor = AccentColor.BLUE,
                    dynamicColor = true,
                    remindersEnabled = false
                )
            ),
            onNavigateBack = {},
            onSelectCurrency = {},
            onSelectTheme = {},
            onToggleDynamicColor = {},
            onToggleReminders = {},
            onNotificationPermissionDenied = {},
            onExportBackup = { _, _ -> },
            onImportUriSelected = {},
            onConfirmImport = {},
            onDismissImport = {},
            onStatusMessageShown = {},
            onReplaySetup = {}
        )
    }
}
