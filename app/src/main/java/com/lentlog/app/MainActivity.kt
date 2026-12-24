package com.lentlog.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lentlog.app.data.preferences.ThemeMode
import com.lentlog.app.data.preferences.UserSettings
import com.lentlog.app.ui.navigation.LentLogNavGraph
import com.lentlog.app.ui.theme.LauncherIconManager
import com.lentlog.app.ui.theme.LentLogTheme

class MainActivity : ComponentActivity() {
    // Remember the latest resolved theme so onStop() only flips launcher aliases after the user leaves.
    private var pendingDarkIcon: Boolean? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as LentLogApp).container

        setContent {
            val loadedSettings: UserSettings? by container.settingsStore.settings.collectAsStateWithLifecycle(
                initialValue = null
            )
            val settings = loadedSettings ?: return@setContent

            // Lock initial start destination once DataStore emits so completing setup doesn't recreate NavHost.
            val startInSetup = remember { !settings.hasCompletedSetup }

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

            LentLogTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor
            ) {
                LentLogNavGraph(
                    container = container,
                    currentSettings = settings,
                    startInSetup = startInSetup
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        LauncherIconManager.clearSuppress()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && !LauncherIconManager.consumeSuppressNextStop()) {
            pendingDarkIcon?.let { isDark ->
                LauncherIconManager.applyLauncherIcon(this, isDark)
            }
        }
    }
}
