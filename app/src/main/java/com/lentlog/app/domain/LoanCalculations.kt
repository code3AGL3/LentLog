package com.lentlog.app.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

enum class LoanStatus {
    PENDING,
    OVERDUE,
    SETTLED
}

data class LoanRecord(
    val id: Long,
    val personName: String,
    val amountMinor: Long,
    val lentDateEpochDay: Long,
    val dueDateEpochDay: Long?,
    val note: String,
    val createdAtEpochMillis: Long
)

data class RepaymentRecord(
    val id: Long,
    val loanId: Long,
    val amountMinor: Long,
    val dateEpochDay: Long,
    val note: String,
    val createdAtEpochMillis: Long
)

data class LoanSummary(
    val loan: LoanRecord,
    val repayments: List<RepaymentRecord>,
    val totalReturnedMinor: Long,
    val remainingMinor: Long,
    val status: LoanStatus,
    val daysOverdue: Long
) {
    val isPartiallyRepaid: Boolean
        get() = totalReturnedMinor > 0L && remainingMinor > 0L

    /** Progress fraction in [0f, 1f] suitable for Compose progress indicators. */
    val repaymentProgress: Float
        get() = if (loan.amountMinor <= 0L) {
            0f
        } else {
            (totalReturnedMinor.toFloat() / loan.amountMinor.toFloat()).coerceIn(0f, 1f)
        }
}

data class PersonRepaymentItem(
    val repayment: RepaymentRecord,
    val loan: LoanRecord
)

data class PersonSummary(
    val personKey: String,
    val displayName: String,
    /** Individual loan entries sorted chronologically (oldest first) for ledger table display. */
    val entries: List<LoanSummary>,
    /** All repayments across all entries of this person, sorted newest first. */
    val repayments: List<PersonRepaymentItem>,
    val totalLentMinor: Long,
    val totalReturnedMinor: Long,
    val remainingMinor: Long,
    val activeCount: Int,
    val overdueCount: Int,
    val settledCount: Int,
    val status: LoanStatus,
    val earliestDueEpochDay: Long?,
    val latestActivityEpochDay: Long,
    val latestCreatedAtEpochMillis: Long
) {
    val entryCount: Int
        get() = entries.size

    val unpaidEntriesOldestFirst: List<LoanSummary>
        get() = entries.filter { it.remainingMinor > 0L }

    val repaymentProgress: Float
        get() = if (totalLentMinor <= 0L) {
            0f
        } else {
            (totalReturnedMinor.toFloat() / totalLentMinor.toFloat()).coerceIn(0f, 1f)
        }

    val isPartiallyRepaid: Boolean
        get() = totalReturnedMinor > 0L && remainingMinor > 0L
}

data class RepaymentAllocation(
    val loanId: Long,
    val amountMinor: Long
)

data class DashboardTotals(
    val totalPendingMinor: Long,
    val totalReturnedMinor: Long,
    val overdueCount: Int,
    val pendingCount: Int,
    val settledCount: Int
)

data class PeopleFilterCounts(
    val pendingPeopleCount: Int,
    val overduePeopleCount: Int,
    val settledPeopleCount: Int
)

object LoanCalculations {

    private val whitespaceRegex = Regex("\\s+")

    /**
     * Normalizes a person name into a stable grouping key:
     * trims leading/trailing spaces, collapses repeated internal whitespace, and lowercases.
     */
    fun normalizePersonKey(rawName: String): String {
        return normalizeDisplayName(rawName).lowercase(Locale.ROOT)
    }

    /**
     * Cleans whitespace while preserving casing for display.
     */
    fun normalizeDisplayName(rawName: String): String {
        return rawName.trim().replace(whitespaceRegex, " ")
    }

