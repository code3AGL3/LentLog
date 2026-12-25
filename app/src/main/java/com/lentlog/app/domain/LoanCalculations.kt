package com.lentlog.app.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

enum class LoanStatus {
    PENDING,
    OVERDUE,
    SETTLED
}

enum class LoanDirection(
    val storageValue: String,
    val label: String,
    val shortLabel: String,
    val csvValue: String
) {
    LENT(storageValue = "LENT", label = "I Lent", shortLabel = "Lent", csvValue = "Lent"),
    BORROWED(storageValue = "BORROWED", label = "I Borrowed", shortLabel = "Borrowed", csvValue = "Borrowed");

    companion object {
        fun fromStorage(raw: String?): LoanDirection {
            return when (raw?.trim()?.uppercase(Locale.ROOT)) {
                null, "", "LENT" -> LENT
                "BORROWED" -> BORROWED
                else -> LENT
            }
        }

        /**
         * Strict parser for backup imports: missing/blank defaults to [LENT],
         * case-insensitive "lent"/"borrowed" are accepted, and unknown values return null.
         */
        fun parseBackupDirection(raw: String?): LoanDirection? {
            return when (raw?.trim()?.uppercase(Locale.ROOT)) {
                null, "", "LENT" -> LENT
                "BORROWED" -> BORROWED
                else -> null
            }
        }
    }
}

enum class PersonDirectionFilter(val label: String) {
    ALL("All"),
    LENT("I Lent"),
    BORROWED("I Borrowed")
}

