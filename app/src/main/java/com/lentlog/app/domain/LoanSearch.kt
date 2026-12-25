package com.lentlog.app.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

enum class SearchMatchKind {
    NONE,
    NAME,
    REMARK,
    AMOUNT
}

data class SearchMatchResult(
    val kind: SearchMatchKind,
    val hintText: String? = null
)

/**
 * Pure Kotlin search matcher supporting person name, loan remarks, and currency-agnostic amounts.
 * Decimal matching uses [BigDecimal] / integer minor units to avoid floating-point rounding bugs.
 */
object LoanSearch {
    private val currencyTokensRegex = Regex("(?i)(a\\$|c\\$|[₹$€£¥,])")
    private val whitespaceRegex = Regex("\\s+")
    private val numericPattern = Regex("^\\d+(\\.\\d{0,2})?$")

    /**
     * Strips currency symbols, commas, and whitespace and returns a numeric query string
     * only if the input represents a valid number containing at least one digit.
     */
    fun normalizeNumericQuery(rawQuery: String): String? {
        val cleaned = rawQuery
            .replace(currencyTokensRegex, "")
            .replace(whitespaceRegex, "")
            .trim()
        if (cleaned.isEmpty() || cleaned.none { it.isDigit() }) return null
        if (!numericPattern.matches(cleaned)) return null
        return cleaned.removeSuffix(".")
    }

    /**
     * Matches [person] against [rawQuery], inspecting [visibleEntries] (aligned with active
     * status/direction filters) for remarks and individual loan amounts.
     *
     * Returns `null` when the person does not match.
     * When matched by name (or when query is blank), [SearchMatchResult.hintText] is `null`.
     */
    fun matchPerson(
        person: PersonSummary,
        visibleEntries: List<LoanSummary>,
        rawQuery: String,
        currencySymbol: String,
        formatMode: NumberFormatMode = NumberFormatMode.AUTO
    ): SearchMatchResult? {
        val normalizedTextQuery = LoanCalculations.normalizePersonKey(rawQuery)
        if (normalizedTextQuery.isEmpty()) {
            return SearchMatchResult(SearchMatchKind.NONE, hintText = null)
        }

        // 1. Person name match (no hint needed)
        if (person.personKey.contains(normalizedTextQuery)) {
            return SearchMatchResult(SearchMatchKind.NAME, hintText = null)
        }

        // 2. Remark match within visible entries
        val matchingRemark = visibleEntries
            .asSequence()
            .map { it.loan.note.trim() }
            .firstOrNull { remark ->
                remark.isNotEmpty() && remark.lowercase(Locale.ROOT).contains(normalizedTextQuery)
            }
        if (matchingRemark != null) {
            return SearchMatchResult(
                kind = SearchMatchKind.REMARK,
                hintText = "Matched remark: \"$matchingRemark\""
            )
        }

        // 3. Amount match (only when query cleanly normalizes to digits/decimal)
        val numericQuery = normalizeNumericQuery(rawQuery) ?: return null
        val matchedMinor = findMatchingAmountMinor(person, visibleEntries, numericQuery) ?: return null
        val formatted = MoneyUtils.formatCurrency(matchedMinor, currencySymbol, formatMode = formatMode)
        return SearchMatchResult(
            kind = SearchMatchKind.AMOUNT,
            hintText = "Matched amount: $formatted"
        )
    }

    private fun findMatchingAmountMinor(
        person: PersonSummary,
        visibleEntries: List<LoanSummary>,
        numericQuery: String
    ): Long? {
        val queryBd = runCatching { BigDecimal(numericQuery) }.getOrNull() ?: return null

        val candidates = buildList {
            // Prioritize exact individual entry amounts & remaining balances first so hints are specific.
            for (entry in visibleEntries) {
                add(entry.remainingMinor)
                add(entry.loan.amountMinor)
            }
            add(kotlin.math.abs(person.netRemainingMinor))
            add(person.totalLentMinor)
            add(person.totalBorrowedMinor)
            add(person.totalReturnedMinor)
            add(person.lentRemainingMinor)
            add(person.borrowedRemainingMinor)
        }.distinct()

        // Prefer exact numeric equality first (e.g., searching "500" highlights ₹500 over ₹1,500).
        candidates.firstOrNull { minor ->
            val bd = minorToBigDecimal(minor)
            bd.compareTo(queryBd) == 0
        }?.let { return it }

        // Fall back to substring / decimal prefix match against plain ungrouped representations.
        val hasDecimal = numericQuery.contains('.')
        return candidates.firstOrNull { minor ->
            if (minor == 0L && queryBd.compareTo(BigDecimal.ZERO) != 0) return@firstOrNull false
            val plainTrimmed = MoneyUtils.minorToPlainInput(minor)
            val plainFixed = minorToBigDecimal(minor).toPlainString()
            if (hasDecimal) {
                plainFixed.startsWith(numericQuery) || plainFixed.contains(numericQuery)
            } else {
                plainTrimmed.contains(numericQuery)
            }
        }
    }

    private fun minorToBigDecimal(minor: Long): BigDecimal {
        return BigDecimal.valueOf(minor).divide(BigDecimal(MoneyUtils.MINOR_FACTOR), 2, RoundingMode.UNNECESSARY)
    }
}
