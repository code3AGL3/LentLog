package com.lentlog.app.data.preferences

import com.lentlog.app.domain.MoneyUtils
import com.lentlog.app.ui.theme.ThemeSurface
import com.lentlog.app.ui.theme.accentHexPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class SettingsDefaultsTest {

    @Test
    fun defaultSettings_requiresSetupAndDefaultsToRupeeSystemThemeAndBlueAccent() {
        val defaults = UserSettings()
        assertFalse(defaults.hasCompletedSetup)
        assertEquals("₹", defaults.currencySymbol)
        assertEquals(ThemeMode.SYSTEM, defaults.themeMode)
        assertEquals(AccentColor.BLUE, defaults.accentColor)
        assertTrue(defaults.dynamicColor)
        assertFalse(defaults.remindersEnabled)
        assertTrue(defaults.blurInRecents)
        assertNull(defaults.lastSeenChangelogVersion)
    }

    @Test
    fun themeModeAndAccentColor_fromStorageFallsBackSafely() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage(""))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage("SEPIA_UNKNOWN"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromStorage("LIGHT"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromStorage("DARK"))
        assertEquals(ThemeMode.AMOLED, ThemeMode.fromStorage("AMOLED"))

        assertEquals(AccentColor.BLUE, AccentColor.fromStorage(null))
        assertEquals(AccentColor.BLUE, AccentColor.fromStorage("INVALID"))
        AccentColor.entries.forEach { accent ->
            assertEquals(accent, AccentColor.fromStorage(accent.name))
        }
    }

    @Test
    fun themeMode_isDarkThemeTreatsAmoledAsDark() {
        assertFalse(ThemeMode.LIGHT.isDarkTheme(systemDark = false))
        assertFalse(ThemeMode.LIGHT.isDarkTheme(systemDark = true))
        assertTrue(ThemeMode.DARK.isDarkTheme(systemDark = false))
        assertTrue(ThemeMode.DARK.isDarkTheme(systemDark = true))
        assertTrue(ThemeMode.AMOLED.isDarkTheme(systemDark = false))
        assertTrue(ThemeMode.AMOLED.isDarkTheme(systemDark = true))
        assertFalse(ThemeMode.SYSTEM.isDarkTheme(systemDark = false))
        assertTrue(ThemeMode.SYSTEM.isDarkTheme(systemDark = true))
    }

    @Test
    fun accentPalettes_allSevenProduceDistinctAccessibleColorsAcrossAllSurfaces() {
        assertEquals(7, AccentColor.entries.size)
        ThemeSurface.entries.forEach { surface ->
            val primaries = AccentColor.entries.map { accentHexPalette(it, surface).primary }
            assertEquals(
                "Expected distinct primary colors on $surface",
                AccentColor.entries.size,
                primaries.toSet().size
            )
            AccentColor.entries.forEach { accent ->
                val palette = accentHexPalette(accent, surface)
                assertNotEquals(
                    "onPrimary must differ from primary for $accent on $surface",
                    palette.primary,
                    palette.onPrimary
                )
                assertTrue(
                    "Primary/onPrimary contrast < 4.5 for $accent on $surface",
                    contrastRatio(palette.primary, palette.onPrimary) >= 4.5
                )
                assertTrue(
                    "PrimaryContainer/onPrimaryContainer contrast < 4.5 for $accent on $surface",
                    contrastRatio(palette.primaryContainer, palette.onPrimaryContainer) >= 4.5
                )
            }
        }
    }

    @Test
    fun supportedCurrencyOptions_containsAllSevenCurrenciesWithNames() {
        assertEquals(7, SUPPORTED_CURRENCY_OPTIONS.size)
        assertEquals(
            listOf("₹", "$", "€", "£", "¥", "A$", "C$"),
            SUPPORTED_CURRENCIES
        )
        assertTrue(SUPPORTED_CURRENCY_OPTIONS.all { it.name.isNotBlank() })
        assertEquals(
            "₹1,500",
            MoneyUtils.formatCurrency(1500_00L, SUPPORTED_CURRENCY_OPTIONS.first().symbol)
        )
        assertEquals(
            "$1,500",
            MoneyUtils.formatCurrency(1500_00L, "$")
        )
    }

    private fun contrastRatio(argbA: Long, argbB: Long): Double {
        val l1 = relativeLuminance(argbA)
        val l2 = relativeLuminance(argbB)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    private fun relativeLuminance(argb: Long): Double {
        fun channel(shift: Int): Double {
            val srgb = ((argb shr shift) and 0xFFL).toDouble() / 255.0
            return if (srgb <= 0.03928) srgb / 12.92 else ((srgb + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }
}
