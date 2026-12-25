package com.lentlog.app

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.Choreographer
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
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
import com.lentlog.app.ui.lock.AppLockOverlayDialog
import com.lentlog.app.ui.lock.LocalAppLockEnabled
import com.lentlog.app.ui.lock.RootScreen
import com.lentlog.app.ui.navigation.LentLogNavGraph
import com.lentlog.app.ui.theme.LentLogTheme
import com.lentlog.app.ui.theme.syncNightMode
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    private var latestSettings: UserSettings? = null
    // Mirrored from collected DataStore settings (defaults true until first emission so cold starts
    // stay privacy-safe) so lifecycle callbacks never read a stale value.
    private var currentBlurInRecents: Boolean = true
    private var isLocked by mutableStateOf(false)
    private var lockErrorMessage by mutableStateOf<String?>(null)
    private var hasEvaluatedColdStartLock = false
    private var backgroundedAtElapsedMillis: Long? = null
    private var lastStopWasSuppressed = false
    private var autoPromptAttemptedForCurrentLock = false
    private var isWindowObscured by mutableStateOf(false)
    private var isExitingToBackground = false
    private var exitFrameCallback: Choreographer.FrameCallback? = null
    private var exitFrameStep = 0
    private var autoPromptPosted = false

    // Pre-attached privacy overlay for API < 31 (toggled strictly via alpha to avoid layout lag).
    private var privacyOverlay: FrameLayout? = null
    private var privacyLogoView: ImageView? = null

    private var appVersionCode: Int = 0
    private var appVersionName: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Default privacy-safe on API 33+ until DataStore emits the saved preference.
        applyRecentsScreenshotPolicy(currentBlurInRecents)

        val pkgInfo = runCatching {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(packageName, 0)
        }.getOrNull()
        appVersionCode = pkgInfo?.let { PackageInfoCompat.getLongVersionCode(it).toInt() } ?: 0
        appVersionName = pkgInfo?.versionName.takeUnless { it.isNullOrBlank() } ?: "0.1.8-test.2"

        val container = (application as LentLogApp).container

        setContent {
            val loadedSettings: UserSettings? by container.settingsStore.settings.collectAsStateWithLifecycle(
                initialValue = null
            )

            // Hold a plain themed background until DataStore emits its first disk snapshot so cold
            // starts never flash Setup or skip App Lock.
            val settings = loadedSettings
            if (settings == null) {
                val systemDark = isSystemInDarkTheme()
                val bgColor = if (systemDark) Color(0xFF181C25) else Color(0xFFFFFFFF)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(bgColor)
                )
                return@setContent
            }
            latestSettings = settings
            currentBlurInRecents = settings.blurInRecents

            // Evaluate cold-start lock once DataStore emits.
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

            // Apply API 33+ Recents thumbnail hiding immediately whenever the toggle changes,
            // strictly tied to blurInRecents (independent of App Lock).
            LaunchedEffect(settings.blurInRecents) {
                currentBlurInRecents = settings.blurInRecents
                applyRecentsScreenshotPolicy(settings.blurInRecents)
                updateRecentsPrivacy()
            }

            // Cover cold start where DataStore emits slightly after onResume().
            LaunchedEffect(settings.appLockEnabled, settings.blurInRecents, isLocked, isWindowObscured) {
                if (settings.appLockEnabled && isLocked && !autoPromptAttemptedForCurrentLock) {
                    scheduleAutoUnlockPrompt()
                }
                updateRecentsPrivacy()
            }

            // Track whether this launch began in Setup strictly to suppress What's New right after
            // completing fresh setup; NEVER freeze NavGraph's startInSetup flag with remember {}.
            val launchedInSetupSession = rememberSaveable { !settings.hasCompletedSetup }
            var whatsNewDismissed by remember { mutableStateOf(false) }
            val coroutineScope = rememberCoroutineScope()

            val isDark = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            LaunchedEffect(isDark) {
                updatePrivacyOverlayTheme(isDark)
            }

            LaunchedEffect(settings.themeMode) {
                syncNightMode(this@MainActivity, settings.themeMode)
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

            val rootScreen = AppLockManager.resolveRootScreen(
                settingsLoaded = true,
                hasCompletedSetup = settings.hasCompletedSetup,
                appLockEnabled = settings.appLockEnabled,
                isLocked = isLocked
            )

            val showWhatsNewOnHome = !whatsNewDismissed &&
                !launchedInSetupSession &&
                AppLockManager.shouldAllowWhatsNewModal(rootScreen) &&
                ChangelogData.shouldShowWhatsNew(
                    hasCompletedSetup = settings.hasCompletedSetup,
                    currentVersionCode = appVersionCode,
                    currentVersionName = appVersionName,
                    lastSeenVersionCode = settings.lastSeenVersionCode,
                    lastSeenVersionName = settings.lastSeenVersionName,
                    lastSeenChangelogVersion = settings.lastSeenChangelogVersion
                )

            val shouldMountNavHost = AppLockManager.shouldMountMainNavHost(
                settingsLoaded = true,
                hasCompletedSetup = settings.hasCompletedSetup,
                rootScreen = rootScreen
            )
            val isLockOverlayVisible = rootScreen == RootScreen.LOCK

            val blurUnlockedContent = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                AppLockManager.shouldBlurUnlockedContent(
                    appLockEnabled = settings.appLockEnabled,
                    isLocked = isLocked,
                    isWindowObscured = isWindowObscured,
                    blurInRecentsEnabled = settings.blurInRecents
                )

            val focusManager = LocalFocusManager.current
            val keyboardController = LocalSoftwareKeyboardController.current
            LaunchedEffect(isLockOverlayVisible) {
                if (isLockOverlayVisible) {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                }
            }

            LentLogTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor,
                numberFormatMode = settings.numberFormatMode
            ) {
                CompositionLocalProvider(
                    LocalAppLockEnabled provides settings.appLockEnabled
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (shouldMountNavHost) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(
                                        if (blurUnlockedContent) Modifier.blur(24.dp) else Modifier
                                    )
                                    .then(
                                        if (isLockOverlayVisible) {
                                            Modifier
                                                .clearAndSetSemantics {}
                                                .focusProperties { canFocus = false }
                                        } else {
                                            Modifier
                                        }
                                    )
                            ) {
                                LentLogNavGraph(
                                    container = container,
                                    currentSettings = settings,
                                    startInSetup = !settings.hasCompletedSetup,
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
                                    },
                                    onBackFromHome = { moveTaskToBackWithBlur() }
                                )
                            }
                        }

                        if (isLockOverlayVisible) {
                            // Opaque instant cover inside the Activity window prevents any 1-frame flash
                            // before the fullscreen Dialog window attaches, and intercepts touches/Back.
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.background)
                                    .pointerInput(Unit) {
                                        awaitPointerEventScope {
                                            while (true) {
                                                awaitPointerEvent().changes.forEach { it.consume() }
                                            }
                                        }
                                    }
                            )
                            BackHandler {
                                moveTaskToBack(true)
                            }
                            AppLockOverlayDialog(
                                errorMessage = lockErrorMessage,
                                onUnlockClick = { triggerUnlockPrompt() },
                                onBackPressed = { moveTaskToBack(true) }
                            )
                        }
                    }
                }
            }
        }

        // Attach API < 31 privacy overlay after setContent so it always sits above Compose content.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            attachLegacyPrivacyOverlay()
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (currentBlurInRecents && !AppLockManager.isSuppressPending()) {
            isWindowObscured = true
            updateRecentsPrivacy()
        }
    }

    override fun onPause() {
        super.onPause()
        if (currentBlurInRecents && !AppLockManager.isSuppressPending()) {
            isWindowObscured = true
            updateRecentsPrivacy()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // Intentionally do NOT engage Recents blur on hasFocus == false: floating screenshot and
        // scroll-capture toolbars steal window focus without leaving the app and would blur
        // stitched long screenshots. On API 33+, Recents privacy is enforced reliably via
        // setRecentsScreenshotEnabled(!blurInRecents) (no FLAG_SECURE), while API 31-32 and
        // API < 31 keep lifecycle-triggered blur/overlay on onUserLeaveHint/onPause/onStop.
        if (hasFocus) {
            cancelPendingExitCallback()
            if (AppLockManager.shouldClearWindowObscured(
                    hasWindowFocus = true,
                    isResumed = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED),
                    isExitingToBackground = isExitingToBackground
                )
            ) {
                isWindowObscured = false
            }
            updateRecentsPrivacy()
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
        cancelPendingExitCallback()
        AppLockManager.clearSuppress()
        isWindowObscured = false
        applyRecentsScreenshotPolicy(currentBlurInRecents)
        if (latestSettings?.appLockEnabled == true && isLocked && !autoPromptAttemptedForCurrentLock) {
            scheduleAutoUnlockPrompt()
        }
        updateRecentsPrivacy()
    }

    override fun onStop() {
        super.onStop()
        val suppressLock = AppLockManager.consumeSuppressAppLock()
        if (!isChangingConfigurations) {
            lastStopWasSuppressed = suppressLock
            backgroundedAtElapsedMillis = if (suppressLock) null else SystemClock.elapsedRealtime()
            if (currentBlurInRecents && !suppressLock) {
                isWindowObscured = true
                updateRecentsPrivacy()
            }
        }
    }

    override fun onDestroy() {
        cancelPendingExitCallback()
        super.onDestroy()
    }

    private fun cancelPendingExitCallback() {
        exitFrameCallback?.let { callback ->
            runCatching { Choreographer.getInstance().removeFrameCallback(callback) }
        }
        exitFrameCallback = null
        exitFrameStep = 0
        isExitingToBackground = false
    }

    private fun moveTaskToBackWithBlur() {
        if (isFinishing || isDestroyed || isExitingToBackground) return

        // When App Lock or Hide in Recents is off, exit to Home immediately without adding a frame delay.
        if (latestSettings?.appLockEnabled != true || !currentBlurInRecents) {
            moveTaskToBack(true)
            return
        }

        isExitingToBackground = true
        isWindowObscured = true
        updateRecentsPrivacy()
        window.peekDecorView()?.invalidate()

        val choreographer = Choreographer.getInstance()
        exitFrameStep = 0
        val callback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (isFinishing || isDestroyed || !isExitingToBackground) {
                    exitFrameCallback = null
                    exitFrameStep = 0
                    return
                }
                exitFrameStep += 1
                if (exitFrameStep < 2) {
                    choreographer.postFrameCallback(this)
                } else {
                    exitFrameCallback = null
                    exitFrameStep = 0
                    isExitingToBackground = false
                    if (!isFinishing && !isDestroyed) {
                        moveTaskToBack(true)
                    }
                }
            }
        }
        exitFrameCallback = callback
        choreographer.postFrameCallback(callback)
    }

    private fun scheduleAutoUnlockPrompt() {
        if (autoPromptPosted || autoPromptAttemptedForCurrentLock) return
        val decorView = window.peekDecorView() ?: return
        autoPromptPosted = true
        decorView.post {
            autoPromptPosted = false
            if (
                !isFinishing &&
                !isDestroyed &&
                lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) &&
                latestSettings?.appLockEnabled == true &&
                isLocked &&
                !autoPromptAttemptedForCurrentLock &&
                !supportFragmentManager.isStateSaved
            ) {
                val started = triggerUnlockPrompt()
                if (started) {
                    autoPromptAttemptedForCurrentLock = true
                }
            }
        }
    }

    private fun applyRecentsScreenshotPolicy(blurInRecentsEnabled: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                setRecentsScreenshotEnabled(
                    AppLockManager.shouldAllowRecentsScreenshot(blurInRecentsEnabled)
                )
            }
        }
    }

    private fun updateRecentsPrivacy() {
        if (isDestroyed) return
        val appLockEnabled = latestSettings?.appLockEnabled == true
        val blurInRecentsEnabled = currentBlurInRecents

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val shouldBlur = AppLockManager.shouldBlurUnlockedContent(
                appLockEnabled = appLockEnabled,
                isLocked = isLocked,
                isWindowObscured = isWindowObscured,
                blurInRecentsEnabled = blurInRecentsEnabled
            )
            val decorView = window.peekDecorView() ?: return
            runCatching {
                decorView.setRenderEffect(
                    if (shouldBlur) {
                        RenderEffect.createBlurEffect(28f, 28f, Shader.TileMode.CLAMP)
                    } else {
                        null
                    }
                )
            }
        } else {
            val shouldMask = AppLockManager.shouldShowRecentsPrivacy(
                appLockEnabled = appLockEnabled,
                isLocked = isLocked,
                hasWindowFocus = !isWindowObscured,
                blurInRecentsEnabled = blurInRecentsEnabled
            )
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

    private fun triggerUnlockPrompt(): Boolean {
        lockErrorMessage = null
        return AppLockManager.authenticate(
            activity = this,
            onSuccess = {
                isLocked = false
                lockErrorMessage = null
                autoPromptAttemptedForCurrentLock = false
                if (AppLockManager.shouldClearWindowObscured(
                        hasWindowFocus = hasWindowFocus(),
                        isResumed = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED),
                        isExitingToBackground = isExitingToBackground
                    )
                ) {
                    isWindowObscured = false
                }
                updateRecentsPrivacy()
            },
            onErrorOrCancel = { err ->
                // Stay calmly on the lock screen with the Unlock button; never auto-loop.
                lockErrorMessage = err
            }
        )
    }
}
