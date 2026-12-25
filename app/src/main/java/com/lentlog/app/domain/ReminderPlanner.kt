package com.lentlog.app.domain

data class ReminderDigest(
    val overdueCount: Int,
    val dueTodayCount: Int,
    val totalActionableMinor: Long,
    val firstBorrowerName: String,
    val lentActionableMinor: Long = totalActionableMinor,
    val borrowedActionableMinor: Long = 0L,
    val firstDirection: LoanDirection = LoanDirection.LENT
) {
    val hasReminders: Boolean get() = overdueCount > 0 || dueTodayCount > 0
}

object ReminderPlanner {
    fun buildDigest(summaries: List<LoanSummary>, todayEpochDay: Long): ReminderDigest? {
        val overdue = summaries.filter { it.status == LoanStatus.OVERDUE }
        val dueToday = summaries.filter {
            it.status == LoanStatus.PENDING && it.loan.dueDateEpochDay == todayEpochDay
        }
        val combined = overdue + dueToday
        if (combined.isEmpty()) return null

        val firstEntry = overdue.minByOrNull { it.loan.dueDateEpochDay ?: Long.MAX_VALUE }
            ?: dueToday.first()

        val lentTotal = combined
            .filter { it.loan.direction == LoanDirection.LENT }
            .fold(0L) { acc, item -> acc + item.remainingMinor }
        val borrowedTotal = combined
            .filter { it.loan.direction == LoanDirection.BORROWED }
            .fold(0L) { acc, item -> acc + item.remainingMinor }

        return ReminderDigest(
            overdueCount = overdue.size,
            dueTodayCount = dueToday.size,
            totalActionableMinor = lentTotal + borrowedTotal,
            firstBorrowerName = firstEntry.loan.personName,
            lentActionableMinor = lentTotal,
            borrowedActionableMinor = borrowedTotal,
            firstDirection = firstEntry.loan.direction
        )
    }
}
