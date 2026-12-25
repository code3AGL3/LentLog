package com.lentlog.app.ui.settings

import android.Manifest
import android.content.pm.ApplicationInfo
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.lentlog.app.data.logs.ErrorLogManager
import com.lentlog.app.data.preferences.APP_LOCK_TIMEOUT_OPTIONS
import com.lentlog.app.data.preferences.AccentColor
import com.lentlog.app.data.preferences.SUPPORTED_CURRENCIES
import com.lentlog.app.data.preferences.ThemeMode
import com.lentlog.app.domain.MoneyUtils
import com.lentlog.app.domain.NumberFormatMode
import com.lentlog.app.ui.components.LentLogLogo
import com.lentlog.app.ui.lock.AppLockManager
import com.lentlog.app.ui.lock.AuthAvailability
import com.lentlog.app.ui.theme.LentLogColors
import com.lentlog.app.worker.NotificationHelper
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onNavigateBack: () -> Unit,
    onSelectCurrency: (String) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectAccentColor: (AccentColor) -> Unit = {},
    onSelectAccentColorDisablingDynamic: (AccentColor) -> Unit = {},
    onToggleReminders: (Boolean) -> Unit,
    onNotificationPermissionDenied: () -> Unit,
    onExportBackup: (ExportFormat, android.net.Uri) -> Unit,
    onImportUriSelected: (android.net.Uri) -> Unit,
    onConfirmImport: (replaceExisting: Boolean) -> Unit,
    onDismissImport: () -> Unit,
    onStatusMessageShown: () -> Unit,
    onSelectNumberFormat: (NumberFormatMode) -> Unit = {},
    onToggleAppLock: (Boolean) -> Unit = {},
    onSelectAppLockTimeout: (Int) -> Unit = {},
    onToggleBlurInRecents: (Boolean) -> Unit = {},
    onOpenChangelog: () -> Unit = {},
    onOpenErrorLogs: () -> Unit = {},
    errorLogCount: Int = 0,
    onReplaySetup: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val versionName = remember(context) {
        runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().takeUnless { it.isNullOrBlank() } ?: "1.0.0"
    }
    val isDebuggable = remember(context) {
        (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onToggleReminders(true)
        } else {
            onNotificationPermissionDenied()
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportBackup(ExportFormat.JSON, uri)
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            onExportBackup(ExportFormat.CSV, uri)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportUriSelected(uri)
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            onStatusMessageShown()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 36.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "currency") {
                SettingsSectionCard(title = "Currency") {
                    Text(
                        text = "Default symbol used across your dashboard and loan records.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    val currencyScrollState = rememberScrollState()
                    val cardFadeColor = MaterialTheme.colorScheme.surfaceContainerLow

                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(currencyScrollState),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SUPPORTED_CURRENCIES.forEach { symbol ->
                                val selected = uiState.settings.currencySymbol == symbol
                                Surface(
                                    onClick = { onSelectCurrency(symbol) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    contentColor = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    border = if (selected) {
                                        null
                                    } else {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    },
                                    modifier = Modifier
                                        .widthIn(min = 36.dp)
                                        .heightIn(min = 40.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = symbol,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        if (currencyScrollState.canScrollForward) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .width(28.dp)
                                    .height(40.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(Color.Transparent, cardFadeColor)
                                        )
                                    )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Number format",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val previewText = MoneyUtils.formatCurrency(
                        amountMinor = 125_000_00L,
                        currencySymbol = uiState.settings.currencySymbol,
                        formatMode = uiState.settings.numberFormatMode
                    )
                    Text(
                        text = "Preview: $previewText",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        NumberFormatMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = uiState.settings.numberFormatMode == mode,
                                onClick = { onSelectNumberFormat(mode) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = NumberFormatMode.entries.size
                                ),
                                label = {
                                    Text(
                                        text = mode.label,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            )
                        }
                    }
                }
            }

            item(key = "appearance") {
                val usingDynamicColor = uiState.settings.dynamicColor && supportsDynamicColor
                SettingsSectionCard(title = "Appearance") {
                    ThemeModeSelector(
                        selectedMode = uiState.settings.themeMode,
                        onSelectMode = onSelectTheme
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Dynamic color",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = if (supportsDynamicColor) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Text(
                                text = if (supportsDynamicColor) {
                                    "Match wallpaper tones (Material You)"
                                } else {
                                    "Available on Android 12 and newer"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = usingDynamicColor,
                            onCheckedChange = onToggleDynamicColor,
                            enabled = supportsDynamicColor
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Accent color",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!usingDynamicColor) {
                            Text(
                                text = uiState.settings.accentColor.label,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = if (usingDynamicColor) {
                            "Using wallpaper colors — tap a swatch to switch"
                        } else {
                            "Shared across Light, Dark, and AMOLED"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    AccentColorSwatchRow(
                        selectedAccent = uiState.settings.accentColor,
                        dynamicColorActive = usingDynamicColor,
                        onSelectAccent = { accent ->
                            if (usingDynamicColor) {
                                onSelectAccentColorDisablingDynamic(accent)
                            } else {
                                onSelectAccentColor(accent)
                            }
                        }
                    )
                }
            }

            item(key = "security") {
                SettingsSectionCard(title = "Security") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "App lock",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Require fingerprint, face, or device PIN",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = uiState.settings.appLockEnabled,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    when (AppLockManager.checkAuthAvailability(context)) {
                                        AuthAvailability.READY -> onToggleAppLock(true)
                                        AuthAvailability.NONE_ENROLLED -> {
                                            coroutineScope.launch {
                                                val result = snackbarHostState.showSnackbar(
                                                    message = "Set up a screen lock or biometric first.",
                                                    actionLabel = "Settings",
                                                    duration = SnackbarDuration.Long
                                                )
                                                if (result == SnackbarResult.ActionPerformed) {
                                                    AppLockManager.openSecuritySettings(context)
                                                }
                                            }
                                        }
                                        AuthAvailability.UNAVAILABLE -> {
                                            coroutineScope.launch {
                                                snackbarHostState.showSnackbar(
                                                    "Biometric or device lock is unavailable on this device."
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    val activity = context as? FragmentActivity
                                    if (activity == null) {
                                        onToggleAppLock(false)
                                    } else {
                                        AppLockManager.authenticate(
                                            activity = activity,
                                            title = "Turn off app lock",
                                            subtitle = "Verify your identity to disable app lock",
                                            onSuccess = { onToggleAppLock(false) },
                                            onErrorOrCancel = { err ->
                                                if (!err.isNullOrBlank()) {
                                                    coroutineScope.launch {
                                                        snackbarHostState.showSnackbar(err)
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        )
                    }

                    if (uiState.settings.appLockEnabled) {
                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Auto-lock",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            APP_LOCK_TIMEOUT_OPTIONS.forEachIndexed { index, option ->
                                SegmentedButton(
                                    selected = uiState.settings.appLockTimeoutSeconds == option.seconds,
                                    onClick = { onSelectAppLockTimeout(option.seconds) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = APP_LOCK_TIMEOUT_OPTIONS.size
                                    ),
                                    label = {
                                        Text(
                                            text = option.label,
                                            maxLines = 1,
                                            softWrap = false,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hide in Recents",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Hide balances in Recent Apps (keeps normal & long screenshots allowed)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = uiState.settings.blurInRecents,
                            onCheckedChange = onToggleBlurInRecents
                        )
                    }
                }
            }

            item(key = "reminders") {
                SettingsSectionCard(title = "Reminders") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsNone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Due-date notifications",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Daily local check around 9:00 AM for loans due today or overdue.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = uiState.settings.remindersEnabled,
                            onCheckedChange = { enabled ->
                                if (!enabled) {
                                    onToggleReminders(false)
                                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !NotificationHelper.hasNotificationPermission(context)
                                ) {
                                    AppLockManager.suppressNextExternalLaunch()
                                    try {
                                        notificationPermissionLauncher.launch(
                                            Manifest.permission.POST_NOTIFICATIONS
                                        )
                                    } catch (e: Exception) {
                                        AppLockManager.clearSuppress()
                                        ErrorLogManager.recordNonFatal(context, "Notification permission", e)
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar(
                                                "Could not request notification permission: ${e.message ?: "unavailable"}"
                                            )
                                        }
                                    }
                                } else {
                                    onToggleReminders(true)
                                }
                            }
                        )
                    }
                }
            }

            item(key = "backup") {
                SettingsSectionCard(title = "Backup & restore") {
                    Text(
                        text = "Export a local copy or restore from a previous LentLog JSON or CSV file.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    val dateTag = remember { LocalDate.now().toString() }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                AppLockManager.suppressNextExternalLaunch()
                                try {
                                    exportJsonLauncher.launch("lentlog-backup-$dateTag.json")
                                } catch (e: Exception) {
                                    AppLockManager.clearSuppress()
                                    ErrorLogManager.recordNonFatal(context, "Backup export", e)
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(
                                            "Could not open file saver: ${e.message ?: "unavailable"}"
                                        )
                                    }
                                }
                            },
                            enabled = !uiState.isBusy,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FileUpload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Export JSON",
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                AppLockManager.suppressNextExternalLaunch()
                                try {
                                    exportCsvLauncher.launch("lentlog-backup-$dateTag.csv")
                                } catch (e: Exception) {
                                    AppLockManager.clearSuppress()
                                    ErrorLogManager.recordNonFatal(context, "Backup export", e)
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(
                                            "Could not open file saver: ${e.message ?: "unavailable"}"
                                        )
                                    }
                                }
                            },
                            enabled = !uiState.isBusy,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FileUpload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Export CSV",
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = {
                            AppLockManager.suppressNextExternalLaunch()
                            try {
                                importLauncher.launch(
                                    arrayOf("application/json", "text/csv", "text/comma-separated-values", "text/plain", "*/*")
                                )
                            } catch (e: Exception) {
                                AppLockManager.clearSuppress()
                                ErrorLogManager.recordNonFatal(context, "Backup import", e)
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(
                                        "Could not open file picker: ${e.message ?: "unavailable"}"
                                    )
                                }
                            }
                        },
                        enabled = !uiState.isBusy,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileDownload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Import / restore backup",
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "JSON is recommended for full backup & restore; CSV is ideal for viewing in spreadsheets.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Backups from v0.1.0 and v0.1.1 restore directly (all older loans import as I Lent).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                    )
                }
            }

            if (isDebuggable) {
                item(key = "replay_setup") {
                    Surface(
                        onClick = onReplaySetup,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, LentLogColors.cardBorder),
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Replay,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Replay setup guide",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Review welcome, currency, and theme options",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            item(key = "whats_new") {
                Surface(
                    onClick = onOpenChangelog,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, LentLogColors.cardBorder),
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NewReleases,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "What's new",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Version history and recent improvements",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            item(key = "error_logs") {
                Surface(
                    onClick = onOpenErrorLogs,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, LentLogColors.cardBorder),
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BugReport,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Error logs",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (errorLogCount <= 0) {
                                    "No errors recorded"
                                } else {
                                    "$errorLogCount logged on this device"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            item(key = "privacy") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, LentLogColors.cardBorder),
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OfflinePin,
                                contentDescription = null,
                                tint = LentLogColors.semantic.settled,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "100% offline. No account, no internet permission, no cloud sync or analytics.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    LentLogLogo(
                        isDark = LentLogColors.isDark,
                        modifier = Modifier.height(60.dp)
                    )

                    Text(
                        text = "LentLog v$versionName",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    val pending = uiState.pendingImport
    if (pending != null) {
        var replaceExisting by remember(pending) { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = onDismissImport,
            title = {
                com.lentlog.app.ui.lock.ProtectOverlayWindow()
                Text("Restore backup")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${pending.format.label} backup · schema v${pending.effectiveVersion}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (pending.isLegacyBackup) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LentLogColors.semantic.borrowedContainer
                        ) {
                            Text(
                                text = "Legacy v0.1.0/v0.1.1 backup detected — existing entries will import as 'I Lent'.",
                                style = MaterialTheme.typography.bodySmall,
                                color = LentLogColors.semantic.onBorrowedContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            RestoreSummaryRow("People", pending.peopleCount.toString())
                            RestoreSummaryRow("I Lent loans", pending.lentCount.toString())
                            RestoreSummaryRow("I Borrowed loans", pending.borrowedCount.toString())
                            RestoreSummaryRow("Repayments", pending.repaymentCount.toString())
                        }
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = replaceExisting,
                            onClick = { replaceExisting = true },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            label = { Text("Replace all", maxLines = 1, softWrap = false) }
                        )
                        SegmentedButton(
                            selected = !replaceExisting,
                            onClick = { replaceExisting = false },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            label = { Text("Merge", maxLines = 1, softWrap = false) }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { onConfirmImport(replaceExisting) },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Restore backup", maxLines = 1, softWrap = false)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissImport) {
                    Text("Cancel", maxLines = 1, softWrap = false)
                }
            }
        )
    }
}

@Composable
private fun RestoreSummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ThemeModeSelector(
    selectedMode: ThemeMode,
    onSelectMode: (ThemeMode) -> Unit
) {
    val containerShape = RoundedCornerShape(999.dp)
    val pillShape = RoundedCornerShape(999.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp),
        shape = containerShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, LentLogColors.cardBorder),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ThemeMode.entries.forEach { mode ->
                val isSelected = selectedMode == mode
                val bgColor = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                val fgColor = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(pillShape)
                        .background(bgColor)
                        .clickable { onSelectMode(mode) }
                        .semantics {
                            role = Role.RadioButton
                            selected = isSelected
                            contentDescription = "${mode.label} theme"
                        }
                        .padding(horizontal = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.5.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            letterSpacing = (-0.2).sp
                        ),
                        color = fgColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun AccentColorSwatchRow(
    selectedAccent: AccentColor,
    dynamicColorActive: Boolean,
    onSelectAccent: (AccentColor) -> Unit
) {
    val isDark = LentLogColors.isDark
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        AccentColor.entries.forEach { accent ->
            val isSelected = !dynamicColorActive && selectedAccent == accent
            val swatchColor = Color(accent.swatchHex)
            val ringColor = if (isDark) {
                MaterialTheme.colorScheme.onSurface
            } else {
                swatchColor
            }
            val checkTint = if (accent == AccentColor.AMBER) {
                Color(0xFF241600)
            } else {
                Color.White
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(CircleShape)
                    .clickable { onSelectAccent(accent) }
                    .semantics {
                        role = Role.RadioButton
                        selected = isSelected
                        contentDescription = "${accent.label} accent"
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .then(
                            if (isSelected) {
                                Modifier.border(BorderStroke(2.dp, ringColor), CircleShape)
                            } else {
                                Modifier
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isSelected) 28.dp else 30.dp)
                            .alpha(if (dynamicColorActive) 0.52f else 1f)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(
                                BorderStroke(
                                    1.dp,
                                    if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.10f)
                                ),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = checkTint,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, LentLogColors.cardBorder),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}
