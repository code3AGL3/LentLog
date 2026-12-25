package com.lentlog.app.ui.settings

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lentlog.app.data.backup.BackupParseResult
import com.lentlog.app.data.backup.BackupSerializer
import com.lentlog.app.data.preferences.AccentColor
import com.lentlog.app.data.preferences.SettingsStore
import com.lentlog.app.data.preferences.ThemeMode
import com.lentlog.app.data.repository.LoanRepository
import com.lentlog.app.domain.NumberFormatMode
import com.lentlog.app.worker.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ExportFormat {
    JSON,
    CSV
}

class SettingsViewModel(
    private val settingsStore: SettingsStore,
    private val repository: LoanRepository,
    private val reminderScheduler: ReminderScheduler,
    private val onLogError: (source: String, throwable: Throwable) -> Unit = { _, _ -> }
) : ViewModel() {

    private val statusMessage = MutableStateFlow<String?>(null)
    private val isError = MutableStateFlow(false)
    private val pendingImport = MutableStateFlow<BackupParseResult.Success?>(null)
    private val isBusy = MutableStateFlow(false)

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsStore.settings,
        statusMessage,
        isError,
        pendingImport,
        isBusy
    ) { settings, message, error, pending, busy ->
        SettingsUiState(
            settings = settings,
            statusMessage = message,
            isError = error,
            pendingImport = pending,
            isBusy = busy
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun setCurrencySymbol(symbol: String) {
        viewModelScope.launch {
            settingsStore.setCurrencySymbol(symbol)
        }
    }

    fun setNumberFormatMode(mode: NumberFormatMode) {
        viewModelScope.launch {
            settingsStore.setNumberFormatMode(mode)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsStore.setThemeMode(mode)
        }
    }

    fun setAccentColor(accent: AccentColor) {
        viewModelScope.launch {
            settingsStore.setAccentColor(accent)
        }
    }

    fun selectAccentColorAndDisableDynamic(accent: AccentColor) {
        viewModelScope.launch {
            settingsStore.selectAccentColorAndDisableDynamic(accent)
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.setDynamicColor(enabled)
        }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.setAppLockEnabled(enabled)
            showStatus(
                if (enabled) "App lock enabled." else "App lock turned off.",
                error = false
            )
        }
    }

    fun setAppLockTimeoutSeconds(seconds: Int) {
        viewModelScope.launch {
            settingsStore.setAppLockTimeoutSeconds(seconds)
        }
    }

    fun setBlurInRecents(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.setBlurInRecents(enabled)
        }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.setRemindersEnabled(enabled)
            try {
                if (enabled) {
                    reminderScheduler.scheduleDailyReminder()
                    showStatus("Daily due-date reminders enabled (9:00 AM).", error = false)
                } else {
                    reminderScheduler.cancelDailyReminder()
                    showStatus("Due-date reminders turned off.", error = false)
                }
            } catch (e: Exception) {
                onLogError("Reminder schedule", e)
                showStatus("Could not update reminders: ${e.message ?: "unknown error"}", error = true)
            }
        }
    }

    fun notifyPermissionDenied() {
        viewModelScope.launch {
            settingsStore.setRemindersEnabled(false)
            runCatching { reminderScheduler.cancelDailyReminder() }
            showStatus("Notification permission is required for reminders.", error = true)
        }
    }

    fun exportBackup(contentResolver: ContentResolver, uri: Uri, format: ExportFormat) {
        viewModelScope.launch {
            isBusy.value = true
            try {
                val items = repository.getAllLoansWithRepayments()
                val content = withContext(Dispatchers.Default) {
                    when (format) {
                        ExportFormat.JSON -> BackupSerializer.exportToJson(items)
                        ExportFormat.CSV -> BackupSerializer.exportToCsv(items)
                    }
                }
                withContext(Dispatchers.IO) {
                    contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(content.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    } ?: error("Unable to open destination file.")
                }
                val label = if (format == ExportFormat.JSON) "JSON" else "CSV"
                showStatus("Exported ${items.size} loan(s) as $label.", error = false)
            } catch (e: Exception) {
                onLogError("Backup export", e)
                showStatus("Export failed: ${e.message ?: "unknown error"}", error = true)
            } finally {
                isBusy.value = false
            }
        }
    }

    fun readBackupForConfirmation(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            isBusy.value = true
            try {
                val raw = withContext(Dispatchers.IO) {
                    contentResolver.openInputStream(uri)?.use { stream ->
                        stream.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("Unable to read selected file.")
                }
                when (val result = withContext(Dispatchers.Default) { BackupSerializer.parseBackup(raw) }) {
                    is BackupParseResult.Success -> pendingImport.value = result
                    is BackupParseResult.Error -> showStatus(result.message, error = true)
                }
            } catch (e: Exception) {
                onLogError("Backup import", e)
                showStatus("Import failed: ${e.message ?: "unknown error"}", error = true)
            } finally {
                isBusy.value = false
            }
        }
    }

    fun confirmImport(replaceExisting: Boolean) {
        val pending = pendingImport.value ?: return
        pendingImport.value = null
        viewModelScope.launch {
            isBusy.value = true
            try {
                repository.importBackup(pending.payload, replaceExisting = replaceExisting)
                val action = if (replaceExisting) "Restored" else "Merged"
                showStatus(
                    "$action ${pending.lentCount} lent, ${pending.borrowedCount} borrowed, and ${pending.repaymentCount} repayment(s).",
                    error = false
                )
            } catch (e: Exception) {
                onLogError("Backup restore", e)
                showStatus("Restore failed: ${e.message ?: "unknown error"}", error = true)
            } finally {
                isBusy.value = false
            }
        }
    }

    fun dismissPendingImport() {
        pendingImport.value = null
    }

    fun clearStatusMessage() {
        statusMessage.value = null
        isError.value = false
    }

    private fun showStatus(message: String, error: Boolean) {
        isError.value = error
        statusMessage.value = message
    }

    class Factory(
        private val settingsStore: SettingsStore,
        private val repository: LoanRepository,
        private val reminderScheduler: ReminderScheduler,
        private val onLogError: (source: String, throwable: Throwable) -> Unit = { _, _ -> }
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(settingsStore, repository, reminderScheduler, onLogError) as T
        }
    }
}
