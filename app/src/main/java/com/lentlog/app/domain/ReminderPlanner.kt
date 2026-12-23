package com.lentlog.app.domain

data class ReminderDigest(
    val overdueCount: Int,
    val dueTodayCount: Int,
    val totalActionableMinor: Long,
    val firstBorrowerName: String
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

        val firstBorrower = overdue.minByOrNull { it.loan.dueDateEpochDay ?: Long.MAX_VALUE }?.loan?.personName
            ?: dueToday.first().loan.personName

        return ReminderDigest(
            overdueCount = overdue.size,
            dueTodayCount = dueToday.size,
            totalActionableMinor = combined.fold(0L) { acc, item -> acc + item.remainingMinor },
            firstBorrowerName = firstBorrower
        )
    }
}
