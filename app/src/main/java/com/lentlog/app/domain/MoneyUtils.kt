package com.lentlog.app.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

enum class NumberFormatMode(val label: String) {
    AUTO("Auto"),
    INDIAN("Indian"),
    INTERNATIONAL("Intl")
}

/**
 * Safe currency helpers backed by integer minor units (e.g. paise / cents = 1/100 of major unit).
 * Avoids floating-point rounding bugs everywhere in storage, math, and display.
 */
object MoneyUtils {
    const val MINOR_FACTOR: Long = 100L
    private val MINOR_FACTOR_BD = BigDecimal(MINOR_FACTOR)

    /**
     * Parses a user-entered decimal string (e.g. "1250", "1,250.50", "45.5") into minor units.
     * Returns null if blank, invalid, non-positive (when requirePositive is true),
     * has more than 2 decimal places, or overflows [Long].
     */
    fun parseToMinorUnits(rawInput: String, requirePositive: Boolean = true): Long? {
        val cleaned = rawInput.trim()
            .replace(",", "")
            .replace(" ", "")
        if (cleaned.isEmpty()) return null
        if (!cleaned.matches(Regex("^-?\\d+(\\.\\d{1,2})?$"))) return null

        return try {
            val decimal = BigDecimal(cleaned)
            val minor = decimal.multiply(MINOR_FACTOR_BD)
                .setScale(0, RoundingMode.UNNECESSARY)
                .longValueExact()
            if (requirePositive && minor <= 0L) null
            else if (!requirePositive && minor < 0L) null
            else minor
        } catch (_: ArithmeticException) {
            null
        } catch (_: NumberFormatException) {
            null
        }
    }

    /**
     * Converts minor units to a plain editable decimal string without grouping separators.
     * E.g. 125000 -> "1250", 125050 -> "1250.50".
     */
    fun minorToPlainInput(amountMinor: Long): String {
        val bd = BigDecimal.valueOf(amountMinor).divide(MINOR_FACTOR_BD, 2, RoundingMode.UNNECESSARY)
        return if (amountMinor % MINOR_FACTOR == 0L) {
            bd.setScale(0, RoundingMode.UNNECESSARY).toPlainString()
        } else {
            bd.toPlainString()
        }
    }

    /**
     * Formats integer minor units as a display currency string.
     * Uses [formatMode] (default [NumberFormatMode.AUTO]: Indian grouping for ₹, international for others).
     * Hides ".00" decimals for whole amounts to keep the UI calm and scannable.
     */
    fun formatCurrency(
        amountMinor: Long,
        currencySymbol: String,
        alwaysShowDecimals: Boolean = false,
        formatMode: NumberFormatMode = NumberFormatMode.AUTO
    ): String {
        val isNegative = amountMinor < 0L
        val numberPart = formatAmount(
            amountMinor = if (isNegative) {
                if (amountMinor == Long.MIN_VALUE) Long.MAX_VALUE else -amountMinor
            } else {
                amountMinor
            },
            currencySymbol = currencySymbol,
            alwaysShowDecimals = alwaysShowDecimals,
            formatMode = formatMode
        )
        val sign = if (isNegative) "−" else ""
        return "$sign$currencySymbol$numberPart"
    }

    /**
     * Formats integer minor units with digit grouping according to [formatMode]
     * without prepending the currency symbol—useful for compact table columns whose headers
     * already display the symbol.
     */
    fun formatAmount(
        amountMinor: Long,
        currencySymbol: String,
        alwaysShowDecimals: Boolean = false,
        formatMode: NumberFormatMode = NumberFormatMode.AUTO
    ): String {
        val isNegative = amountMinor < 0L
        val absMinor = if (isNegative) {
            if (amountMinor == Long.MIN_VALUE) Long.MAX_VALUE else -amountMinor
        } else {
            amountMinor
        }

        val majorPart = absMinor / MINOR_FACTOR
        val minorPart = absMinor % MINOR_FACTOR

        val useIndian = when (formatMode) {
            NumberFormatMode.AUTO -> currencySymbol == "₹"
            NumberFormatMode.INDIAN -> true
            NumberFormatMode.INTERNATIONAL -> false
        }
        val groupedMajor = if (useIndian) {
            formatIndianGrouping(majorPart)
        } else {
            formatStandardGrouping(majorPart)
        }

        val fraction = if (alwaysShowDecimals || minorPart != 0L) {
            ".${minorPart.toString().padStart(2, '0')}"
        } else {
            ""
        }

        val sign = if (isNegative) "−" else ""
        return "$sign$groupedMajor$fraction"
    }

    private fun formatStandardGrouping(value: Long): String {
        val formatter = DecimalFormat("#,##0", DecimalFormatSymbols(Locale.US))
        return formatter.format(value)
    }

    private fun formatIndianGrouping(value: Long): String {
        val digits = value.toString()
        if (digits.length <= 3) return digits
        val lastThree = digits.takeLast(3)
        val remaining = digits.dropLast(3)
        val sb = StringBuilder()
        var count = 0
        for (i in remaining.length - 1 downTo 0) {
            sb.append(remaining[i])
            count++
            if (count == 2 && i > 0) {
                sb.append(',')
                count = 0
            }
        }
        return "${sb.reverse()},$lastThree"
    }
}
