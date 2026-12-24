package com.lentlog.app.data.backup

import com.lentlog.app.data.local.LoanEntity
import com.lentlog.app.data.local.LoanWithRepayments
import com.lentlog.app.data.local.RepaymentEntity
import com.lentlog.app.domain.LoanDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
                createdAtEpochMillis = 1700000000000L,
                direction = LoanDirection.LENT.storageValue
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
        ),
        LoanWithRepayments(
            loan = LoanEntity(
                id = 2L,
                personName = "Priya",
                amountMinor = 200000L,
                lentDateEpochDay = LocalDate.of(2026, 12, 10).toEpochDay(),
                dueDateEpochDay = null,
                note = "Train ticket",
                createdAtEpochMillis = 1700000200000L,
                direction = LoanDirection.BORROWED.storageValue
            ),
            repayments = emptyList()
        )
    )

    @Test
    fun jsonRoundTripPreservesLentBorrowedAndRepayments() {
        val json = BackupSerializer.exportToJson(sampleItems, exportedAtEpochMillis = 123456L)
        val parsed = BackupSerializer.parseBackup(json)

        assertTrue(parsed is BackupParseResult.Success)
        val success = parsed as BackupParseResult.Success
        assertEquals(BackupFormat.JSON, success.format)
        assertEquals(2, success.effectiveVersion)
        assertFalse(success.isLegacyBackup)
        assertEquals(2, success.peopleCount)
        assertEquals(2, success.loanCount)
        assertEquals(1, success.lentCount)
        assertEquals(1, success.borrowedCount)
        assertEquals(1, success.repaymentCount)
        assertEquals("LENT", success.payload.loans[0].direction)
        assertEquals("BORROWED", success.payload.loans[1].direction)
        assertEquals("Aarav, Jr.", success.payload.loans[0].personName)
        assertEquals(1500050L, success.payload.loans[0].amountMinor)
        assertEquals(500025L, success.payload.loans[0].repayments.first().amountMinor)
    }

    @Test
    fun legacyV1JsonWithoutSchemaVersionOrDirectionDefaultsToLent() {
        val legacyJson = """
            {
              "version": 1,
              "exportedAtEpochMillis": 1700000000000,
              "loans": [
                {
                  "personName": "Mari",
                  "amountMinor": 100000,
                  "lentDateEpochDay": 20809,
                  "note": "Birthday",
                  "createdAtEpochMillis": 1000,
                  "repayments": [
                    {
                      "amountMinor": 40000,
                      "dateEpochDay": 20810,
                      "note": "UPI",
                      "createdAtEpochMillis": 2000
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val parsed = BackupSerializer.parseBackup(legacyJson)
        assertTrue(parsed is BackupParseResult.Success)
        val success = parsed as BackupParseResult.Success
        assertTrue(success.isLegacyBackup)
        assertEquals(1, success.effectiveVersion)
        assertEquals(1, success.lentCount)
        assertEquals(0, success.borrowedCount)
        assertEquals(1, success.repaymentCount)
        assertEquals("LENT", success.payload.loans.single().direction)

        val entities = BackupSerializer.toEntities(success.payload)
        assertEquals("LENT", entities.single().first.direction)
        assertEquals(40000L, entities.single().second.single().amountMinor)
    }

    @Test
    fun jsonWithLowercaseAndBlankDirectionNormalizesCleanlyAndRejectsUnknown() {
        val validJson = """
            {
              "schemaVersion": 2,
              "exportedAtEpochMillis": 1700000000000,
              "loans": [
                { "personName": "A", "amountMinor": 100, "lentDateEpochDay": 20800, "direction": "borrowed" },
                { "personName": "B", "amountMinor": 200, "lentDateEpochDay": 20801, "direction": "   " }
              ]
            }
        """.trimIndent()
        val parsed = BackupSerializer.parseBackup(validJson) as BackupParseResult.Success
        assertEquals("BORROWED", parsed.payload.loans[0].direction)
        assertEquals("LENT", parsed.payload.loans[1].direction)

        val badJson = """
            {
              "schemaVersion": 2,
              "exportedAtEpochMillis": 1700000000000,
              "loans": [
                { "personName": "A", "amountMinor": 100, "lentDateEpochDay": 20800, "direction": "SIDEWAYS" }
              ]
            }
        """.trimIndent()
        assertTrue(BackupSerializer.parseBackup(badJson) is BackupParseResult.Error)
    }

    @Test
    fun csvRoundTripPreservesLentAndBorrowedAndHandlesQuotedCommasAndNewlines() {
        val csv = BackupSerializer.exportToCsv(sampleItems)
        assertTrue(csv.lineSequence().first().endsWith(",direction"))
        assertTrue(csv.contains(",Lent"))
        assertTrue(csv.contains(",Borrowed"))

        val parsed = BackupSerializer.parseBackup(csv)
        assertTrue(parsed is BackupParseResult.Success)
        val success = parsed as BackupParseResult.Success
        assertEquals(BackupFormat.CSV, success.format)
        assertFalse(success.isLegacyBackup)
        assertEquals(1, success.lentCount)
        assertEquals(1, success.borrowedCount)

        val firstLoan = success.payload.loans[0]
        assertEquals("Aarav, Jr.", firstLoan.personName)
        assertEquals(1500050L, firstLoan.amountMinor)
        assertEquals("Rent \"deposit\"\nsecond line", firstLoan.note)
        assertEquals("LENT", firstLoan.direction)
        assertEquals("UPI, first part", firstLoan.repayments.first().note)
        assertEquals(500025L, firstLoan.repayments.first().amountMinor)

        assertEquals("BORROWED", success.payload.loans[1].direction)
    }

    @Test
    fun legacyCsvWithoutDirectionColumnDefaultsToLent() {
        val legacyCsv = """
            record_type,loan_key,person_name,amount,lent_date,due_date,note,created_at_millis
            LOAN,L1,Mari,1500,2026-12-20,2026-12-30,Dinner,1700000000000
            REPAYMENT,L1,Mari,500,2026-12-21,,Cash,1700000100000
        """.trimIndent()

        val parsed = BackupSerializer.parseBackup(legacyCsv)
        assertTrue(parsed is BackupParseResult.Success)
        val success = parsed as BackupParseResult.Success
        assertEquals(BackupFormat.CSV, success.format)
        assertTrue(success.isLegacyBackup)
        assertEquals(1, success.effectiveVersion)
        assertEquals(1, success.lentCount)
        assertEquals(0, success.borrowedCount)
        assertEquals("LENT", success.payload.loans.single().direction)
        assertEquals(50000L, success.payload.loans.single().repayments.single().amountMinor)
    }

    @Test
    fun invalidBackupReturnsErrorWithoutPartialState() {
        assertTrue(BackupSerializer.parseBackup("") is BackupParseResult.Error)
        assertTrue(BackupSerializer.parseBackup("{not valid json") is BackupParseResult.Error)
        assertTrue(BackupSerializer.parseBackup("foo,bar\n1,2") is BackupParseResult.Error)

        val badCsvDirection = """
            record_type,loan_key,person_name,amount,lent_date,due_date,note,created_at_millis,direction
            LOAN,L1,Mari,1500,2026-12-20,,Dinner,1700000000000,UNKNOWN
        """.trimIndent()
        assertTrue(BackupSerializer.parseBackup(badCsvDirection) is BackupParseResult.Error)

        val negativeAmountJson = """
            {
              "schemaVersion": 2,
              "exportedAtEpochMillis": 1700000000000,
              "loans": [
                { "personName": "A", "amountMinor": -500, "lentDateEpochDay": 20800, "direction": "LENT" }
              ]
            }
        """.trimIndent()
        assertTrue(BackupSerializer.parseBackup(negativeAmountJson) is BackupParseResult.Error)
    }
}
