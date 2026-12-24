package com.lentlog.app

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.content.pm.PackageInfoCompat
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lentlog.app.data.preferences.ThemeMode
import com.lentlog.app.data.preferences.UserSettings
import com.lentlog.app.ui.changelog.ChangelogData
import com.lentlog.app.ui.lock.AppLockManager
import com.lentlog.app.ui.lock.AppLockScreen
import com.lentlog.app.ui.lock.LocalAppLockEnabled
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
    private var hasWindowFocusState = true

    // Pre-attached privacy overlay for API < 31 (toggled strictly via alpha to avoid layout lag).
    private var privacyOverlay: FrameLayout? = null
    private var privacyLogoView: ImageView? = null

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
        appVersionName = pkgInfo?.versionName.takeUnless { it.isNullOrBlank() } ?: "0.1.4-test.3"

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
                    lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
                ) {
                    autoPromptAttemptedForCurrentLock = true
                    triggerUnlockPrompt()
                }
                updateRecentsPrivacy(hasWindowFocusState)
            }

            val startInSetup = remember { !settings.hasCompletedSetup }
            var whatsNewDismissed by remember { mutableStateOf(false) }
            val coroutineScope = rememberCoroutineScope()

            val isDark = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            pendingDarkIcon = isDark

            LaunchedEffect(isDark) {
                updatePrivacyOverlayTheme(isDark)
            }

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

            val showWhatsNewOnHome = !whatsNewDismissed &&
                !startInSetup &&
                !isLocked &&
                ChangelogData.shouldShowWhatsNew(
                    hasCompletedSetup = settings.hasCompletedSetup,
                    currentVersionCode = appVersionCode,
                    currentVersionName = appVersionName,
                    lastSeenVersionCode = settings.lastSeenVersionCode,
                    lastSeenVersionName = settings.lastSeenVersionName,
                    lastSeenChangelogVersion = settings.lastSeenChangelogVersion
                )

            LentLogTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor
            ) {
                CompositionLocalProvider(
                    LocalAppLockEnabled provides settings.appLockEnabled
                ) {
                    if (settings.appLockEnabled && isLocked) {
                        AppLockScreen(
                            errorMessage = lockErrorMessage,
                            onUnlockClick = { triggerUnlockPrompt() }
                        )
                    } else {
                        LentLogNavGraph(
                            container = container,
                            currentSettings = settings,
                            startInSetup = startInSetup,
                            currentVersionCode = appVersionCode,
                            currentVersionName = appVersionName,
                            whatsNewEntry = if (showWhatsNewOnHome) ChangelogData.latest else null,
                            onDismissWhatsNew = {
                                whatsNewDismissed = true
                                coroutineScope.launch {
                                    container.settingsStore.markVersionSeen(appVersionCode, appVersionName)
                                }
                            },
                            onSetupFinished = {
                                // Prevent What's New from showing immediately after brand-new setup.
                                whatsNewDismissed = true
                            }
                        )
                    }
                }
            }
        }

        // Attach API < 31 privacy overlay after setContent so it always sits above Compose content.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            attachLegacyPrivacyOverlay()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        hasWindowFocusState = hasFocus
        updateRecentsPrivacy(hasFocus)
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
        updateRecentsPrivacy(hasWindowFocusState)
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

    private fun updateRecentsPrivacy(hasFocus: Boolean) {
        val appLockEnabled = latestSettings?.appLockEnabled == true
        val shouldMask = AppLockManager.shouldShowRecentsPrivacy(
            appLockEnabled = appLockEnabled,
            isLocked = isLocked,
            hasWindowFocus = hasFocus
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            window.decorView.setRenderEffect(
                if (shouldMask) {
                    RenderEffect.createBlurEffect(28f, 28f, Shader.TileMode.CLAMP)
                } else {
                    null
                }
            )
        } else {
            privacyOverlay?.alpha = if (shouldMask) 1f else 0f
        }
    }

    private fun attachLegacyPrivacyOverlay() {
        val logoSizePx = (160 * resources.displayMetrics.density).toInt()
        val logo = ImageView(this).apply {
            layoutParams = FrameLayout.LayoutParams(logoSizePx, logoSizePx, Gravity.CENTER)
            scaleType = ImageView.ScaleType.FIT_CENTER
            setImageResource(R.drawable.lentlog_logo_light)
        }
        val overlay = FrameLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(ContextCompat.getColor(this@MainActivity, R.color.ic_launcher_light_background))
            alpha = 0f
            isClickable = false
            isFocusable = false
            elevation = 1000f
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            addView(logo)
        }
        addContentView(
            overlay,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        privacyOverlay = overlay
        privacyLogoView = logo
    }

    private fun updatePrivacyOverlayTheme(isDark: Boolean) {
        val overlay = privacyOverlay ?: return
        val bgRes = if (isDark) R.color.ic_launcher_dark_background else R.color.ic_launcher_light_background
        val logoRes = if (isDark) R.drawable.lentlog_logo_dark else R.drawable.lentlog_logo_light
        overlay.setBackgroundColor(ContextCompat.getColor(this, bgRes))
        privacyLogoView?.setImageResource(logoRes)
    }

    private fun triggerUnlockPrompt() {
        lockErrorMessage = null
        AppLockManager.authenticate(
            activity = this,
            onSuccess = {
                isLocked = false
                lockErrorMessage = null
                autoPromptAttemptedForCurrentLock = false
                updateRecentsPrivacy(hasWindowFocusState)
            },
            onErrorOrCancel = { err ->
                // Stay calmly on the lock screen with the Unlock button; never auto-loop.
                lockErrorMessage = err
            }
        )
    }
}
