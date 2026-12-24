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

    /**
     * Syncs the application night mode so the Android 12+ splash screen matches the in-app theme.
     * On API 30 and below, [UiModeManager.setApplicationNightMode] is unavailable and this app
     * intentionally omits AppCompat; Compose still applies the chosen theme inside [LentLogTheme].
     */
    fun syncNightMode(context: Context, themeMode: ThemeMode) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        runCatching {
            val uiModeManager = context.getSystemService(UiModeManager::class.java) ?: return
            val nightMode = when (themeMode) {
                ThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
                ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
                ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
            }
            uiModeManager.setApplicationNightMode(nightMode)
        }
    }

    /**
     * Switches between `.LauncherLight` and `.LauncherDark` activity aliases.
     * Call from `Activity.onStop()` so changing themes never interrupts the user mid-tap.
     * Note: Android home-screen launchers may take a few seconds to refresh the updated icon.
     */
    fun applyLauncherIcon(context: Context, isDark: Boolean) {
        try {
            val pm = context.packageManager
            val packageName = context.packageName
            val lightComponent = ComponentName(packageName, "$packageName$LAUNCHER_LIGHT_SUFFIX")
            val darkComponent = ComponentName(packageName, "$packageName$LAUNCHER_DARK_SUFFIX")

            val lightState = pm.getComponentEnabledSetting(lightComponent)
            val darkState = pm.getComponentEnabledSetting(darkComponent)

            // Manifest default: LauncherLight enabled, LauncherDark disabled.
            val lightEnabled = lightState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                lightState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            val darkEnabled = darkState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED

            val alreadyMatches = if (isDark) {
                darkEnabled && !lightEnabled
            } else {
                lightEnabled && !darkEnabled
            }
            if (alreadyMatches) return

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