data class LoanRecord(
    val id: Long,
    val personName: String,
    val amountMinor: Long,
    val lentDateEpochDay: Long,
    val dueDateEpochDay: Long?,
    val note: String,
    val createdAtEpochMillis: Long,
    val direction: LoanDirection = LoanDirection.LENT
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
    val direction: LoanDirection
        get() = loan.direction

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
) {
    val direction: LoanDirection
        get() = loan.direction
}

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
    val latestCreatedAtEpochMillis: Long,
    val totalLentReturnedMinor: Long = totalReturnedMinor,
    val lentRemainingMinor: Long = (totalLentMinor - totalLentReturnedMinor).coerceAtLeast(0L),
    val totalBorrowedMinor: Long = 0L,
    val totalBorrowedPaidMinor: Long = 0L,
    val borrowedRemainingMinor: Long = (totalBorrowedMinor - totalBorrowedPaidMinor).coerceAtLeast(0L),
    val lentEntryCount: Int = entries.count { it.loan.direction == LoanDirection.LENT },
    val borrowedEntryCount: Int = entries.count { it.loan.direction == LoanDirection.BORROWED },
    val lentOverdueCount: Int = entries.count { it.loan.direction == LoanDirection.LENT && it.status == LoanStatus.OVERDUE },
    val borrowedOverdueCount: Int = entries.count { it.loan.direction == LoanDirection.BORROWED && it.status == LoanStatus.OVERDUE }
) {
    val entryCount: Int
        get() = entries.size

    val hasLent: Boolean
        get() = lentEntryCount > 0

    val hasBorrowed: Boolean
        get() = borrowedEntryCount > 0

    val hasBothDirections: Boolean
        get() = hasLent && hasBorrowed

    /** Positive = owed to you, negative = you owe, zero = even/settled. */
    val netRemainingMinor: Long
        get() = lentRemainingMinor - borrowedRemainingMinor

    val hasAnyUnpaid: Boolean
        get() = lentRemainingMinor > 0L || borrowedRemainingMinor > 0L

    val totalOriginalMinor: Long
        get() = totalLentMinor + totalBorrowedMinor

    val unpaidEntriesOldestFirst: List<LoanSummary>
        get() = entries.filter { it.remainingMinor > 0L }

    val unpaidLentOldestFirst: List<LoanSummary>
        get() = entries.filter { it.loan.direction == LoanDirection.LENT && it.remainingMinor > 0L }

    val unpaidBorrowedOldestFirst: List<LoanSummary>
        get() = entries.filter { it.loan.direction == LoanDirection.BORROWED && it.remainingMinor > 0L }

    val hasBothUnpaidDirections: Boolean
        get() = unpaidLentOldestFirst.isNotEmpty() && unpaidBorrowedOldestFirst.isNotEmpty()

    val repaymentProgress: Float
        get() = if (totalOriginalMinor <= 0L) {
            0f
        } else {
            (totalReturnedMinor.toFloat() / totalOriginalMinor.toFloat()).coerceIn(0f, 1f)
        }

    val isPartiallyRepaid: Boolean
        get() = totalReturnedMinor > 0L && remainingMinor > 0L

    fun entriesForDirection(directionFilter: PersonDirectionFilter): List<LoanSummary> = when (directionFilter) {
        PersonDirectionFilter.ALL -> entries
        PersonDirectionFilter.LENT -> entries.filter { it.loan.direction == LoanDirection.LENT }
        PersonDirectionFilter.BORROWED -> entries.filter { it.loan.direction == LoanDirection.BORROWED }
    }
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
    val settledCount: Int,
    val toReceiveMinor: Long = totalPendingMinor,
    val toPayMinor: Long = 0L,
    val totalPaidBackMinor: Long = 0L
) {
    /** Positive = net owed to you, negative = net you owe, zero = all even/settled. */
    val netBalanceMinor: Long
        get() = toReceiveMinor - toPayMinor
}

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
        var toReceive = 0L
        var toPay = 0L
        var lentReturned = 0L
        var borrowedPaidBack = 0L
        var pendingCount = 0
        var overdueCount = 0
        var settledCount = 0

        for (summary in summaries) {
            if (summary.loan.direction == LoanDirection.BORROWED) {
                toPay += summary.remainingMinor
                borrowedPaidBack += summary.totalReturnedMinor
            } else {
                toReceive += summary.remainingMinor
                lentReturned += summary.totalReturnedMinor
            }
            when (summary.status) {
                LoanStatus.PENDING -> pendingCount++
                LoanStatus.OVERDUE -> overdueCount++
                LoanStatus.SETTLED -> settledCount++
            }
        }

        return DashboardTotals(
            totalPendingMinor = toReceive,
            totalReturnedMinor = lentReturned,
            overdueCount = overdueCount,
            pendingCount = pendingCount,
            settledCount = settledCount,
            toReceiveMinor = toReceive,
            toPayMinor = toPay,
            totalPaidBackMinor = borrowedPaidBack
        )
    }

    /**
     * Groups individual loans under normalized person keys, using the most recent entry's casing
     * for display and rolling up direction-scoped totals, net balance, status, and repayment history.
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

                val lentEntries = chronologicalEntries.filter { it.loan.direction == LoanDirection.LENT }
                val borrowedEntries = chronologicalEntries.filter { it.loan.direction == LoanDirection.BORROWED }

                val totalLent = lentEntries.fold(0L) { acc, item ->
                    acc + item.loan.amountMinor.coerceAtLeast(0L)
                }
                val totalLentReturned = lentEntries.fold(0L) { acc, item ->
                    acc + item.totalReturnedMinor.coerceAtLeast(0L)
                }
                val lentRemaining = (totalLent - totalLentReturned).coerceAtLeast(0L)

                val totalBorrowed = borrowedEntries.fold(0L) { acc, item ->
                    acc + item.loan.amountMinor.coerceAtLeast(0L)
                }
                val totalBorrowedPaid = borrowedEntries.fold(0L) { acc, item ->
                    acc + item.totalReturnedMinor.coerceAtLeast(0L)
                }
                val borrowedRemaining = (totalBorrowed - totalBorrowedPaid).coerceAtLeast(0L)

                val totalReturnedAll = totalLentReturned + totalBorrowedPaid
                val totalRemainingAll = lentRemaining + borrowedRemaining

                val lentOverdueCount = lentEntries.count { it.status == LoanStatus.OVERDUE }
                val borrowedOverdueCount = borrowedEntries.count { it.status == LoanStatus.OVERDUE }
                val overdueCount = lentOverdueCount + borrowedOverdueCount
                val settledCount = chronologicalEntries.count { it.status == LoanStatus.SETTLED }
                val activeCount = chronologicalEntries.size - settledCount

                val status = when {
                    totalRemainingAll <= 0L -> LoanStatus.SETTLED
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
                    totalReturnedMinor = totalReturnedAll,
                    remainingMinor = totalRemainingAll,
                    activeCount = activeCount,
                    overdueCount = overdueCount,
                    settledCount = settledCount,
                    status = status,
                    earliestDueEpochDay = earliestDue,
                    latestActivityEpochDay = latestActivityDay,
                    latestCreatedAtEpochMillis = latestCreatedAt,
                    totalLentReturnedMinor = totalLentReturned,
                    lentRemainingMinor = lentRemaining,
                    totalBorrowedMinor = totalBorrowed,
                    totalBorrowedPaidMinor = totalBorrowedPaid,
                    borrowedRemainingMinor = borrowedRemaining,
                    lentEntryCount = lentEntries.size,
                    borrowedEntryCount = borrowedEntries.size,
                    lentOverdueCount = lentOverdueCount,
                    borrowedOverdueCount = borrowedOverdueCount
                )
            }
    }

    private fun personMatchesDirectionAndStatus(
        person: PersonSummary,
        status: LoanStatus,
        directionFilter: PersonDirectionFilter
    ): Boolean {
        return when (directionFilter) {
            PersonDirectionFilter.ALL -> when (status) {
                LoanStatus.PENDING -> person.hasAnyUnpaid
                LoanStatus.OVERDUE -> person.overdueCount > 0
                LoanStatus.SETTLED -> !person.hasAnyUnpaid
            }
            PersonDirectionFilter.LENT -> person.hasLent && when (status) {
                LoanStatus.PENDING -> person.lentRemainingMinor > 0L
                LoanStatus.OVERDUE -> person.lentOverdueCount > 0
                LoanStatus.SETTLED -> person.lentRemainingMinor == 0L
            }
            PersonDirectionFilter.BORROWED -> person.hasBorrowed && when (status) {
                LoanStatus.PENDING -> person.borrowedRemainingMinor > 0L
                LoanStatus.OVERDUE -> person.borrowedOverdueCount > 0
                LoanStatus.SETTLED -> person.borrowedRemainingMinor == 0L
            }
        }
    }

    fun calculatePeopleFilterCounts(
        people: List<PersonSummary>,
        directionFilter: PersonDirectionFilter = PersonDirectionFilter.ALL
    ): PeopleFilterCounts {
        return PeopleFilterCounts(
            pendingPeopleCount = people.count { personMatchesDirectionAndStatus(it, LoanStatus.PENDING, directionFilter) },
            overduePeopleCount = people.count { personMatchesDirectionAndStatus(it, LoanStatus.OVERDUE, directionFilter) },
            settledPeopleCount = people.count { personMatchesDirectionAndStatus(it, LoanStatus.SETTLED, directionFilter) }
        )
    }

    fun filterAndSortPeopleWithHints(
        people: List<PersonSummary>,
        filter: LoanStatus,
        searchQuery: String,
        directionFilter: PersonDirectionFilter = PersonDirectionFilter.ALL,
        currencySymbol: String = "₹",
        formatMode: NumberFormatMode = NumberFormatMode.AUTO
    ): Pair<List<PersonSummary>, Map<String, String>> {
        val hints = mutableMapOf<String, String>()
        val filtered = people.filter { person ->
            if (!personMatchesDirectionAndStatus(person, filter, directionFilter)) {
                return@filter false
            }
            val visibleEntries = person.entriesForDirection(directionFilter).filter { entry ->
                when (filter) {
                    LoanStatus.PENDING -> entry.remainingMinor > 0L
                    LoanStatus.OVERDUE -> entry.status == LoanStatus.OVERDUE
                    LoanStatus.SETTLED -> entry.remainingMinor <= 0L
                }
            }.ifEmpty { person.entriesForDirection(directionFilter) }

            val match = LoanSearch.matchPerson(
                person = person,
                visibleEntries = visibleEntries,
                rawQuery = searchQuery,
                currencySymbol = currencySymbol,
                formatMode = formatMode
            ) ?: return@filter false

            if (match.hintText != null) {
                hints[person.personKey] = match.hintText
            }
            true
        }

        val sorted = when (filter) {
            LoanStatus.OVERDUE -> filtered.sortedWith(
                compareBy<PersonSummary> { person ->
                    person.entriesForDirection(directionFilter)
                        .filter { it.status == LoanStatus.OVERDUE }
                        .minOfOrNull { it.loan.dueDateEpochDay ?: Long.MAX_VALUE }
                        ?: Long.MAX_VALUE
                }.thenByDescending { kotlin.math.abs(it.netRemainingMinor) }
            )
            LoanStatus.PENDING -> filtered.sortedWith(
                compareBy<PersonSummary> { person ->
                    person.entriesForDirection(directionFilter)
                        .filter { it.remainingMinor > 0L && it.loan.dueDateEpochDay != null }
                        .minOfOrNull { it.loan.dueDateEpochDay!! }
                        ?: Long.MAX_VALUE
                }.thenByDescending { it.latestActivityEpochDay }
                    .thenByDescending { it.remainingMinor }
            )
            LoanStatus.SETTLED -> filtered.sortedWith(
                compareByDescending<PersonSummary> { it.latestActivityEpochDay }
                    .thenByDescending { it.latestCreatedAtEpochMillis }
            )
        }
        return sorted to hints
    }

    fun filterAndSortPeople(
        people: List<PersonSummary>,
        filter: LoanStatus,
        searchQuery: String,
        directionFilter: PersonDirectionFilter = PersonDirectionFilter.ALL,
        currencySymbol: String = "₹",
        formatMode: NumberFormatMode = NumberFormatMode.AUTO
    ): List<PersonSummary> {
        return filterAndSortPeopleWithHints(
            people = people,
            filter = filter,
            searchQuery = searchQuery,
            directionFilter = directionFilter,
            currencySymbol = currencySymbol,
            formatMode = formatMode
        ).first
    }

    /**
     * Allocates a repayment amount across unpaid loan entries oldest-first.
     * When [direction] is specified, strictly restricts allocation to entries in that direction
     * so repayments never bleed across I Lent / I Borrowed.
     */
    fun allocateOldestFirst(
        entries: List<LoanSummary>,
        totalAmountMinor: Long,
        direction: LoanDirection? = null
    ): List<RepaymentAllocation> {
        if (totalAmountMinor <= 0L) return emptyList()

        var left = totalAmountMinor
        val allocations = mutableListOf<RepaymentAllocation>()

        val unpaidOldestFirst = entries
            .filter { it.remainingMinor > 0L && (direction == null || it.loan.direction == direction) }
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
     * Normalizes and de-duplicates person autocomplete suggestions while preserving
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
     * Supports LENT-only (preserving legacy text), BORROWED-only, and mixed two-way ledgers.
     */
    fun formatPersonBalanceSummary(
        person: PersonSummary,
        currencySymbol: String,
        currentYear: Int = LocalDate.now().year,
        formatMode: NumberFormatMode = NumberFormatMode.AUTO
    ): String {
        return when {
            person.hasBothDirections -> formatMixedBalanceSummary(person, currencySymbol, currentYear, formatMode)
            person.hasBorrowed -> formatSingleDirectionBalanceSummary(
                displayName = person.displayName,
                principalLabel = "Borrowed",
                balanceLabel = "You owe",
                totalMinor = person.totalBorrowedMinor,
                paidMinor = person.totalBorrowedPaidMinor,
                remainingMinor = person.borrowedRemainingMinor,
                unpaidEntries = person.unpaidBorrowedOldestFirst,
                currencySymbol = currencySymbol,
                currentYear = currentYear,
                formatMode = formatMode
            )
            else -> formatSingleDirectionBalanceSummary(
                displayName = person.displayName,
                principalLabel = "Lent",
                balanceLabel = "Balance",
                totalMinor = person.totalLentMinor,
                paidMinor = person.totalLentReturnedMinor,
                remainingMinor = person.lentRemainingMinor,
                unpaidEntries = person.unpaidLentOldestFirst,
                currencySymbol = currencySymbol,
                currentYear = currentYear,
                formatMode = formatMode
            )
        }
    }

    private fun formatSingleDirectionBalanceSummary(
        displayName: String,
        principalLabel: String,
        balanceLabel: String,
        totalMinor: Long,
        paidMinor: Long,
        remainingMinor: Long,
        unpaidEntries: List<LoanSummary>,
        currencySymbol: String,
        currentYear: Int,
        formatMode: NumberFormatMode
    ): String {
        val totalText = MoneyUtils.formatCurrency(totalMinor, currencySymbol, formatMode = formatMode)
        val paidText = MoneyUtils.formatCurrency(paidMinor, currencySymbol, formatMode = formatMode)
        val balanceText = if (remainingMinor <= 0L) {
            "NIL"
        } else {
            MoneyUtils.formatCurrency(remainingMinor, currencySymbol, formatMode = formatMode)
        }

        return buildString {
            appendLine("LentLog Summary – $displayName")
            append("$principalLabel: $totalText | Paid: $paidText | $balanceLabel: $balanceText")

            if (remainingMinor <= 0L || unpaidEntries.isEmpty()) {
                appendLine()
                append("All entries are settled.")
            } else {
                appendLine()
                appendLine("Pending entries:")
                appendEntryLines(this, unpaidEntries, currencySymbol, currentYear, formatMode)
            }
        }
    }

    private fun formatMixedBalanceSummary(
        person: PersonSummary,
        currencySymbol: String,
        currentYear: Int,
        formatMode: NumberFormatMode
    ): String {
        val lentBal = MoneyUtils.formatCurrency(person.lentRemainingMinor, currencySymbol, formatMode = formatMode)
        val borrowedBal = MoneyUtils.formatCurrency(person.borrowedRemainingMinor, currencySymbol, formatMode = formatMode)
        val netText = when {
            person.netRemainingMinor > 0L ->
                "${MoneyUtils.formatCurrency(person.netRemainingMinor, currencySymbol, formatMode = formatMode)} (Owed to you)"
            person.netRemainingMinor < 0L ->
                "${MoneyUtils.formatCurrency(-person.netRemainingMinor, currencySymbol, formatMode = formatMode)} (You owe)"
            else -> "NIL (Even)"
        }

        return buildString {
            appendLine("LentLog Summary – ${person.displayName}")
            appendLine("Owed to you: $lentBal | You owe: $borrowedBal")
            append("Net balance: $netText")

            val unpaidLent = person.unpaidLentOldestFirst
            val unpaidBorrowed = person.unpaidBorrowedOldestFirst

            if (unpaidLent.isEmpty() && unpaidBorrowed.isEmpty()) {
                appendLine()
                append("All entries are settled.")
            } else {
                if (unpaidLent.isNotEmpty()) {
                    appendLine()
                    appendLine("Owed to you (I Lent):")
                    appendEntryLines(this, unpaidLent, currencySymbol, currentYear, formatMode)
                }
                if (unpaidBorrowed.isNotEmpty()) {
                    appendLine()
                    appendLine("You owe (I Borrowed):")
                    appendEntryLines(this, unpaidBorrowed, currencySymbol, currentYear, formatMode)
                }
            }
        }
    }

    private fun appendEntryLines(
        sb: StringBuilder,
        unpaidEntries: List<LoanSummary>,
        currencySymbol: String,
        currentYear: Int,
        formatMode: NumberFormatMode
    ) {
        unpaidEntries.forEachIndexed { index, entry ->
            val dateLabel = DateUtils.formatEpochDay(entry.loan.lentDateEpochDay, currentYear)
            val amtStr = MoneyUtils.formatCurrency(entry.loan.amountMinor, currencySymbol, formatMode = formatMode)
            val balStr = MoneyUtils.formatCurrency(entry.remainingMinor, currencySymbol, formatMode = formatMode)
            val amountsDetail = if (entry.totalReturnedMinor > 0L) {
                val paidStr = MoneyUtils.formatCurrency(entry.totalReturnedMinor, currencySymbol, formatMode = formatMode)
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

            sb.append("• $dateLabel: $amtStr ($amountsDetail)$overdueTag$duePart$remarkPart")
            if (index < unpaidEntries.lastIndex) {
                sb.appendLine()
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

    /**
     * Single-sourced summary footer math for the person ledger screen.
     * When viewing `ALL` for a mixed person with both `LENT` and `BORROWED` entries,
     * keeps both directions separated and exposes net balance instead of a misleading gross sum.
     */
    fun calculateLedgerFooterSummary(
        entries: List<LoanSummary>,
        directionFilter: PersonDirectionFilter
    ): LedgerFooterSummary {
        var lentTotal = 0L
        var lentReceived = 0L
        var borrowedTotal = 0L
        var borrowedPaidBack = 0L
        var hasLent = false
        var hasBorrowed = false
        var hasOverdue = false

        for (item in entries) {
            if (item.status == LoanStatus.OVERDUE) hasOverdue = true
            if (item.loan.direction == LoanDirection.BORROWED) {
                hasBorrowed = true
                borrowedTotal += item.loan.amountMinor.coerceAtLeast(0L)
                borrowedPaidBack += item.totalReturnedMinor.coerceAtLeast(0L)
            } else {
                hasLent = true
                lentTotal += item.loan.amountMinor.coerceAtLeast(0L)
                lentReceived += item.totalReturnedMinor.coerceAtLeast(0L)
            }
        }

        val lentRemaining = (lentTotal - lentReceived).coerceAtLeast(0L)
        val borrowedRemaining = (borrowedTotal - borrowedPaidBack).coerceAtLeast(0L)

        if (directionFilter == PersonDirectionFilter.ALL && hasLent && hasBorrowed) {
            val status = when {
                lentRemaining <= 0L && borrowedRemaining <= 0L -> LoanStatus.SETTLED
                hasOverdue -> LoanStatus.OVERDUE
                else -> LoanStatus.PENDING
            }
            return LedgerFooterSummary.Mixed(
                lentTotalMinor = lentTotal,
                lentReceivedMinor = lentReceived,
                lentRemainingMinor = lentRemaining,
                borrowedTotalMinor = borrowedTotal,
                borrowedPaidBackMinor = borrowedPaidBack,
                borrowedRemainingMinor = borrowedRemaining,
                netRemainingMinor = lentRemaining - borrowedRemaining,
                status = status
            )
        }

        val effectiveDirection = when (directionFilter) {
            PersonDirectionFilter.LENT -> LoanDirection.LENT
            PersonDirectionFilter.BORROWED -> LoanDirection.BORROWED
            PersonDirectionFilter.ALL -> if (hasBorrowed && !hasLent) LoanDirection.BORROWED else LoanDirection.LENT
        }
        val total = if (effectiveDirection == LoanDirection.BORROWED) borrowedTotal else lentTotal
        val paid = if (effectiveDirection == LoanDirection.BORROWED) borrowedPaidBack else lentReceived
        val remaining = if (effectiveDirection == LoanDirection.BORROWED) borrowedRemaining else lentRemaining
        val status = when {
            remaining <= 0L -> LoanStatus.SETTLED
            hasOverdue -> LoanStatus.OVERDUE
            else -> LoanStatus.PENDING
        }
        return LedgerFooterSummary.SingleDirection(
            direction = effectiveDirection,
            totalMinor = total,
            paidMinor = paid,
            remainingMinor = remaining,
            status = status
        )
    }
}

sealed class LedgerFooterSummary {
    data class Mixed(
        val lentTotalMinor: Long,
        val lentReceivedMinor: Long,
        val lentRemainingMinor: Long,
        val borrowedTotalMinor: Long,
        val borrowedPaidBackMinor: Long,
        val borrowedRemainingMinor: Long,
        val netRemainingMinor: Long,
        val status: LoanStatus
    ) : LedgerFooterSummary()

    data class SingleDirection(
        val direction: LoanDirection,
        val totalMinor: Long,
        val paidMinor: Long,
        val remainingMinor: Long,
        val status: LoanStatus
    ) : LedgerFooterSummary()
}
