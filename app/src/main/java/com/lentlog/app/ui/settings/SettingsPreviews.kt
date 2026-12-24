package com.lentlog.app.ui.settings

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.lentlog.app.data.preferences.ThemeMode
import com.lentlog.app.data.preferences.UserSettings
import com.lentlog.app.ui.theme.LentLogTheme

@Preview(name = "Settings - Light", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun SettingsLightPreview() {
    LentLogTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
        SettingsScreen(
            uiState = SettingsUiState(
                settings = UserSettings(
                    currencySymbol = "₹",
                    themeMode = ThemeMode.SYSTEM,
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

@Preview(name = "Settings - Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SettingsDarkPreview() {
    LentLogTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
        SettingsScreen(
            uiState = SettingsUiState(
                settings = UserSettings(
                    currencySymbol = "₹",
                    themeMode = ThemeMode.DARK,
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
