package com.lentlog.app.data.backup

import com.lentlog.app.data.local.LoanEntity
import com.lentlog.app.data.local.LoanWithRepayments
import com.lentlog.app.data.local.RepaymentEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BackupSerializerTest {

    private val sampleItems = listOf(
        LoanWithRepayments(
            loan = LoanEntity(
                id = 1L,
                personName = "Aarav, Jr.",
                amountMinor = 1500050L,
                lentDateEpochDay = LocalDate.of(2026, 12, 1).toEpochDay(),
                dueDateEpochDay = LocalDate.of(2026, 12, 20).toEpochDay(),
                note = "Rent \"deposit\"\nsecond line",
                createdAtEpochMillis = 1700000000000L
            ),
            repayments = listOf(
                RepaymentEntity(
                    id = 10L,
                    loanId = 1L,
                    amountMinor = 500025L,
                    dateEpochDay = LocalDate.of(2026, 12, 5).toEpochDay(),
                    note = "UPI, first part",
                    createdAtEpochMillis = 1700000100000L
                )
            )
        )
    )

    @Test
    fun jsonRoundTripPreservesLoansAndRepayments() {
        val json = BackupSerializer.exportToJson(sampleItems, exportedAtEpochMillis = 123456L)
        val parsed = BackupSerializer.parseBackup(json)

        assertTrue(parsed is BackupParseResult.Success)
        val success = parsed as BackupParseResult.Success
        assertEquals(1, success.loanCount)
        assertEquals(1, success.repaymentCount)
        assertEquals("Aarav, Jr.", success.payload.loans.first().personName)
        assertEquals(1500050L, success.payload.loans.first().amountMinor)
        assertEquals(500025L, success.payload.loans.first().repayments.first().amountMinor)
    }

    @Test
    fun csvRoundTripHandlesQuotedCommasAndNewlines() {
        val csv = BackupSerializer.exportToCsv(sampleItems)
        val parsed = BackupSerializer.parseBackup(csv)

        assertTrue(parsed is BackupParseResult.Success)
        val success = parsed as BackupParseResult.Success
        val loan = success.payload.loans.first()
        assertEquals(1, success.loanCount)
        assertEquals(1, success.repaymentCount)
        assertEquals("Aarav, Jr.", loan.personName)
        assertEquals(1500050L, loan.amountMinor)
        assertEquals("Rent \"deposit\"\nsecond line", loan.note)
        assertEquals("UPI, first part", loan.repayments.first().note)
        assertEquals(500025L, loan.repayments.first().amountMinor)
    }

    @Test
    fun invalidBackupReturnsError() {
        assertTrue(BackupSerializer.parseBackup("") is BackupParseResult.Error)
        assertTrue(BackupSerializer.parseBackup("{not valid json") is BackupParseResult.Error)
        assertTrue(BackupSerializer.parseBackup("foo,bar\n1,2") is BackupParseResult.Error)
    }
}