    fun calculateLoanSummary(
        loan: LoanRecord,
        repayments: List<RepaymentRecord>,
        todayEpochDay: Long
    ): LoanSummary {
        val sortedRepayments = repayments.sortedWith(
            compareByDescending<RepaymentRecord> { it.dateEpochDay }
                .thenByDescending { it.createdAtEpochMillis }
                .thenByDescending { it.id }
        )
        val totalReturned = sortedRepayments.fold(0L) { acc, item ->
            acc + item.amountMinor.coerceAtLeast(0L)
        }
        val remaining = (loan.amountMinor - totalReturned).coerceAtLeast(0L)
        val status = determineStatus(
            remainingMinor = remaining,
            dueDateEpochDay = loan.dueDateEpochDay,
            todayEpochDay = todayEpochDay
        )
        val daysOverdue = if (status == LoanStatus.OVERDUE && loan.dueDateEpochDay != null) {
            ChronoUnit.DAYS.between(
                LocalDate.ofEpochDay(loan.dueDateEpochDay),
                LocalDate.ofEpochDay(todayEpochDay)
            ).coerceAtLeast(0L)
        } else {
            0L
        }
        return LoanSummary(
            loan = loan,
            repayments = sortedRepayments,
            totalReturnedMinor = totalReturned,
            remainingMinor = remaining,
            status = status,
            daysOverdue = daysOverdue
        )
    }

    fun determineStatus(
        remainingMinor: Long,
        dueDateEpochDay: Long?,
        todayEpochDay: Long
    ): LoanStatus {
        return when {
            remainingMinor <= 0L -> LoanStatus.SETTLED
            dueDateEpochDay != null && dueDateEpochDay < todayEpochDay -> LoanStatus.OVERDUE
            else -> LoanStatus.PENDING
        }
    }

    fun calculateDashboardTotals(summaries: List<LoanSummary>): DashboardTotals {
        var totalPending = 0L
        var totalReturned = 0L
        var pendingCount = 0
        var overdueCount = 0
        var settledCount = 0

        for (summary in summaries) {
            totalPending += summary.remainingMinor
            totalReturned += summary.totalReturnedMinor
            when (summary.status) {
                LoanStatus.PENDING -> pendingCount++
                LoanStatus.OVERDUE -> overdueCount++
                LoanStatus.SETTLED -> settledCount++
            }
        }

        return DashboardTotals(
            totalPendingMinor = totalPending,
            totalReturnedMinor = totalReturned,
            overdueCount = overdueCount,
            pendingCount = pendingCount,
            settledCount = settledCount
        )
    }

    /**
     * Groups individual loans under normalized person keys, using the most recent entry's casing
     * for display and rolling up totals, status, and repayment history.
     */
    fun groupByPerson(summaries: List<LoanSummary>): List<PersonSummary> {
        if (summaries.isEmpty()) return emptyList()

        return summaries
            .groupBy { normalizePersonKey(it.loan.personName) }
            .map { (key, personLoans) ->
                val chronologicalEntries = personLoans.sortedWith(
                    compareBy<LoanSummary> { it.loan.lentDateEpochDay }
                        .thenBy { it.loan.createdAtEpochMillis }
                        .thenBy { it.loan.id }
                )

                val mostRecentEntry = chronologicalEntries.last()
                val displayName = normalizeDisplayName(mostRecentEntry.loan.personName)

                val totalLent = chronologicalEntries.fold(0L) { acc, item ->
                    acc + item.loan.amountMinor.coerceAtLeast(0L)
                }
                val totalReturned = chronologicalEntries.fold(0L) { acc, item ->
                    acc + item.totalReturnedMinor.coerceAtLeast(0L)
                }
                val remaining = (totalLent - totalReturned).coerceAtLeast(0L)

                val overdueCount = chronologicalEntries.count { it.status == LoanStatus.OVERDUE }
                val settledCount = chronologicalEntries.count { it.status == LoanStatus.SETTLED }
                val activeCount = chronologicalEntries.size - settledCount

                val status = when {
                    remaining <= 0L -> LoanStatus.SETTLED
                    overdueCount > 0 -> LoanStatus.OVERDUE
                    else -> LoanStatus.PENDING
                }

                val earliestDue = chronologicalEntries
                    .filter { it.remainingMinor > 0L && it.loan.dueDateEpochDay != null }
                    .minOfOrNull { it.loan.dueDateEpochDay!! }

                val allRepayments = chronologicalEntries
                    .flatMap { entry ->
                        entry.repayments.map { repayment ->
                            PersonRepaymentItem(repayment = repayment, loan = entry.loan)
                        }
                    }
                    .sortedWith(
                        compareByDescending<PersonRepaymentItem> { it.repayment.dateEpochDay }
                            .thenByDescending { it.repayment.createdAtEpochMillis }
                            .thenByDescending { it.repayment.id }
                    )

                val latestLoanDay = chronologicalEntries.maxOf { it.loan.lentDateEpochDay }
                val latestReturnDay = allRepayments.firstOrNull()?.repayment?.dateEpochDay ?: Long.MIN_VALUE
                val latestActivityDay = maxOf(latestLoanDay, latestReturnDay)

                val latestCreatedAt = maxOf(
                    chronologicalEntries.maxOf { it.loan.createdAtEpochMillis },
                    allRepayments.firstOrNull()?.repayment?.createdAtEpochMillis ?: Long.MIN_VALUE
                )

                PersonSummary(
                    personKey = key,
                    displayName = displayName,
                    entries = chronologicalEntries,
                    repayments = allRepayments,
                    totalLentMinor = totalLent,
                    totalReturnedMinor = totalReturned,
                    remainingMinor = remaining,
                    activeCount = activeCount,
                    overdueCount = overdueCount,
                    settledCount = settledCount,
                    status = status,
                    earliestDueEpochDay = earliestDue,
                    latestActivityEpochDay = latestActivityDay,
                    latestCreatedAtEpochMillis = latestCreatedAt
                )
            }
    }

