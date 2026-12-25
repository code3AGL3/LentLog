package com.lentlog.app.ui.theme

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.lentlog.app.data.preferences.AccentColor
import com.lentlog.app.data.preferences.ThemeMode
import com.lentlog.app.domain.NumberFormatMode

@Immutable
data class SemanticColors(
    val settled: Color,
    val settledContainer: Color,
    val onSettledContainer: Color,
    val overdue: Color,
    val overdueContainer: Color,
    val onOverdueContainer: Color,
    val pending: Color,
    val pendingContainer: Color,
    val onPendingContainer: Color,
    val borrowed: Color,
    val borrowedContainer: Color,
    val onBorrowedContainer: Color
)

private val LightSemanticColors = SemanticColors(
    settled = SettledGreenLight,
    settledContainer = SettledGreenContainerLight,
    onSettledContainer = OnSettledGreenContainerLight,
    overdue = OverdueAccentLight,
    overdueContainer = OverdueContainerLight,
    onOverdueContainer = OnOverdueContainerLight,
    pending = PendingAmberLight,
    pendingContainer = PendingContainerLight,
    onPendingContainer = OnPendingContainerLight,
    borrowed = PendingAmberLight,
    borrowedContainer = PendingContainerLight,
    onBorrowedContainer = OnPendingContainerLight
)

private val DarkSemanticColors = SemanticColors(
    settled = SettledGreenDark,
    settledContainer = SettledGreenContainerDark,
    onSettledContainer = OnSettledGreenContainerDark,
    overdue = OverdueAccentDark,
    overdueContainer = OverdueContainerDark,
    onOverdueContainer = OnOverdueContainerDark,
    pending = PendingAmberDark,
    pendingContainer = PendingContainerDark,
    onPendingContainer = OnPendingContainerDark,
    borrowed = PendingAmberDark,
    borrowedContainer = PendingContainerDark,
    onBorrowedContainer = OnPendingContainerDark
)

val LocalSemanticColors = staticCompositionLocalOf { LightSemanticColors }
val LocalIsDarkTheme = staticCompositionLocalOf { false }
val LocalIsAmoledTheme = staticCompositionLocalOf { false }
val LocalCardBorderColor = staticCompositionLocalOf { CardBorderLight }
val LocalNumberFormatMode = staticCompositionLocalOf { NumberFormatMode.AUTO }

private fun buildLightColorScheme(accent: AccentColor): ColorScheme {
    val palette = accentHexPalette(accent, ThemeSurface.LIGHT)
    return lightColorScheme(
        primary = Color(palette.primary),
        onPrimary = Color(palette.onPrimary),
        primaryContainer = Color(palette.primaryContainer),
        onPrimaryContainer = Color(palette.onPrimaryContainer),
        secondary = Color(palette.secondary),
        onSecondary = Color(palette.onSecondary),
        secondaryContainer = Color(palette.secondaryContainer),
        onSecondaryContainer = Color(palette.onSecondaryContainer),
        tertiary = Color(palette.tertiary),
        onTertiary = Color(palette.onTertiary),
        background = NeutralLightBackground,
        onBackground = NeutralLightOnBackground,
        surface = NeutralLightSurface,
        onSurface = NeutralLightOnSurface,
        surfaceVariant = NeutralLightSurfaceVariant,
        onSurfaceVariant = NeutralLightOnSurfaceVariant,
        surfaceContainerLowest = NeutralLightSurfaceContainerLowest,
        surfaceContainerLow = NeutralLightSurfaceContainerLow,
        surfaceContainer = NeutralLightSurfaceContainer,
        surfaceContainerHigh = NeutralLightSurfaceContainerHigh,
        surfaceContainerHighest = NeutralLightSurfaceContainerHighest,
        outline = NeutralLightOutline,
        outlineVariant = NeutralLightOutlineVariant,
        error = OverdueAccentLight,
        errorContainer = OverdueContainerLight,
        onErrorContainer = OnOverdueContainerLight
    )
}

