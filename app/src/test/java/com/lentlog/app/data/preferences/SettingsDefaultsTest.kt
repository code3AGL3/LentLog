package com.lentlog.app.data.preferences

import com.lentlog.app.domain.MoneyUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsDefaultsTest {

    @Test
    fun defaultSettings_requiresSetupAndDefaultsToRupeeAndSystemTheme() {
        val defaults = UserSettings()
        assertFalse(defaults.hasCompletedSetup)
        assertEquals("₹", defaults.currencySymbol)
        assertEquals(ThemeMode.SYSTEM, defaults.themeMode)
        assertTrue(defaults.dynamicColor)
        assertFalse(defaults.remindersEnabled)
        assertTrue(defaults.blurInRecents)
        org.junit.Assert.assertNull(defaults.lastSeenChangelogVersion)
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
}