    fun calculatePeopleFilterCounts(people: List<PersonSummary>): PeopleFilterCounts {
        return PeopleFilterCounts(
            pendingPeopleCount = people.count { it.remainingMinor > 0L },
            overduePeopleCount = people.count { it.overdueCount > 0 },
            settledPeopleCount = people.count { it.remainingMinor == 0L }
        )
    }

    fun filterAndSortPeople(
        people: List<PersonSummary>,
        filter: LoanStatus,
        searchQuery: String
    ): List<PersonSummary> {
        val normalizedQuery = normalizePersonKey(searchQuery)
        val filtered = people.filter { person ->
            val matchesFilter = when (filter) {
                LoanStatus.PENDING -> person.remainingMinor > 0L
                LoanStatus.OVERDUE -> person.overdueCount > 0
                LoanStatus.SETTLED -> person.remainingMinor == 0L
            }
            val matchesQuery = normalizedQuery.isEmpty() ||
                person.personKey.contains(normalizedQuery)
            matchesFilter && matchesQuery
        }

        return when (filter) {
            LoanStatus.OVERDUE -> filtered.sortedWith(
                compareBy<PersonSummary> { person ->
                    person.entries
                        .filter { it.status == LoanStatus.OVERDUE }
                        .minOfOrNull { it.loan.dueDateEpochDay ?: Long.MAX_VALUE }
                        ?: Long.MAX_VALUE
                }.thenByDescending { it.remainingMinor }
            )
            LoanStatus.PENDING -> filtered.sortedWith(
                compareBy<PersonSummary> { it.earliestDueEpochDay ?: Long.MAX_VALUE }
                    .thenByDescending { it.latestActivityEpochDay }
                    .thenByDescending { it.remainingMinor }
            )
            LoanStatus.SETTLED -> filtered.sortedWith(
                compareByDescending<PersonSummary> { it.latestActivityEpochDay }
                    .thenByDescending { it.latestCreatedAtEpochMillis }
            )
        }
    }

    /**
     * Allocates a repayment amount across a person's unpaid loan entries oldest-first.
     * Any excess above the combined remaining balance is ignored (callers validate max first).
     */
    fun allocateOldestFirst(
        entries: List<LoanSummary>,
        totalAmountMinor: Long
    ): List<RepaymentAllocation> {
        if (totalAmountMinor <= 0L) return emptyList()

        var left = totalAmountMinor
        val allocations = mutableListOf<RepaymentAllocation>()

        val unpaidOldestFirst = entries
            .filter { it.remainingMinor > 0L }
            .sortedWith(
                compareBy<LoanSummary> { it.loan.lentDateEpochDay }
                    .thenBy { it.loan.createdAtEpochMillis }
                    .thenBy { it.loan.id }
            )

        for (entry in unpaidOldestFirst) {
            if (left <= 0L) break
            val applied = minOf(left, entry.remainingMinor)
            if (applied > 0L) {
                allocations.add(RepaymentAllocation(loanId = entry.loan.id, amountMinor = applied))
                left -= applied
            }
        }
        return allocations
    }

    /**
     * Normalizes and de-duplicates borrower autocomplete suggestions while preserving
     * the most readable casing encountered.
     */
    fun deduplicateBorrowerSuggestions(summaries: List<LoanSummary>): List<String> {
        return groupByPerson(summaries)
            .map { it.displayName }
            .sortedBy { it.lowercase(Locale.ROOT) }
    }

