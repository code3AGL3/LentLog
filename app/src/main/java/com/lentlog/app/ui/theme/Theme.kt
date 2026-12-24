package com.lentlog.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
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
import com.lentlog.app.data.preferences.ThemeMode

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

private val LightColorScheme = lightColorScheme(
    primary = NeutralLightPrimary,
    onPrimary = NeutralLightOnPrimary,
    primaryContainer = NeutralLightPrimaryContainer,
    onPrimaryContainer = NeutralLightOnPrimaryContainer,
    secondary = NeutralLightSecondary,
    onSecondary = NeutralLightOnSecondary,
    secondaryContainer = NeutralLightSecondaryContainer,
    onSecondaryContainer = NeutralLightOnSecondaryContainer,
    tertiary = NeutralLightTertiary,
    onTertiary = NeutralLightOnTertiary,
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

private val DarkColorScheme = darkColorScheme(
    primary = NeutralDarkPrimary,
    onPrimary = NeutralDarkOnPrimary,
    primaryContainer = NeutralDarkPrimaryContainer,
    onPrimaryContainer = NeutralDarkOnPrimaryContainer,
    secondary = NeutralDarkSecondary,
    onSecondary = NeutralDarkOnSecondary,
    secondaryContainer = NeutralDarkSecondaryContainer,
    onSecondaryContainer = NeutralDarkOnSecondaryContainer,
    tertiary = NeutralDarkTertiary,
    onTertiary = NeutralDarkOnTertiary,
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

@Composable
fun LentLogTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(
        LocalSemanticColors provides semanticColors,
        LocalIsDarkTheme provides darkTheme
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
}
