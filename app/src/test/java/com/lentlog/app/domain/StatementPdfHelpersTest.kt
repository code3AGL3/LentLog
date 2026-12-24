package com.lentlog.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StatementPdfHelpersTest {

    @Test
    fun sanitizePdfFilenameRemovesUnsafeCharsAndHandlesBlank() {
        val date = LocalDate.of(2026, 12, 24)
        assertEquals(
            "LentLog_Mari_Nair_2026-12-24.pdf",
            StatementPdfHelpers.sanitizePdfFilename("  Mari / Nair*  ", date)
        )
        assertEquals(
            "LentLog_Person_2026-12-24.pdf",
            StatementPdfHelpers.sanitizePdfFilename("   ", date)
        )
        assertEquals(
            "LentLog_Aarav_Jr_2026-12-24.pdf",
            StatementPdfHelpers.sanitizePdfFilename("Aarav, Jr.!", date)
        )
    }

    @Test
    fun buildStatementDataMapsTotalsEntriesAndRepaymentsAccurately() {
        val today = LocalDate.of(2026, 12, 24).toEpochDay()
        val dec19 = LoanCalculations.calculateLoanSummary(
            loan = LoanRecord(
                id = 1L,
                personName = "Mari",
                amountMinor = 500000L,
                lentDateEpochDay = LocalDate.of(2026, 12, 19).toEpochDay(),
                dueDateEpochDay = null,
                note = "House rent",
                createdAtEpochMillis = 1_000L
            ),
            repayments = listOf(
                RepaymentRecord(
                    id = 10L,
                    loanId = 1L,
                    amountMinor = 500000L,
                    dateEpochDay = LocalDate.of(2026, 12, 20).toEpochDay(),
                    note = "UPI",
                    createdAtEpochMillis = 3_000L
                )
            ),
            todayEpochDay = today
        )
        val dec21 = LoanCalculations.calculateLoanSummary(
            loan = LoanRecord(
                id = 2L,
                personName = "Mari",
                amountMinor = 130000L,
                lentDateEpochDay = LocalDate.of(2026, 12, 21).toEpochDay(),
                dueDateEpochDay = LocalDate.of(2026, 12, 22).toEpochDay(),
                note = "",
                createdAtEpochMillis = 2_000L
            ),
            repayments = emptyList(),
            todayEpochDay = today
        )

        val person = LoanCalculations.groupByPerson(listOf(dec19, dec21)).single()
        val data = StatementPdfHelpers.buildStatementData(
            person = person,
            currencySymbol = "₹",
            currentYear = 2026,
            generatedDateLabel = "24 Dec 2026, 8:00 AM"
        )

        assertEquals("Mari", data.personName)
        assertEquals(630000L, data.totalLentMinor)
        assertEquals(500000L, data.totalReturnedMinor)
        assertEquals(130000L, data.remainingMinor)
        assertEquals(LoanStatus.OVERDUE, data.status)
        assertEquals(2, data.entries.size)
        assertEquals("—", data.entries[1].remark)
        assertEquals("22 Dec", data.entries[1].dueLabel)
        assertEquals(1, data.repayments.size)
        assertEquals("UPI", data.repayments[0].note)
    }

    @Test
    fun assignItemsToPagesSplitsAcrossMultiplePagesCleanly() {
        val heights = listOf(40f, 40f, 40f, 40f, 50f, 50f)
        val pages = StatementPdfHelpers.assignItemsToPages(
            itemHeights = heights,
            firstPageAvailableHeight = 100f,
            continuationPageAvailableHeight = 95f
        )
        assertEquals(listOf(0, 0, 1, 1, 2, 3), pages)
        assertTrue(StatementPdfHelpers.assignItemsToPages(emptyList(), 100f, 100f).isEmpty())
    }

    @Test
    fun twoWayStatementDataPreservesDirectionsAndNetBalance() {
        val today = LocalDate.of(2026, 12, 24).toEpochDay()
        val lent = LoanCalculations.calculateLoanSummary(
            loan = LoanRecord(
                id = 1L,
                personName = "Alex",
                amountMinor = 200000L,
                lentDateEpochDay = LocalDate.of(2026, 12, 18).toEpochDay(),
                dueDateEpochDay = null,
                note = "Trip",
                createdAtEpochMillis = 1_000L,
                direction = LoanDirection.LENT
            ),
            repayments = listOf(
                RepaymentRecord(
                    id = 11L,
                    loanId = 1L,
                    amountMinor = 50000L,
                    dateEpochDay = LocalDate.of(2026, 12, 19).toEpochDay(),
                    note = "UPI",
                    createdAtEpochMillis = 3_000L
                )
            ),
            todayEpochDay = today
        )
        val borrowed = LoanCalculations.calculateLoanSummary(
            loan = LoanRecord(
                id = 2L,
                personName = "Alex",
                amountMinor = 80000L,
                lentDateEpochDay = LocalDate.of(2026, 12, 20).toEpochDay(),
                dueDateEpochDay = null,
                note = "Dinner",
                createdAtEpochMillis = 2_000L,
                direction = LoanDirection.BORROWED
            ),
            repayments = listOf(
                RepaymentRecord(
                    id = 12L,
                    loanId = 2L,
                    amountMinor = 30000L,
                    dateEpochDay = LocalDate.of(2026, 12, 21).toEpochDay(),
                    note = "Cash",
                    createdAtEpochMillis = 4_000L
                )
            ),
            todayEpochDay = today
        )

        val person = LoanCalculations.groupByPerson(listOf(lent, borrowed)).single()
        val data = StatementPdfHelpers.buildStatementData(
            person = person,
            currencySymbol = "₹",
            currentYear = 2026,
            generatedDateLabel = "24 Dec 2026, 8:00 AM"
        )

        assertTrue(data.hasBothDirections)
        assertEquals(200000L, data.totalLentMinor)
        assertEquals(50000L, data.totalLentReturnedMinor)
        assertEquals(150000L, data.lentRemainingMinor)
        assertEquals(80000L, data.totalBorrowedMinor)
        assertEquals(30000L, data.totalBorrowedPaidMinor)
        assertEquals(50000L, data.borrowedRemainingMinor)
        assertEquals(100000L, data.netRemainingMinor)
        assertEquals(LoanDirection.LENT, data.entries[0].direction)
        assertEquals(LoanDirection.BORROWED, data.entries[1].direction)
        assertEquals(LoanDirection.BORROWED, data.repayments[0].direction)
        assertEquals(LoanDirection.LENT, data.repayments[1].direction)
    }
}
