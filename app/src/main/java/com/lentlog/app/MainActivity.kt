package com.lentlog.app

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.pm.PackageInfoCompat
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lentlog.app.data.preferences.ThemeMode
import com.lentlog.app.data.preferences.UserSettings
import com.lentlog.app.ui.changelog.ChangelogData
import com.lentlog.app.ui.changelog.WhatsNewScreen
import com.lentlog.app.ui.lock.AppLockManager
import com.lentlog.app.ui.lock.AppLockScreen
import com.lentlog.app.ui.navigation.LentLogNavGraph
import com.lentlog.app.ui.theme.LauncherIconManager
import com.lentlog.app.ui.theme.LentLogTheme
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    // Remember the latest resolved theme so onStop() only flips launcher aliases after the user leaves.
    private var pendingDarkIcon: Boolean? = null

    private var latestSettings: UserSettings? = null
    private var isLocked by mutableStateOf(false)
    private var lockErrorMessage by mutableStateOf<String?>(null)
    private var hasEvaluatedColdStartLock = false
    private var backgroundedAtElapsedMillis: Long? = null
    private var lastStopWasSuppressed = false
    private var autoPromptAttemptedForCurrentLock = false

    private var appVersionCode: Int = 0
    private var appVersionName: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val pkgInfo = runCatching {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(packageName, 0)
        }.getOrNull()
        appVersionCode = pkgInfo?.let { PackageInfoCompat.getLongVersionCode(it).toInt() } ?: 0
        appVersionName = pkgInfo?.versionName.takeUnless { it.isNullOrBlank() } ?: "0.1.4-test.1"

        val container = (application as LentLogApp).container

        setContent {
            val loadedSettings: UserSettings? by container.settingsStore.settings.collectAsStateWithLifecycle(
                initialValue = null
            )
            val settings = loadedSettings ?: return@setContent
            latestSettings = settings

            // Lock cold-start state once DataStore emits so completing setup or unlocking doesn't recreate NavHost.
            if (!hasEvaluatedColdStartLock) {
                hasEvaluatedColdStartLock = true
                if (settings.appLockEnabled) {
                    isLocked = true
                    autoPromptAttemptedForCurrentLock = false
                }
            }

            // If user turns off app lock from Settings, ensure lock screen stays clear.
            if (!settings.appLockEnabled && isLocked) {
                isLocked = false
                lockErrorMessage = null
            }

            // Cover cold start where DataStore emits slightly after onResume().
            LaunchedEffect(settings.appLockEnabled, isLocked) {
                if (
                    settings.appLockEnabled &&
                    isLocked &&
                    !autoPromptAttemptedForCurrentLock &&
                    lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
                ) {
                    autoPromptAttemptedForCurrentLock = true
                    triggerUnlockPrompt()
                }
            }

            val startInSetup = remember { !settings.hasCompletedSetup }
            var whatsNewDismissed by remember { mutableStateOf(false) }
            var openFullChangelogAfterWhatsNew by remember { mutableStateOf(false) }
            val coroutineScope = rememberCoroutineScope()

            val isDark = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            pendingDarkIcon = isDark

            LaunchedEffect(settings.themeMode) {
                LauncherIconManager.syncNightMode(this@MainActivity, settings.themeMode)
            }

            LaunchedEffect(isDark) {
                val style = if (isDark) {
                    SystemBarStyle.dark(Color.Transparent.toArgb())
                } else {
                    SystemBarStyle.light(
                        Color.Transparent.toArgb(),
                        Color.Transparent.toArgb()
                    )
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }

            val showWhatsNew = !whatsNewDismissed &&
                !startInSetup &&
                ChangelogData.shouldShowWhatsNew(
                    hasCompletedSetup = settings.hasCompletedSetup,
                    currentVersionCode = appVersionCode,
                    currentVersionName = appVersionName,
                    lastSeenVersionCode = settings.lastSeenVersionCode,
                    lastSeenVersionName = settings.lastSeenVersionName
                )

            LentLogTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor
            ) {
                when {
                    settings.appLockEnabled && isLocked -> {
                        AppLockScreen(
                            errorMessage = lockErrorMessage,
                            onUnlockClick = { triggerUnlockPrompt() }
                        )
                    }
                    showWhatsNew -> {
                        WhatsNewScreen(
                            entry = ChangelogData.latest,
                            onDismiss = {
                                whatsNewDismissed = true
                                coroutineScope.launch {
                                    container.settingsStore.markVersionSeen(appVersionCode, appVersionName)
                                }
                            },
                            onViewFullHistory = {
                                openFullChangelogAfterWhatsNew = true
                                whatsNewDismissed = true
                                coroutineScope.launch {
                                    container.settingsStore.markVersionSeen(appVersionCode, appVersionName)
                                }
                            }
                        )
                    }
                    else -> {
                        LentLogNavGraph(
                            container = container,
                            currentSettings = settings,
                            startInSetup = startInSetup,
                            startInChangelog = openFullChangelogAfterWhatsNew,
                            currentVersionCode = appVersionCode,
                            currentVersionName = appVersionName,
                            onSetupFinished = {
                                // Prevent What's New from showing immediately after brand-new setup.
                                whatsNewDismissed = true
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val settings = latestSettings
        if (settings != null && AppLockManager.shouldLockOnForeground(
                appLockEnabled = settings.appLockEnabled,
                timeoutSeconds = settings.appLockTimeoutSeconds,
                backgroundedAtElapsedMillis = backgroundedAtElapsedMillis,
                nowElapsedMillis = SystemClock.elapsedRealtime(),
                wasSuppressed = lastStopWasSuppressed
            )
        ) {
            isLocked = true
            lockErrorMessage = null
            autoPromptAttemptedForCurrentLock = false
        }
        backgroundedAtElapsedMillis = null
        lastStopWasSuppressed = false
    }

    override fun onResume() {
        super.onResume()
        LauncherIconManager.clearSuppress()
        val settings = latestSettings
        if (settings?.appLockEnabled == true && isLocked && !autoPromptAttemptedForCurrentLock) {
            autoPromptAttemptedForCurrentLock = true
            triggerUnlockPrompt()
        }
    }

    override fun onStop() {
        super.onStop()
        val suppressIcon = LauncherIconManager.consumeSuppressIconSwap()
        val suppressLock = LauncherIconManager.consumeSuppressAppLock()
        if (!isChangingConfigurations) {
            if (!suppressIcon) {
                pendingDarkIcon?.let { isDark ->
                    LauncherIconManager.applyLauncherIcon(this, isDark)
                }
            }
            lastStopWasSuppressed = suppressLock
            backgroundedAtElapsedMillis = if (suppressLock) null else SystemClock.elapsedRealtime()
        }
    }

    private fun triggerUnlockPrompt() {
        lockErrorMessage = null
        AppLockManager.authenticate(
            activity = this,
            onSuccess = {
                isLocked = false
                lockErrorMessage = null
                autoPromptAttemptedForCurrentLock = false
            },
            onErrorOrCancel = { err ->
                // Stay calmly on the lock screen with the Unlock button; never auto-loop.
                lockErrorMessage = err
            }
        )
    }
}
