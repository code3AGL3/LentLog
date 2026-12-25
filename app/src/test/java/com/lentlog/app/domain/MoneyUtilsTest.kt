package com.lentlog.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyUtilsTest {

    @Test
    fun parsesValidAmountsToExactMinorUnits() {
        assertEquals(125000L, MoneyUtils.parseToMinorUnits("1250"))
        assertEquals(125050L, MoneyUtils.parseToMinorUnits("1,250.5"))
        assertEquals(125099L, MoneyUtils.parseToMinorUnits("1250.99"))
        assertEquals(10L, MoneyUtils.parseToMinorUnits("0.1"))
        assertEquals(20L, MoneyUtils.parseToMinorUnits("0.2"))
        // Exact integer arithmetic avoids floating-point drift (0.1 + 0.2 == 0.30)
        val sum = MoneyUtils.parseToMinorUnits("0.1")!! + MoneyUtils.parseToMinorUnits("0.2")!!
        assertEquals(30L, sum)
    }

    @Test
    fun rejectsInvalidOrNonPositiveAmounts() {
        assertNull(MoneyUtils.parseToMinorUnits(""))
        assertNull(MoneyUtils.parseToMinorUnits("   "))
        assertNull(MoneyUtils.parseToMinorUnits("0"))
        assertNull(MoneyUtils.parseToMinorUnits("0.00"))
        assertNull(MoneyUtils.parseToMinorUnits("-50"))
        assertNull(MoneyUtils.parseToMinorUnits("12.345"))
        assertNull(MoneyUtils.parseToMinorUnits("abc"))
    }

    @Test
    fun formatsIndianAndStandardCurrencyGrouping() {
        assertEquals("₹1,25,000", MoneyUtils.formatCurrency(12500000L, "₹"))
        assertEquals("₹12,500.50", MoneyUtils.formatCurrency(1250050L, "₹"))
        assertEquals("₹500", MoneyUtils.formatCurrency(50000L, "₹"))
        assertEquals("$125,000", MoneyUtils.formatCurrency(12500000L, "$"))
        assertEquals("€1,234.05", MoneyUtils.formatCurrency(123405L, "€"))
        assertEquals("£0", MoneyUtils.formatCurrency(0L, "£"))
    }

    @Test
    fun minorToPlainInputDropsTrailingZeroDecimals() {
        assertEquals("1500", MoneyUtils.minorToPlainInput(150000L))
        assertEquals("1500.50", MoneyUtils.minorToPlainInput(150050L))
        assertEquals("0.05", MoneyUtils.minorToPlainInput(5L))
    }

    @Test
    fun formatsAccordingToNumberFormatMode() {
        // AUTO: Indian for ₹, International for all other currencies
        assertEquals("₹1,25,000", MoneyUtils.formatCurrency(125_000_00L, "₹", formatMode = NumberFormatMode.AUTO))
        assertEquals("$125,000", MoneyUtils.formatCurrency(125_000_00L, "$", formatMode = NumberFormatMode.AUTO))

        // INDIAN forces Indian grouping even for non-₹ currencies
        assertEquals("$1,25,000", MoneyUtils.formatCurrency(125_000_00L, "$", formatMode = NumberFormatMode.INDIAN))
        assertEquals("€10,00,000.50", MoneyUtils.formatCurrency(1_000_000_50L, "€", formatMode = NumberFormatMode.INDIAN))

        // INTERNATIONAL forces 3-digit grouping even for ₹
        assertEquals("₹125,000", MoneyUtils.formatCurrency(125_000_00L, "₹", formatMode = NumberFormatMode.INTERNATIONAL))
        assertEquals("₹1,000,000.50", MoneyUtils.formatCurrency(1_000_000_50L, "₹", formatMode = NumberFormatMode.INTERNATIONAL))

        // Negative, zero, and decimal edge cases
        assertEquals("−₹1,25,000", MoneyUtils.formatCurrency(-125_000_00L, "₹", formatMode = NumberFormatMode.INDIAN))
        assertEquals("−₹125,000", MoneyUtils.formatCurrency(-125_000_00L, "₹", formatMode = NumberFormatMode.INTERNATIONAL))
        assertEquals("₹0", MoneyUtils.formatCurrency(0L, "₹", formatMode = NumberFormatMode.INTERNATIONAL))
        assertEquals("1,00,000.50", MoneyUtils.formatAmount(100_000_50L, "$", formatMode = NumberFormatMode.INDIAN))
        assertEquals("100,000.50", MoneyUtils.formatAmount(100_000_50L, "₹", formatMode = NumberFormatMode.INTERNATIONAL))
    }
}
