package com.lentlog.app.ui.settings

import com.lentlog.app.data.backup.BackupParseResult
import com.lentlog.app.data.preferences.UserSettings

data class SettingsUiState(
    val settings: UserSettings = UserSettings(),
    val statusMessage: String? = null,
    val isError: Boolean = false,
    val pendingImport: BackupParseResult.Success? = null,
    val isBusy: Boolean = false
)