private fun buildDarkColorScheme(accent: AccentColor): ColorScheme {
    val palette = accentHexPalette(accent, ThemeSurface.DARK)
    return darkColorScheme(
        primary = Color(palette.primary),
        onPrimary = Color(palette.onPrimary),
        primaryContainer = Color(palette.primaryContainer),
        onPrimaryContainer = Color(palette.onPrimaryContainer),
        secondary = Color(palette.secondary),
        onSecondary = Color(palette.onSecondary),
        secondaryContainer = Color(palette.secondaryContainer),
        onSecondaryContainer = Color(palette.onSecondaryContainer),
        tertiary = Color(palette.tertiary),
        onTertiary = Color(palette.onTertiary),
        background = NeutralDarkBackground,
        onBackground = NeutralDarkOnBackground,
        surface = NeutralDarkSurface,
        onSurface = NeutralDarkOnSurface,
        surfaceVariant = NeutralDarkSurfaceVariant,
        onSurfaceVariant = NeutralDarkOnSurfaceVariant,
        surfaceContainerLowest = NeutralDarkSurfaceContainerLowest,
        surfaceContainerLow = NeutralDarkSurfaceContainerLow,
        surfaceContainer = NeutralDarkSurfaceContainer,
        surfaceContainerHigh = NeutralDarkSurfaceContainerHigh,
        surfaceContainerHighest = NeutralDarkSurfaceContainerHighest,
        outline = NeutralDarkOutline,
        outlineVariant = NeutralDarkOutlineVariant,
        error = OverdueAccentDark,
        errorContainer = OverdueContainerDark,
        onErrorContainer = OnOverdueContainerDark
    )
}

private fun buildAmoledColorScheme(accent: AccentColor): ColorScheme {
    val palette = accentHexPalette(accent, ThemeSurface.AMOLED)
    return darkColorScheme(
        primary = Color(palette.primary),
        onPrimary = Color(palette.onPrimary),
        primaryContainer = Color(palette.primaryContainer),
        onPrimaryContainer = Color(palette.onPrimaryContainer),
        secondary = Color(palette.secondary),
        onSecondary = Color(palette.onSecondary),
        secondaryContainer = Color(palette.secondaryContainer),
        onSecondaryContainer = Color(palette.onSecondaryContainer),
        tertiary = Color(palette.tertiary),
        onTertiary = Color(palette.onTertiary),
        background = NeutralAmoledBackground,
        onBackground = NeutralAmoledOnBackground,
        surface = NeutralAmoledSurface,
        onSurface = NeutralAmoledOnSurface,
        surfaceVariant = NeutralAmoledSurfaceVariant,
        onSurfaceVariant = NeutralAmoledOnSurfaceVariant,
        surfaceContainerLowest = NeutralAmoledSurfaceContainerLowest,
        surfaceContainerLow = NeutralAmoledSurfaceContainerLow,
        surfaceContainer = NeutralAmoledSurfaceContainer,
        surfaceContainerHigh = NeutralAmoledSurfaceContainerHigh,
        surfaceContainerHighest = NeutralAmoledSurfaceContainerHighest,
        outline = NeutralAmoledOutline,
        outlineVariant = NeutralAmoledOutlineVariant,
        error = OverdueAccentDark,
        errorContainer = OverdueContainerDark,
        onErrorContainer = OnOverdueContainerDark
    )
}

private fun ColorScheme.withStyleABSurfaces(isDark: Boolean, isAmoled: Boolean): ColorScheme = when {
    isAmoled -> copy(
        background = NeutralAmoledBackground,
        onBackground = NeutralAmoledOnBackground,
        surface = NeutralAmoledSurface,
        onSurface = NeutralAmoledOnSurface,
        surfaceVariant = NeutralAmoledSurfaceVariant,
        onSurfaceVariant = NeutralAmoledOnSurfaceVariant,
        surfaceContainerLowest = NeutralAmoledSurfaceContainerLowest,
        surfaceContainerLow = NeutralAmoledSurfaceContainerLow,
        surfaceContainer = NeutralAmoledSurfaceContainer,
        surfaceContainerHigh = NeutralAmoledSurfaceContainerHigh,
        surfaceContainerHighest = NeutralAmoledSurfaceContainerHighest,
        outline = NeutralAmoledOutline,
        outlineVariant = NeutralAmoledOutlineVariant,
        error = OverdueAccentDark,
        errorContainer = OverdueContainerDark,
        onErrorContainer = OnOverdueContainerDark
    )
    isDark -> copy(
        background = NeutralDarkBackground,
        onBackground = NeutralDarkOnBackground,
        surface = NeutralDarkSurface,
        onSurface = NeutralDarkOnSurface,
        surfaceVariant = NeutralDarkSurfaceVariant,
        onSurfaceVariant = NeutralDarkOnSurfaceVariant,
        surfaceContainerLowest = NeutralDarkSurfaceContainerLowest,
        surfaceContainerLow = NeutralDarkSurfaceContainerLow,
        surfaceContainer = NeutralDarkSurfaceContainer,
        surfaceContainerHigh = NeutralDarkSurfaceContainerHigh,
        surfaceContainerHighest = NeutralDarkSurfaceContainerHighest,
        outline = NeutralDarkOutline,
        outlineVariant = NeutralDarkOutlineVariant,
        error = OverdueAccentDark,
        errorContainer = OverdueContainerDark,
        onErrorContainer = OnOverdueContainerDark
    )
    else -> copy(
        background = NeutralLightBackground,
        onBackground = NeutralLightOnBackground,
        surface = NeutralLightSurface,
        onSurface = NeutralLightOnSurface,
        surfaceVariant = NeutralLightSurfaceVariant,
        onSurfaceVariant = NeutralLightOnSurfaceVariant,
        surfaceContainerLowest = NeutralLightSurfaceContainerLowest,
        surfaceContainerLow = NeutralLightSurfaceContainerLow,
        surfaceContainer = NeutralLightSurfaceContainer,
        surfaceContainerHigh = NeutralLightSurfaceContainerHigh,
        surfaceContainerHighest = NeutralLightSurfaceContainerHighest,
        outline = NeutralLightOutline,
        outlineVariant = NeutralLightOutlineVariant,
        error = OverdueAccentLight,
        errorContainer = OverdueContainerLight,
        onErrorContainer = OnOverdueContainerLight
    )
}

