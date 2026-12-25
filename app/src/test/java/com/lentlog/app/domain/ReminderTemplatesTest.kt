package com.lentlog.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReminderTemplatesTest {

    private val today = LocalDate.of(2026, 12, 25).toEpochDay()

    @Test
    fun actionButtonLabelMatchesNetBalanceDirection() {
        assertEquals("Send polite reminder", ReminderTemplates.actionButtonLabel(1_000_00L))
        assertEquals("Send balance note", ReminderTemplates.actionButtonLabel(-1_000_00L))
        assertEquals("Send thank-you note", ReminderTemplates.actionButtonLabel(0L))
    }

    private fun entry(
        id: Long,
        name: String = "Aarav",
        amountMinor: Long,
        returnedMinor: Long = 0L,
        dueDay: Long? = null,
        direction: LoanDirection = LoanDirection.LENT
    ): LoanSummary {
        val loan = LoanRecord(
            id = id,
            personName = name,
            amountMinor = amountMinor,
            lentDateEpochDay = today - 10,
            dueDateEpochDay = dueDay,
            note = "",
            direction = direction,
            createdAtEpochMillis = id * 1_000L
        )
        val repayments = if (returnedMinor > 0L) {
            listOf(
                RepaymentRecord(
                    id = id * 10,
                    loanId = id,
                    amountMinor = returnedMinor,
                    dateEpochDay = today - 2,
                    note = "",
                    createdAtEpochMillis = id * 2_000L
                )
            )
        } else {
            emptyList()
        }
        return LoanCalculations.calculateLoanSummary(loan, repayments, today)
    }

    @Test
    fun lentOnlySupportsUpcomingOverdueDueTodayAndNoDueDateAcrossAllTones() {
        val upcoming = LoanCalculations.groupByPerson(listOf(entry(1L, amountMinor = 1500_00L, dueDay = today + 5))).single()
        val overdue = LoanCalculations.groupByPerson(listOf(entry(2L, amountMinor = 2500_00L, dueDay = today - 3))).single()
        val dueToday = LoanCalculations.groupByPerson(listOf(entry(3L, amountMinor = 500_00L, dueDay = today))).single()
        val noDue = LoanCalculations.groupByPerson(listOf(entry(4L, amountMinor = 800_00L, dueDay = null))).single()

        for (tone in ReminderTone.entries) {
            val upText = ReminderTemplates.generate(upcoming, tone, "₹", today, currentYear = 2026)
            assertTrue(upText.contains("Aarav"))
            assertTrue(upText.contains("₹1,500"))
            assertTrue(upText.contains("30 Dec"))

            val overText = ReminderTemplates.generate(overdue, tone, "₹", today, currentYear = 2026)
            assertTrue(overText.contains("₹2,500"))
            assertTrue(overText.contains("22 Dec"))
            assertTrue(
                overText.contains("overdue", ignoreCase = true) || overText.contains("3 days ago", ignoreCase = true)
            )

            val todayText = ReminderTemplates.generate(dueToday, tone, "₹", today, currentYear = 2026)
            assertTrue(todayText.contains("₹500"))
            assertTrue(todayText.contains("today", ignoreCase = true))

            val noDueText = ReminderTemplates.generate(noDue, tone, "₹", today, currentYear = 2026)
            assertTrue(noDueText.contains("₹800"))
            assertFalse(noDueText.contains("due", ignoreCase = true))
        }
    }

    @Test
    fun borrowedOnlyAcknowledgesYouOweAndNeverAsksThemToPay() {
        val borrowed = LoanCalculations.groupByPerson(
            listOf(entry(1L, name = "Mari", amountMinor = 3000_00L, dueDay = today + 4, direction = LoanDirection.BORROWED))
        ).single()

        for (tone in ReminderTone.entries) {
            val msg = ReminderTemplates.generate(borrowed, tone, "₹", today, currentYear = 2026)
            assertTrue(msg.contains("Mari"))
            assertTrue(msg.contains("₹3,000"))
            assertTrue(msg.contains("owe", ignoreCase = true))
            assertTrue(msg.contains("29 Dec"))
            assertFalse(msg.contains("owed to me", ignoreCase = true))
            assertFalse(msg.contains("reminder", ignoreCase = true))
            assertFalse(msg.contains("please let me know", ignoreCase = true))
        }
    }

    @Test
    fun mixedNetHandlesPositiveNegativeAndEvenBalances() {
        val netPositive = LoanCalculations.groupByPerson(
            listOf(
                entry(1L, name = "Sam", amountMinor = 5000_00L, dueDay = today + 7, direction = LoanDirection.LENT),
                entry(2L, name = "Sam", amountMinor = 2000_00L, direction = LoanDirection.BORROWED)
            )
        ).single()
        val posFriendly = ReminderTemplates.generate(netPositive, ReminderTone.FRIENDLY, "₹", today, currentYear = 2026)
        val posFormal = ReminderTemplates.generate(netPositive, ReminderTone.FORMAL, "₹", today, currentYear = 2026)
        assertTrue(posFriendly.contains("₹3,000"))
        assertTrue(posFriendly.contains("Lent ₹5,000, borrowed ₹2,000"))
        assertTrue(posFormal.contains("Breakdown: Lent ₹5,000, borrowed ₹2,000"))

        val netNegative = LoanCalculations.groupByPerson(
            listOf(
                entry(3L, name = "Sam", amountMinor = 1500_00L, direction = LoanDirection.LENT),
                entry(4L, name = "Sam", amountMinor = 4000_00L, dueDay = today + 2, direction = LoanDirection.BORROWED)
            )
        ).single()
        val negFriendly = ReminderTemplates.generate(netNegative, ReminderTone.FRIENDLY, "₹", today, currentYear = 2026)
        assertTrue(negFriendly.contains("I still owe you ₹2,500"))
        assertTrue(negFriendly.contains("Lent ₹1,500, borrowed ₹4,000"))

        val evenBalance = LoanCalculations.groupByPerson(
            listOf(
                entry(5L, name = "Sam", amountMinor = 1000_00L, direction = LoanDirection.LENT),
                entry(6L, name = "Sam", amountMinor = 1000_00L, direction = LoanDirection.BORROWED)
            )
        ).single()
        for (tone in ReminderTone.entries) {
            val evenMsg = ReminderTemplates.generate(evenBalance, tone, "₹", today, currentYear = 2026)
            assertTrue(evenMsg.contains("even", ignoreCase = true))
            assertFalse(evenMsg.contains("reminder", ignoreCase = true))
        }
    }

    @Test
    fun settledBalanceNeverAsksForPaymentAndRespectsNumberFormatMode() {
        val settled = LoanCalculations.groupByPerson(
            listOf(entry(1L, name = "Neha", amountMinor = 1000_00L, returnedMinor = 1000_00L))
        ).single()
        for (tone in ReminderTone.entries) {
            val msg = ReminderTemplates.generate(settled, tone, "₹", today, currentYear = 2026)
            assertTrue(msg.contains("Neha"))
            assertTrue(msg.contains("settled", ignoreCase = true))
            assertFalse(msg.contains("reminder", ignoreCase = true))
            assertFalse(msg.contains("owed to me", ignoreCase = true))
        }

        val large = LoanCalculations.groupByPerson(
            listOf(entry(2L, name = "Rohan", amountMinor = 15_50_000_00L))
        ).single()
        val indianMsg = ReminderTemplates.generate(
            large,
            ReminderTone.SHORT,
            "₹",
            today,
            currentYear = 2026,
            formatMode = NumberFormatMode.INDIAN
        )
        val intlMsg = ReminderTemplates.generate(
            large,
            ReminderTone.SHORT,
            "$",
            today,
            currentYear = 2026,
            formatMode = NumberFormatMode.INTERNATIONAL
        )
        assertTrue(indianMsg.contains("₹15,50,000"))
        assertTrue(intlMsg.contains("$1,550,000"))
    }
}