    fun filterAndSortLoans(
        summaries: List<LoanSummary>,
        filter: LoanStatus,
        searchQuery: String
    ): List<LoanSummary> {
        val query = searchQuery.trim()
        val filtered = summaries.filter { summary ->
            summary.status == filter &&
                (query.isEmpty() || summary.loan.personName.contains(query, ignoreCase = true))
        }

        return when (filter) {
            LoanStatus.OVERDUE -> filtered.sortedWith(
                compareBy<LoanSummary> { it.loan.dueDateEpochDay ?: Long.MAX_VALUE }
                    .thenByDescending { it.remainingMinor }
            )
            LoanStatus.PENDING -> filtered.sortedWith(
                compareBy<LoanSummary> { it.loan.dueDateEpochDay ?: Long.MAX_VALUE }
                    .thenByDescending { it.loan.lentDateEpochDay }
                    .thenByDescending { it.loan.createdAtEpochMillis }
            )
            LoanStatus.SETTLED -> filtered.sortedWith(
                compareByDescending<LoanSummary> { it.repayments.firstOrNull()?.dateEpochDay ?: it.loan.lentDateEpochDay }
                    .thenByDescending { it.loan.createdAtEpochMillis }
            )
        }
    }

    /**
     * Builds a clean, polite plain-text balance summary for sharing offline via native share sheets.
     * Omits the current year in formatted dates and includes only unpaid entries when balance > 0.
     */
    fun formatPersonBalanceSummary(
        person: PersonSummary,
        currencySymbol: String,
        currentYear: Int = LocalDate.now().year
    ): String {
        val lentTotal = MoneyUtils.formatCurrency(person.totalLentMinor, currencySymbol)
        val paidTotal = MoneyUtils.formatCurrency(person.totalReturnedMinor, currencySymbol)
        val balanceText = if (person.remainingMinor <= 0L) {
            "NIL"
        } else {
            MoneyUtils.formatCurrency(person.remainingMinor, currencySymbol)
        }

        return buildString {
            appendLine("LentLog Summary – ${person.displayName}")
            append("Lent: $lentTotal | Paid: $paidTotal | Balance: $balanceText")

            val unpaidEntries = person.unpaidEntriesOldestFirst
            if (person.remainingMinor <= 0L || unpaidEntries.isEmpty()) {
                appendLine()
                append("All entries are settled.")
            } else {
                appendLine()
                appendLine("Pending entries:")
                unpaidEntries.forEachIndexed { index, entry ->
                    val dateLabel = DateUtils.formatEpochDay(entry.loan.lentDateEpochDay, currentYear)
                    val lentStr = MoneyUtils.formatCurrency(entry.loan.amountMinor, currencySymbol)
                    val balStr = MoneyUtils.formatCurrency(entry.remainingMinor, currencySymbol)
                    val amountsDetail = if (entry.totalReturnedMinor > 0L) {
                        val paidStr = MoneyUtils.formatCurrency(entry.totalReturnedMinor, currencySymbol)
                        "Paid $paidStr, Bal $balStr"
                    } else {
                        "Bal $balStr"
                    }
                    val overdueTag = if (entry.status == LoanStatus.OVERDUE) " (Overdue)" else ""
                    val duePart = entry.loan.dueDateEpochDay?.let { due ->
                        " · Due ${DateUtils.formatEpochDay(due, currentYear)}"
                    }.orEmpty()
                    val remarkPart = entry.loan.note.trim().takeIf { it.isNotEmpty() }?.let { note ->
                        " – $note"
                    }.orEmpty()

                    append("• $dateLabel: $lentStr ($amountsDetail)$overdueTag$duePart$remarkPart")
                    if (index < unpaidEntries.lastIndex) {
                        appendLine()
                    }
                }
            }
        }
    }

    /**
     * Validates a repayment amount when adding a new return or editing an existing one.
     * Returns the maximum allowed minor units for this repayment.
     */
    fun maxAllowedRepaymentMinor(
        loanAmountMinor: Long,
        existingRepayments: List<RepaymentRecord>,
        editingRepaymentId: Long? = null
    ): Long {
        val otherReturned = existingRepayments
            .filter { editingRepaymentId == null || it.id != editingRepaymentId }
            .fold(0L) { acc, item -> acc + item.amountMinor.coerceAtLeast(0L) }
        return (loanAmountMinor - otherReturned).coerceAtLeast(0L)
    }
}
