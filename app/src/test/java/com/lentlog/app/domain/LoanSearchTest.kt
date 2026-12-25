package com.lentlog.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LoanSearchTest {

    private fun buildPerson(
        name: String,
        entries: List<LoanSummary>
    ): PersonSummary {
        return LoanCalculations.groupByPerson(entries).first().also {
            assertEquals(LoanCalculations.normalizePersonKey(name), it.personKey)
        }
    }

    private fun loan(
        id: Long,
        name: String,
        amountMinor: Long,
        note: String = "",
        repaidMinor: Long = 0L,
        direction: LoanDirection = LoanDirection.LENT
    ): LoanSummary {
        val record = LoanRecord(
            id = id,
            personName = name,
            amountMinor = amountMinor,
            lentDateEpochDay = 20_000L + id,
            dueDateEpochDay = null,
            note = note,
            createdAtEpochMillis = id * 1000L,
            direction = direction
        )
        val repayments = if (repaidMinor > 0L) {
            listOf(
                RepaymentRecord(
                    id = id * 10,
                    loanId = id,
                    amountMinor = repaidMinor,
                    dateEpochDay = 20_010L,
                    note = "",
                    createdAtEpochMillis = id * 1000L + 500L
                )
            )
        } else {
            emptyList()
        }
        return LoanCalculations.calculateLoanSummary(record, repayments, todayEpochDay = 20_020L)
    }

    @Test
    fun matchesByNameWithoutShowingHint() {
        val entries = listOf(loan(1, "Mari", 500_00L, note = "For Ravinder"))
        val person = buildPerson("Mari", entries)
        val match = LoanSearch.matchPerson(person, entries, "mari", "₹")
        assertNotNull(match)
        assertEquals(SearchMatchKind.NAME, match!!.kind)
        assertNull(match.hintText)
    }

    @Test
    fun matchesByRemarkCaseInsensitiveWithHint() {
        val entries = listOf(
            loan(1, "Mari", 1000_00L, note = "For Ravinder"),
            loan(2, "Mari", 500_00L, note = "Dinner split")
        )
        val person = buildPerson("Mari", entries)
        val match = LoanSearch.matchPerson(person, entries, "ravinder", "₹")
        assertNotNull(match)
        assertEquals(SearchMatchKind.REMARK, match!!.kind)
        assertEquals("Matched remark: \"For Ravinder\"", match.hintText)
    }

    @Test
    fun matchesByAmountWithCurrencySymbolsCommasAndDecimals() {
        val entries = listOf(
            loan(1, "Arjun", 125_000_50L, note = "Laptop"),
            loan(2, "Arjun", 500_00L, note = "Taxi")
        )
        val person = buildPerson("Arjun", entries)

        val rupeeMatch = LoanSearch.matchPerson(person, entries, "₹500", "₹", NumberFormatMode.AUTO)
        assertEquals(SearchMatchKind.AMOUNT, rupeeMatch?.kind)
        assertEquals("Matched amount: ₹500", rupeeMatch?.hintText)

        val indianCommas = LoanSearch.matchPerson(person, entries, "₹1,25,000.50", "₹", NumberFormatMode.INDIAN)
        assertEquals(SearchMatchKind.AMOUNT, indianCommas?.kind)
        assertEquals("Matched amount: ₹1,25,000.50", indianCommas?.hintText)

        val intlCommas = LoanSearch.matchPerson(person, entries, "$125,000.5", "₹", NumberFormatMode.INTERNATIONAL)
        assertEquals(SearchMatchKind.AMOUNT, intlCommas?.kind)
        assertEquals("Matched amount: ₹125,000.50", intlCommas?.hintText)
    }

    @Test
    fun punctuationOnlyAndCurrencyOnlyQueriesDoNotMatchEverything() {
        val entries = listOf(loan(1, "Mari", 500_00L, note = "Birthday"))
        val person = buildPerson("Mari", entries)

        assertNull(LoanSearch.normalizeNumericQuery("₹"))
        assertNull(LoanSearch.normalizeNumericQuery(",."))
        assertNull(LoanSearch.normalizeNumericQuery("A$ , "))
        assertNull(LoanSearch.matchPerson(person, entries, "₹", "₹"))
        assertNull(LoanSearch.matchPerson(person, entries, ",,,", "₹"))
        assertNull(LoanSearch.matchPerson(person, entries, "nonexistent", "₹"))
        assertTrue(LoanSearch.matchPerson(person, entries, "   ", "₹")?.kind == SearchMatchKind.NONE)
    }
}