@Composable
fun LentLogTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentColor: AccentColor = AccentColor.BLUE,
    dynamicColor: Boolean = true,
    numberFormatMode: NumberFormatMode = NumberFormatMode.AUTO,
    content: @Composable () -> Unit
) {
    val isAmoled = themeMode == ThemeMode.AMOLED
    val darkTheme = themeMode.isDarkTheme(isSystemInDarkTheme())

    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val dynamicBase = if (darkTheme) {
                dynamicDarkColorScheme(context)
            } else {
                dynamicLightColorScheme(context)
            }
            // Pull only wallpaper accent roles while preserving Style A+B surface contrast & borders.
            dynamicBase.withStyleABSurfaces(isDark = darkTheme, isAmoled = isAmoled)
        }
        isAmoled -> buildAmoledColorScheme(accentColor)
        darkTheme -> buildDarkColorScheme(accentColor)
        else -> buildLightColorScheme(accentColor)
    }

    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors
    val cardBorderColor = when {
        isAmoled -> CardBorderAmoled
        darkTheme -> CardBorderDark
        else -> CardBorderLight
    }

    CompositionLocalProvider(
        LocalSemanticColors provides semanticColors,
        LocalIsDarkTheme provides darkTheme,
        LocalIsAmoledTheme provides isAmoled,
        LocalCardBorderColor provides cardBorderColor,
        LocalNumberFormatMode provides numberFormatMode
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LentLogTypography,
            content = content
        )
    }
}

object LentLogColors {
    val semantic: SemanticColors
        @Composable get() = LocalSemanticColors.current

    val isDark: Boolean
        @Composable get() = LocalIsDarkTheme.current

    val isAmoled: Boolean
        @Composable get() = LocalIsAmoledTheme.current

    val cardBorder: Color
        @Composable get() = LocalCardBorderColor.current

    val numberFormatMode: NumberFormatMode
        @Composable get() = LocalNumberFormatMode.current
}

private const val THEME_SYNC_PREFS = "lentlog_theme_sync"
private const val KEY_LAST_NIGHT_MODE = "last_night_mode"

/**
 * Syncs the Android 12+ application night mode so the splash screen matches the selected in-app
 * theme. Calls [UiModeManager.setApplicationNightMode] only when the desired mode changes.
 */
fun syncNightMode(context: Context, themeMode: ThemeMode) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val nightMode = when (themeMode) {
        ThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
        ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
        ThemeMode.DARK, ThemeMode.AMOLED -> UiModeManager.MODE_NIGHT_YES
    }
    try {
        val prefs = context.getSharedPreferences(THEME_SYNC_PREFS, Context.MODE_PRIVATE)
        val lastApplied = prefs.getInt(KEY_LAST_NIGHT_MODE, UiModeManager.MODE_NIGHT_AUTO)
        if (lastApplied == nightMode) return

        val uiModeManager = context.getSystemService(UiModeManager::class.java) ?: return
        uiModeManager.setApplicationNightMode(nightMode)
        prefs.edit().putInt(KEY_LAST_NIGHT_MODE, nightMode).apply()
    } catch (_: Exception) {
        // Safely ignore OEM/platform restrictions when syncing splash screen night mode.
    }
}
