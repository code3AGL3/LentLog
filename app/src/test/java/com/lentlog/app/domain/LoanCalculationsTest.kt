package com.lentlog.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LoanCalculationsTest {

    private val today = LocalDate.of(2026, 12, 23).toEpochDay()
    private val dec22 = LocalDate.of(2026, 12, 22).toEpochDay()
    private val dec23 = LocalDate.of(2026, 12, 23).toEpochDay()

    private fun loan(
        id: Long = 1L,
        personName: String = "Aarav",
        amountMinor: Long = 100000L, // ₹1,000.00
        lentDateEpochDay: Long = today - 10,
        dueDateEpochDay: Long? = today + 5,
        note: String = "",
        createdAtEpochMillis: Long = id * 1000L
    ) = LoanRecord(
        id = id,
        personName = personName,
        amountMinor = amountMinor,
        lentDateEpochDay = lentDateEpochDay,
        dueDateEpochDay = dueDateEpochDay,
        note = note,
        createdAtEpochMillis = createdAtEpochMillis
    )

    private fun repayment(
        id: Long,
        loanId: Long = 1L,
        amountMinor: Long,
        dateEpochDay: Long = today - 1,
        note: String = ""
    ) = RepaymentRecord(
        id = id,
        loanId = loanId,
        amountMinor = amountMinor,
        dateEpochDay = dateEpochDay,
        note = note,
        createdAtEpochMillis = id * 1000L
    )

    @Test
    fun partialRepaymentsComputeExactRemainingBalanceAndProgress() {
        val summary = LoanCalculations.calculateLoanSummary(
            loan = loan(amountMinor = 100000L),
            repayments = listOf(
                repayment(id = 1L, amountMinor = 25050L, dateEpochDay = today - 4),
                repayment(id = 2L, amountMinor = 14950L, dateEpochDay = today - 2)
            ),
            todayEpochDay = today
        )

        assertEquals(40000L, summary.totalReturnedMinor)
        assertEquals(60000L, summary.remainingMinor)
        assertEquals(LoanStatus.PENDING, summary.status)
        assertTrue(summary.isPartiallyRepaid)
        assertEquals(0.4f, summary.repaymentProgress, 0.0001f)
        // Verify newest-first ordering
        assertEquals(2L, summary.repayments.first().id)
    }

    @Test
    fun overdueStatusCalculationHandlesPastDueTodayFutureAndNoDueDate() {
        assertEquals(
            LoanStatus.OVERDUE,
            LoanCalculations.determineStatus(remainingMinor = 500L, dueDateEpochDay = today - 1, todayEpochDay = today)
        )
        assertEquals(
            LoanStatus.PENDING,
            LoanCalculations.determineStatus(remainingMinor = 500L, dueDateEpochDay = today, todayEpochDay = today)
        )
        assertEquals(
            LoanStatus.PENDING,
            LoanCalculations.determineStatus(remainingMinor = 500L, dueDateEpochDay = today + 1, todayEpochDay = today)
        )
        assertEquals(
            LoanStatus.PENDING,
            LoanCalculations.determineStatus(remainingMinor = 500L, dueDateEpochDay = null, todayEpochDay = today)
        )
    }

    @Test
    fun loanAutomaticallySettlesAtZeroAndRevertsWhenRepaymentDeletedOrEdited() {
        val overdueLoan = loan(amountMinor = 50000L, dueDateEpochDay = today - 3)
        val r1 = repayment(id = 1L, amountMinor = 20000L)
        val r2 = repayment(id = 2L, amountMinor = 30000L)

        // Full repayment -> SETTLED (even though due date is in the past)
        val settledSummary = LoanCalculations.calculateLoanSummary(overdueLoan, listOf(r1, r2), today)
        assertEquals(LoanStatus.SETTLED, settledSummary.status)
        assertEquals(0L, settledSummary.remainingMinor)
        assertEquals(0L, settledSummary.daysOverdue)
        assertFalse(settledSummary.isPartiallyRepaid)

        // Delete r2 -> reverts to OVERDUE since due date passed
        val reopenedOverdue = LoanCalculations.calculateLoanSummary(overdueLoan, listOf(r1), today)
        assertEquals(LoanStatus.OVERDUE, reopenedOverdue.status)
        assertEquals(30000L, reopenedOverdue.remainingMinor)
        assertEquals(3L, reopenedOverdue.daysOverdue)
        assertTrue(reopenedOverdue.isPartiallyRepaid)

        // Edit r2 smaller on a future-due loan -> reverts to PENDING
        val pendingLoan = loan(amountMinor = 50000L, dueDateEpochDay = today + 10)
        val r2Edited = r2.copy(amountMinor = 25000L)
        val reopenedPending = LoanCalculations.calculateLoanSummary(pendingLoan, listOf(r1, r2Edited), today)
        assertEquals(LoanStatus.PENDING, reopenedPending.status)
        assertEquals(5000L, reopenedPending.remainingMinor)
    }

    @Test
    fun maxAllowedRepaymentAccountsForEditingExistingEntry() {
        val existing = listOf(
            repayment(id = 1L, amountMinor = 30000L),
            repayment(id = 2L, amountMinor = 40000L)
        )
        assertEquals(30000L, LoanCalculations.maxAllowedRepaymentMinor(100000L, existing))
        assertEquals(70000L, LoanCalculations.maxAllowedRepaymentMinor(100000L, existing, editingRepaymentId = 2L))
        assertEquals(60000L, LoanCalculations.maxAllowedRepaymentMinor(100000L, existing, editingRepaymentId = 1L))
    }

    @Test
    fun dashboardTotalsAndFilteringPartitionLoansCorrectly() {
        val pending = LoanCalculations.calculateLoanSummary(
            loan(id = 1L, personName = "Ananya", amountMinor = 100000L, dueDateEpochDay = today + 2),
            listOf(repayment(id = 10L, loanId = 1L, amountMinor = 25000L)),
            today
        )
        val overdue = LoanCalculations.calculateLoanSummary(
            loan(id = 2L, personName = "Vikram", amountMinor = 50000L, dueDateEpochDay = today - 4),
            emptyList(),
            today
        )
        val settled = LoanCalculations.calculateLoanSummary(
            loan(id = 3L, personName = "Ananya", amountMinor = 30000L, dueDateEpochDay = today - 8),
            listOf(repayment(id = 11L, loanId = 3L, amountMinor = 30000L)),
            today
        )

        val all = listOf(pending, overdue, settled)
        val totals = LoanCalculations.calculateDashboardTotals(all)
        assertEquals(125000L, totals.totalPendingMinor)
        assertEquals(55000L, totals.totalReturnedMinor)
        assertEquals(1, totals.pendingCount)
        assertEquals(1, totals.overdueCount)
        assertEquals(1, totals.settledCount)

        assertEquals(listOf(pending), LoanCalculations.filterAndSortLoans(all, LoanStatus.PENDING, "anan"))
        assertEquals(listOf(overdue), LoanCalculations.filterAndSortLoans(all, LoanStatus.OVERDUE, ""))
        assertEquals(listOf(settled), LoanCalculations.filterAndSortLoans(all, LoanStatus.SETTLED, "ananya"))
    }

    @Test
    fun groupByPersonNormalizesCaseAndWhitespaceUsingMostRecentDisplayName() {
        val first = LoanCalculations.calculateLoanSummary(
            loan(id = 1L, personName = "  mari  ", amountMinor = 100000L, lentDateEpochDay = dec22, note = "Sons birthday"),
            emptyList(),
            today
        )
        val second = LoanCalculations.calculateLoanSummary(
            loan(id = 2L, personName = "Mari   Nair", amountMinor = 20000L, lentDateEpochDay = dec22),
            emptyList(),
            today
        )
        val third = LoanCalculations.calculateLoanSummary(
            loan(id = 3L, personName = "Mari ", amountMinor = 50000L, lentDateEpochDay = dec23, note = "More for Sons birthday"),
            emptyList(),
            today
        )

        val people = LoanCalculations.groupByPerson(listOf(third, first, second))
        assertEquals(2, people.size)

        val mari = people.first { it.personKey == "mari" }
        assertEquals("Mari", mari.displayName)
        assertEquals(2, mari.entryCount)
        assertEquals(150000L, mari.totalLentMinor)
        assertEquals(150000L, mari.remainingMinor)
        assertEquals(0L, mari.totalReturnedMinor)
        assertEquals(LoanStatus.PENDING, mari.status)

        val mariNair = people.first { it.personKey == "mari nair" }
        assertEquals("Mari Nair", mariNair.displayName)
    }

    @Test
    fun settlingOnlyDec22EntryKeepsDec23PendingAndDeletingReopensIt() {
        val dec22Loan = loan(
            id = 1L,
            personName = "Mari",
            amountMinor = 100000L,
            lentDateEpochDay = dec22,
            dueDateEpochDay = dec22, // Dec 22 is overdue on Dec 23
            note = "Sons birthday"
        )
        val dec23Loan = loan(
            id = 2L,
            personName = "mari ",
            amountMinor = 50000L,
            lentDateEpochDay = dec23,
            dueDateEpochDay = null,
            note = "More for Sons birthday"
        )
        val settleDec22 = repayment(id = 100L, loanId = 1L, amountMinor = 100000L, dateEpochDay = dec23, note = "UPI")

        val afterPayment = LoanCalculations.groupByPerson(
            listOf(
                LoanCalculations.calculateLoanSummary(dec22Loan, listOf(settleDec22), today),
                LoanCalculations.calculateLoanSummary(dec23Loan, emptyList(), today)
            )
        ).single()

        assertEquals(150000L, afterPayment.totalLentMinor)
        assertEquals(100000L, afterPayment.totalReturnedMinor)
        assertEquals(50000L, afterPayment.remainingMinor)
        assertEquals(1, afterPayment.settledCount)
        assertEquals(1, afterPayment.activeCount)
        assertEquals(0, afterPayment.overdueCount)
        assertEquals(LoanStatus.PENDING, afterPayment.status)
        assertEquals(LoanStatus.SETTLED, afterPayment.entries[0].status)
        assertEquals(LoanStatus.PENDING, afterPayment.entries[1].status)

        // Delete the repayment -> Dec 22 entry reopens as OVERDUE since its due date (Dec 22) passed
        val afterDelete = LoanCalculations.groupByPerson(
            listOf(
                LoanCalculations.calculateLoanSummary(dec22Loan, emptyList(), today),
                LoanCalculations.calculateLoanSummary(dec23Loan, emptyList(), today)
            )
        ).single()

        assertEquals(LoanStatus.OVERDUE, afterDelete.entries[0].status)
        assertEquals(LoanStatus.PENDING, afterDelete.entries[1].status)
        assertEquals(LoanStatus.OVERDUE, afterDelete.status)
        assertEquals(150000L, afterDelete.remainingMinor)
        assertEquals(0L, afterDelete.totalReturnedMinor)
    }

    @Test
    fun allocateOldestFirstSplitsAcrossMultipleUnpaidEntries() {
        val dec22Entry = LoanCalculations.calculateLoanSummary(
            loan(id = 1L, personName = "Mari", amountMinor = 100000L, lentDateEpochDay = dec22),
            emptyList(),
            today
        )
        val dec23Entry = LoanCalculations.calculateLoanSummary(
            loan(id = 2L, personName = "Mari", amountMinor = 50000L, lentDateEpochDay = dec23),
            emptyList(),
            today
        )
        val settledEntry = LoanCalculations.calculateLoanSummary(
            loan(id = 3L, personName = "Mari", amountMinor = 20000L, lentDateEpochDay = dec22 - 2),
            listOf(repayment(id = 50L, loanId = 3L, amountMinor = 20000L)),
            today
        )

        val allocations = LoanCalculations.allocateOldestFirst(
            entries = listOf(dec23Entry, settledEntry, dec22Entry),
            totalAmountMinor = 120000L
        )

        assertEquals(
            listOf(
                RepaymentAllocation(loanId = 1L, amountMinor = 100000L),
                RepaymentAllocation(loanId = 2L, amountMinor = 20000L)
            ),
            allocations
        )
    }

    @Test
    fun peopleFilterCountsAndSearchWorkAcrossPendingOverdueAndSettled() {
        val mariPending = LoanCalculations.calculateLoanSummary(
            loan(id = 1L, personName = "Mari", amountMinor = 50000L, lentDateEpochDay = dec23, dueDateEpochDay = null),
            emptyList(),
            today
        )
        val rohanOverdue = LoanCalculations.calculateLoanSummary(
            loan(id = 2L, personName = "Rohan", amountMinor = 80000L, lentDateEpochDay = today - 15, dueDateEpochDay = today - 2),
            emptyList(),
            today
        )
        val priyaSettled = LoanCalculations.calculateLoanSummary(
            loan(id = 3L, personName = "Priya", amountMinor = 30000L, lentDateEpochDay = today - 5, dueDateEpochDay = null),
            listOf(repayment(id = 9L, loanId = 3L, amountMinor = 30000L)),
            today
        )

        val people = LoanCalculations.groupByPerson(listOf(mariPending, rohanOverdue, priyaSettled))
        val counts = LoanCalculations.calculatePeopleFilterCounts(people)
        assertEquals(2, counts.pendingPeopleCount) // Mari + Rohan both have remaining > 0
        assertEquals(1, counts.overduePeopleCount) // Rohan
        assertEquals(1, counts.settledPeopleCount) // Priya

        val searchMari = LoanCalculations.filterAndSortPeople(people, LoanStatus.PENDING, "  MA ")
        assertEquals(listOf("mari"), searchMari.map { it.personKey })
    }

    @Test
    fun reminderPlannerBuildsDigestOnlyForOverdueAndDueToday() {
        val future = LoanCalculations.calculateLoanSummary(
            loan(id = 1L, personName = "Dev", amountMinor = 40000L, dueDateEpochDay = today + 3),
            emptyList(),
            today
        )
        assertNull(ReminderPlanner.buildDigest(listOf(future), today))

        val dueToday = LoanCalculations.calculateLoanSummary(
            loan(id = 2L, personName = "Meera", amountMinor = 20000L, dueDateEpochDay = today),
            emptyList(),
            today
        )
        val overdue = LoanCalculations.calculateLoanSummary(
            loan(id = 3L, personName = "Kabir", amountMinor = 60000L, dueDateEpochDay = today - 2),
            emptyList(),
            today
        )
        val digest = ReminderPlanner.buildDigest(listOf(future, dueToday, overdue), today)
        assertNotNull(digest)
        assertEquals(1, digest!!.overdueCount)
        assertEquals(1, digest.dueTodayCount)
        assertEquals(80000L, digest.totalActionableMinor)
        assertEquals("Kabir", digest.firstBorrowerName)
    }

    @Test
    fun formatPersonBalanceSummaryListsOnlyUnpaidEntriesAndOmitsCurrentYear() {
        val dec19 = LoanCalculations.calculateLoanSummary(
            loan(
                id = 1L,
                personName = "Mari",
                amountMinor = 500000L,
                lentDateEpochDay = LocalDate.of(2026, 12, 19).toEpochDay(),
                dueDateEpochDay = null,
                note = "House rent"
            ),
            listOf(
                repayment(
                    id = 10L,
                    loanId = 1L,
                    amountMinor = 500000L,
                    dateEpochDay = LocalDate.of(2026, 12, 20).toEpochDay()
                )
            ),
            today
        )
        val dec21 = LoanCalculations.calculateLoanSummary(
            loan(
                id = 2L,
                personName = "Mari",
                amountMinor = 130000L,
                lentDateEpochDay = LocalDate.of(2026, 12, 21).toEpochDay(),
                dueDateEpochDay = null,
                note = ""
            ),
            listOf(
                repayment(
                    id = 11L,
                    loanId = 2L,
                    amountMinor = 100000L,
                    dateEpochDay = LocalDate.of(2026, 12, 22).toEpochDay()
                )
            ),
            today
        )
        val dec23 = LoanCalculations.calculateLoanSummary(
            loan(
                id = 3L,
                personName = "Mari",
                amountMinor = 100000L,
                lentDateEpochDay = LocalDate.of(2026, 12, 23).toEpochDay(),
                dueDateEpochDay = null,
                note = ""
            ),
            emptyList(),
            today
        )

        val mari = LoanCalculations.groupByPerson(listOf(dec19, dec21, dec23)).single()
        val text = LoanCalculations.formatPersonBalanceSummary(mari, "₹", currentYear = 2026)

        val expected = """
            LentLog Summary – Mari
            Lent: ₹7,300 | Paid: ₹6,000 | Balance: ₹1,300
            Pending entries:
            • 21 Dec: ₹1,300 (Paid ₹1,000, Bal ₹300)
            • 23 Dec: ₹1,000 (Bal ₹1,000)
        """.trimIndent()
        assertEquals(expected, text)
    }

    @Test
    fun formatPersonBalanceSummaryMarksOverdueDueDateAndRemark() {
        val pastYearLoan = LoanCalculations.calculateLoanSummary(
            loan(
                id = 1L,
                personName = "Mari",
                amountMinor = 200000L,
                lentDateEpochDay = LocalDate.of(2025, 11, 10).toEpochDay(),
                dueDateEpochDay = LocalDate.of(2026, 12, 20).toEpochDay(),
                note = "Bike repair"
            ),
            emptyList(),
            today
        )

        val mari = LoanCalculations.groupByPerson(listOf(pastYearLoan)).single()
        val text = LoanCalculations.formatPersonBalanceSummary(mari, "₹", currentYear = 2026)

        val expected = """
            LentLog Summary – Mari
            Lent: ₹2,000 | Paid: ₹0 | Balance: ₹2,000
            Pending entries:
            • 10 Nov 2025: ₹2,000 (Bal ₹2,000) (Overdue) · Due 20 Dec – Bike repair
        """.trimIndent()
        assertEquals(expected, text)
    }

    @Test
    fun formatPersonBalanceSummaryShowsNilWhenFullySettled() {
        val dec19 = LoanCalculations.calculateLoanSummary(
            loan(
                id = 1L,
                personName = "Mari",
                amountMinor = 500000L,
                lentDateEpochDay = LocalDate.of(2026, 12, 19).toEpochDay(),
                dueDateEpochDay = null
            ),
            listOf(repayment(id = 10L, loanId = 1L, amountMinor = 500000L)),
            today
        )
        val dec21 = LoanCalculations.calculateLoanSummary(
            loan(
                id = 2L,
                personName = "Mari",
                amountMinor = 230000L,
                lentDateEpochDay = LocalDate.of(2026, 12, 21).toEpochDay(),
                dueDateEpochDay = null
            ),
            listOf(repayment(id = 11L, loanId = 2L, amountMinor = 230000L)),
            today
        )

        val mari = LoanCalculations.groupByPerson(listOf(dec19, dec21)).single()
        val text = LoanCalculations.formatPersonBalanceSummary(mari, "₹", currentYear = 2026)

        val expected = """
            LentLog Summary – Mari
            Lent: ₹7,300 | Paid: ₹7,300 | Balance: NIL
            All entries are settled.
        """.trimIndent()
        assertEquals(expected, text)
    }

    @Test
    fun twoWayMixedPersonComputesNetBalanceAndScopesOverdueAndFilters() {
        val lentEntry = LoanCalculations.calculateLoanSummary(
            loan(
                id = 1L,
                personName = "Mari",
                amountMinor = 300000L, // ₹3,000
                lentDateEpochDay = dec22,
                dueDateEpochDay = dec22, // overdue
                note = "Rent"
            ).copy(direction = LoanDirection.LENT),
            listOf(repayment(id = 10L, loanId = 1L, amountMinor = 100000L)), // ₹2,000 left owed to me
            today
        )
        val borrowedEntry = LoanCalculations.calculateLoanSummary(
            loan(
                id = 2L,
                personName = "mari ",
                amountMinor = 250000L, // ₹2,500
                lentDateEpochDay = dec23,
                dueDateEpochDay = today + 5, // pending
                note = "Tickets"
            ).copy(direction = LoanDirection.BORROWED),
            listOf(repayment(id = 11L, loanId = 2L, amountMinor = 100000L)), // ₹1,500 left I owe
            today
        )

        val person = LoanCalculations.groupByPerson(listOf(lentEntry, borrowedEntry)).single()
        assertTrue(person.hasBothDirections)
        assertEquals(200000L, person.lentRemainingMinor)
        assertEquals(150000L, person.borrowedRemainingMinor)
        assertEquals(50000L, person.netRemainingMinor) // owed ₹500 net
        assertEquals(1, person.lentOverdueCount)
        assertEquals(0, person.borrowedOverdueCount)
        assertEquals(LoanStatus.OVERDUE, person.status)

        val totals = LoanCalculations.calculateDashboardTotals(listOf(lentEntry, borrowedEntry))
        assertEquals(200000L, totals.toReceiveMinor)
        assertEquals(150000L, totals.toPayMinor)
        assertEquals(50000L, totals.netBalanceMinor)
        assertEquals(1, totals.overdueCount)

        // Direction-scoped filter: Mari is overdue on I Lent, NOT on I Borrowed
        assertEquals(
            listOf("mari"),
            LoanCalculations.filterAndSortPeople(listOf(person), LoanStatus.OVERDUE, "", PersonDirectionFilter.LENT).map { it.personKey }
        )
        assertTrue(
            LoanCalculations.filterAndSortPeople(listOf(person), LoanStatus.OVERDUE, "", PersonDirectionFilter.BORROWED).isEmpty()
        )
        assertEquals(
            listOf("mari"),
            LoanCalculations.filterAndSortPeople(listOf(person), LoanStatus.PENDING, "", PersonDirectionFilter.BORROWED).map { it.personKey }
        )
    }

    @Test
    fun directionScopedAutoSplitNeverBleedsAcrossLentAndBorrowed() {
        val lentOldest = LoanCalculations.calculateLoanSummary(
            loan(id = 1L, personName = "Mari", amountMinor = 100000L, lentDateEpochDay = dec22 - 5)
                .copy(direction = LoanDirection.LENT),
            emptyList(),
            today
        )
        val borrowedOldest = LoanCalculations.calculateLoanSummary(
            loan(id = 2L, personName = "Mari", amountMinor = 60000L, lentDateEpochDay = dec22)
                .copy(direction = LoanDirection.BORROWED),
            emptyList(),
            today
        )
        val borrowedNewer = LoanCalculations.calculateLoanSummary(
            loan(id = 3L, personName = "Mari", amountMinor = 80000L, lentDateEpochDay = dec23)
                .copy(direction = LoanDirection.BORROWED),
            emptyList(),
            today
        )

        val borrowedSplit = LoanCalculations.allocateOldestFirst(
            entries = listOf(lentOldest, borrowedNewer, borrowedOldest),
            totalAmountMinor = 100000L,
            direction = LoanDirection.BORROWED
        )
        assertEquals(
            listOf(
                RepaymentAllocation(loanId = 2L, amountMinor = 60000L),
                RepaymentAllocation(loanId = 3L, amountMinor = 40000L)
            ),
            borrowedSplit
        )

        val lentSplit = LoanCalculations.allocateOldestFirst(
            entries = listOf(lentOldest, borrowedNewer, borrowedOldest),
            totalAmountMinor = 50000L,
            direction = LoanDirection.LENT
        )
        assertEquals(
            listOf(RepaymentAllocation(loanId = 1L, amountMinor = 50000L)),
            lentSplit
        )
    }

    @Test
    fun mixedShareSummaryAndBorrowedReminderDigestFormatProperly() {
        val lentEntry = LoanCalculations.calculateLoanSummary(
            loan(id = 1L, personName = "Mari", amountMinor = 200000L, lentDateEpochDay = dec22, dueDateEpochDay = null)
                .copy(direction = LoanDirection.LENT),
            emptyList(),
            today
        )
        val borrowedEntry = LoanCalculations.calculateLoanSummary(
            loan(id = 2L, personName = "Mari", amountMinor = 120000L, lentDateEpochDay = dec23, dueDateEpochDay = today)
                .copy(direction = LoanDirection.BORROWED),
            emptyList(),
            today
        )

        val mari = LoanCalculations.groupByPerson(listOf(lentEntry, borrowedEntry)).single()
        val summary = LoanCalculations.formatPersonBalanceSummary(mari, "₹", currentYear = 2026)
        assertTrue(summary.contains("Owed to you: ₹2,000 | You owe: ₹1,200"))
        assertTrue(summary.contains("Net balance: ₹800 (Owed to you)"))
        assertTrue(summary.contains("Owed to you (I Lent):"))
        assertTrue(summary.contains("You owe (I Borrowed):"))

        val digest = ReminderPlanner.buildDigest(listOf(lentEntry, borrowedEntry), today)
        assertNotNull(digest)
        assertEquals(0L, digest!!.lentActionableMinor)
        assertEquals(120000L, digest.borrowedActionableMinor)
        assertEquals(LoanDirection.BORROWED, digest.firstDirection)
    }

    @Test
    fun equalLentAndBorrowedStaysPendingWithZeroNet() {
        val lentEntry = LoanCalculations.calculateLoanSummary(
            loan(id = 1L, personName = "Sam", amountMinor = 100000L, lentDateEpochDay = dec22, dueDateEpochDay = null)
                .copy(direction = LoanDirection.LENT),
            emptyList(),
            today
        )
        val borrowedEntry = LoanCalculations.calculateLoanSummary(
            loan(id = 2L, personName = "Sam", amountMinor = 100000L, lentDateEpochDay = dec23, dueDateEpochDay = null)
                .copy(direction = LoanDirection.BORROWED),
            emptyList(),
            today
        )
        val sam = LoanCalculations.groupByPerson(listOf(lentEntry, borrowedEntry)).single()
        assertEquals(0L, sam.netRemainingMinor)
        assertTrue(sam.hasAnyUnpaid)
        assertEquals(LoanStatus.PENDING, sam.status)
    }

    @Test
    fun calculateLedgerFooterSummarySeparatesMixedDirectionsAndNeverSumsGross() {
        val lentEntry = LoanCalculations.calculateLoanSummary(
            loan(
                id = 1L,
                personName = "Mari",
                amountMinor = 15_50_000_00L, // ₹15,50,000
                lentDateEpochDay = dec22,
                dueDateEpochDay = dec22 // overdue
            ).copy(direction = LoanDirection.LENT),
            listOf(repayment(id = 10L, loanId = 1L, amountMinor = 27_500_00L)), // ₹27,500 received
            today
        )
        val borrowedEntry = LoanCalculations.calculateLoanSummary(
            loan(
                id = 2L,
                personName = "Mari",
                amountMinor = 25_000_00L, // ₹25,000
                lentDateEpochDay = dec23,
                dueDateEpochDay = today + 10
            ).copy(direction = LoanDirection.BORROWED),
            emptyList(), // ₹0 paid back
            today
        )

        val allSummary = LoanCalculations.calculateLedgerFooterSummary(
            entries = listOf(lentEntry, borrowedEntry),
            directionFilter = PersonDirectionFilter.ALL
        )
        assertTrue(allSummary is LedgerFooterSummary.Mixed)
        val mixed = allSummary as LedgerFooterSummary.Mixed
        assertEquals(15_50_000_00L, mixed.lentTotalMinor)
        assertEquals(27_500_00L, mixed.lentReceivedMinor)
        assertEquals(15_22_500_00L, mixed.lentRemainingMinor)
        assertEquals(25_000_00L, mixed.borrowedTotalMinor)
        assertEquals(0L, mixed.borrowedPaidBackMinor)
        assertEquals(25_000_00L, mixed.borrowedRemainingMinor)
        assertEquals(14_97_500_00L, mixed.netRemainingMinor)
        assertEquals(LoanStatus.OVERDUE, mixed.status)

        val lentOnlySummary = LoanCalculations.calculateLedgerFooterSummary(
            entries = listOf(lentEntry),
            directionFilter = PersonDirectionFilter.LENT
        )
        assertTrue(lentOnlySummary is LedgerFooterSummary.SingleDirection)
        val lentSingle = lentOnlySummary as LedgerFooterSummary.SingleDirection
        assertEquals(LoanDirection.LENT, lentSingle.direction)
        assertEquals(15_50_000_00L, lentSingle.totalMinor)
        assertEquals(27_500_00L, lentSingle.paidMinor)
        assertEquals(15_22_500_00L, lentSingle.remainingMinor)
        assertEquals(LoanStatus.OVERDUE, lentSingle.status)

        val borrowedOnlySummary = LoanCalculations.calculateLedgerFooterSummary(
            entries = listOf(borrowedEntry),
            directionFilter = PersonDirectionFilter.BORROWED
        )
        assertTrue(borrowedOnlySummary is LedgerFooterSummary.SingleDirection)
        val borrowedSingle = borrowedOnlySummary as LedgerFooterSummary.SingleDirection
        assertEquals(LoanDirection.BORROWED, borrowedSingle.direction)
        assertEquals(25_000_00L, borrowedSingle.totalMinor)
        assertEquals(0L, borrowedSingle.paidMinor)
        assertEquals(25_000_00L, borrowedSingle.remainingMinor)
        assertEquals(LoanStatus.PENDING, borrowedSingle.status)
    }

    @Test
    fun calculateLedgerFooterSummaryHandlesSettledAndEvenMixedBalances() {
        val settledLent = LoanCalculations.calculateLoanSummary(
            loan(id = 1L, personName = "Asha", amountMinor = 50000L, lentDateEpochDay = dec22)
                .copy(direction = LoanDirection.LENT),
            listOf(repayment(id = 10L, loanId = 1L, amountMinor = 50000L)),
            today
        )
        val singleSettled = LoanCalculations.calculateLedgerFooterSummary(
            entries = listOf(settledLent),
            directionFilter = PersonDirectionFilter.ALL
        ) as LedgerFooterSummary.SingleDirection
        assertEquals(LoanDirection.LENT, singleSettled.direction)
        assertEquals(0L, singleSettled.remainingMinor)
        assertEquals(LoanStatus.SETTLED, singleSettled.status)

        val evenLent = LoanCalculations.calculateLoanSummary(
            loan(id = 2L, personName = "Sam", amountMinor = 100000L, lentDateEpochDay = dec22, dueDateEpochDay = null)
                .copy(direction = LoanDirection.LENT),
            emptyList(),
            today
        )
        val evenBorrowed = LoanCalculations.calculateLoanSummary(
            loan(id = 3L, personName = "Sam", amountMinor = 100000L, lentDateEpochDay = dec23, dueDateEpochDay = null)
                .copy(direction = LoanDirection.BORROWED),
            emptyList(),
            today
        )
        val mixedEven = LoanCalculations.calculateLedgerFooterSummary(
            entries = listOf(evenLent, evenBorrowed),
            directionFilter = PersonDirectionFilter.ALL
        ) as LedgerFooterSummary.Mixed
        assertEquals(0L, mixedEven.netRemainingMinor)
        assertEquals(LoanStatus.PENDING, mixedEven.status)

        val settledBorrowed = LoanCalculations.calculateLoanSummary(
            loan(id = 4L, personName = "Sam", amountMinor = 100000L, lentDateEpochDay = dec23, dueDateEpochDay = null)
                .copy(direction = LoanDirection.BORROWED),
            listOf(repayment(id = 11L, loanId = 4L, amountMinor = 100000L)),
            today
        )
        val mixedSettled = LoanCalculations.calculateLedgerFooterSummary(
            entries = listOf(settledLent, settledBorrowed),
            directionFilter = PersonDirectionFilter.ALL
        ) as LedgerFooterSummary.Mixed
        assertEquals(0L, mixedSettled.netRemainingMinor)
        assertEquals(LoanStatus.SETTLED, mixedSettled.status)
    }
}
