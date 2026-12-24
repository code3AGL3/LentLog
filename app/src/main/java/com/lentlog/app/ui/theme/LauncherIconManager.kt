package com.lentlog.app.ui.theme

import android.app.UiModeManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.lentlog.app.data.preferences.ThemeMode

/**
 * Keeps the Android 12+ splash screen night mode and launcher icon alias aligned with the user's
 * selected theme without adding an AppCompat dependency.
 */
object LauncherIconManager {
    private const val LAUNCHER_LIGHT_SUFFIX = ".LauncherLight"
    private const val LAUNCHER_DARK_SUFFIX = ".LauncherDark"
    private const val PREFS_NAME = "lentlog_theme_sync"
    private const val KEY_LAST_NIGHT_MODE = "last_night_mode"

    @Volatile
    private var suppressIconSwap: Boolean = false

    @Volatile
    private var suppressAppLock: Boolean = false

    @Volatile
    private var explicitIconSwapRequested: Boolean = false

    /**
     * Marks that the user explicitly changed their theme preference in Setup or Settings,
     * allowing the next un-suppressed `onStop()` to swap launcher aliases if they differ.
     */
    fun requestIconSwap() {
        explicitIconSwapRequested = true
    }

    /** Returns true and clears the pending explicit-swap flag. */
    fun consumeIconSwapRequested(): Boolean {
        val requested = explicitIconSwapRequested
        explicitIconSwapRequested = false
        return requested
    }

    /**
     * Pure JVM helper deciding whether launcher aliases actually need toggling.
     * Manifest default: `.LauncherLight` enabled (`DEFAULT` or `ENABLED`), `.LauncherDark` disabled.
     */
    fun shouldSwapLauncherAlias(
        isDark: Boolean,
        lightState: Int,
        darkState: Int,
        stateEnabled: Int,
        stateDefault: Int
    ): Boolean {
        val lightEnabled = lightState == stateEnabled || lightState == stateDefault
        val darkEnabled = darkState == stateEnabled
        val alreadyMatches = if (isDark) {
            darkEnabled && !lightEnabled
        } else {
            lightEnabled && !darkEnabled
        }
        return !alreadyMatches
    }

    /**
     * Suppresses the next `onStop()` launcher icon swap AND prevents App Lock from falsely
     * re-locking while an in-app flow opens an external system Activity (file picker, share sheet,
     * permission prompt, or biometric prompt).
     */
    fun suppressNextExternalLaunch() {
        suppressIconSwap = true
        suppressAppLock = true
    }

    /** Backwards-compatible alias for [suppressNextExternalLaunch]. */
    fun suppressNextStop() {
        suppressNextExternalLaunch()
    }

    /** Returns true and clears the icon-swap flag if the current `onStop()` should skip swapping aliases. */
    fun consumeSuppressIconSwap(): Boolean {
        val shouldSuppress = suppressIconSwap
        suppressIconSwap = false
        return shouldSuppress
    }

    /** Backwards-compatible alias for [consumeSuppressIconSwap]. */
    fun consumeSuppressNextStop(): Boolean = consumeSuppressIconSwap()

    /** Returns true and clears the app-lock flag if the current `onStop()` came from an in-app external launch. */
    fun consumeSuppressAppLock(): Boolean {
        val shouldSuppress = suppressAppLock
        suppressAppLock = false
        return shouldSuppress
    }

    /** Clears any leftover suppression flags (e.g., on `onResume()` or failed Activity launch). */
    fun clearSuppress() {
        suppressIconSwap = false
        suppressAppLock = false
    }

    /**
     * Syncs the application night mode so the Android 12+ splash screen matches the in-app theme.
     * Calls [UiModeManager.setApplicationNightMode] only when the desired mode differs from the
     * last applied value to avoid unnecessary system binder calls and configuration churn.
     * On API 30 and below, this app intentionally omits AppCompat; Compose still applies the
     * chosen theme inside [LentLogTheme].
     */
    fun syncNightMode(context: Context, themeMode: ThemeMode) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val nightMode = when (themeMode) {
            ThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
            ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
            ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
        }
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val lastApplied = prefs.getInt(KEY_LAST_NIGHT_MODE, UiModeManager.MODE_NIGHT_AUTO)
            if (lastApplied == nightMode) return

            val uiModeManager = context.getSystemService(UiModeManager::class.java) ?: return
            uiModeManager.setApplicationNightMode(nightMode)
            prefs.edit().putInt(KEY_LAST_NIGHT_MODE, nightMode).apply()
        } catch (_: Exception) {
            // Safely ignore OEM/platform restrictions when syncing splash screen night mode.
        }
    }

    /**
     * Switches between `.LauncherLight` and `.LauncherDark` activity aliases.
     * Call from `Activity.onStop()` only when the user changed theme so changing themes never
     * interrupts mid-tap and fresh launches on Samsung One UI don't disable their active alias.
     * Note: Android home-screen launchers may take a few seconds to refresh the updated icon.
     */
    fun applyLauncherIcon(context: Context, isDark: Boolean) {
        try {
            val appContext = context.applicationContext
            val pm = appContext.packageManager
            val packageName = appContext.packageName
            val lightComponent = ComponentName(packageName, "$packageName$LAUNCHER_LIGHT_SUFFIX")
            val darkComponent = ComponentName(packageName, "$packageName$LAUNCHER_DARK_SUFFIX")

            val lightState = pm.getComponentEnabledSetting(lightComponent)
            val darkState = pm.getComponentEnabledSetting(darkComponent)

            if (
                !shouldSwapLauncherAlias(
                    isDark = isDark,
                    lightState = lightState,
                    darkState = darkState,
                    stateEnabled = PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    stateDefault = PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
                )
            ) {
                return
            }

            val (enableTarget, disableTarget) = if (isDark) {
                darkComponent to lightComponent
            } else {
                lightComponent to darkComponent
            }

            // Enable the new alias first so the app always has an active launcher entry.
            pm.setComponentEnabledSetting(
                enableTarget,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
            pm.setComponentEnabledSetting(
                disableTarget,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        } catch (_: Exception) {
            // Safely ignore OEM/launcher restrictions on component state updates.
        }
    }
}
