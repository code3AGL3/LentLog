package com.lentlog.app.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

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

data class DashboardTotals(
    val totalPendingMinor: Long,
    val totalReturnedMinor: Long,
    val overdueCount: Int,
    val pendingCount: Int,
    val settledCount: Int
)

object LoanCalculations {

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
