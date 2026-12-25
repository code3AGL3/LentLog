package com.lentlog.app.domain

import java.time.LocalDate
import kotlin.math.abs

enum class ReminderTone(val label: String) {
    FRIENDLY("Friendly"),
    SHORT("Short"),
    FORMAL("Formal")
}

/**
 * Pure Kotlin generator for polite, direction-aware plain-text reminder and balance messages.
 */
object ReminderTemplates {

    /**
     * Returns the calm, direction-aware label for the reminder/note action button
     * inside the top balance card of the person ledger screen.
     */
    fun actionButtonLabel(netRemainingMinor: Long): String = when {
        netRemainingMinor > 0L -> "Send polite reminder"
        netRemainingMinor < 0L -> "Send balance note"
        else -> "Send thank-you note"
    }

    fun generate(
        person: PersonSummary,
        tone: ReminderTone,
        currencySymbol: String,
        todayEpochDay: Long,
        currentYear: Int = LocalDate.ofEpochDay(todayEpochDay).year,
        formatMode: NumberFormatMode = NumberFormatMode.AUTO
    ): String {
        val name = person.displayName.trim().ifBlank { "there" }
        val netMinor = person.netRemainingMinor
        val fmt: (Long) -> String = { amount ->
            MoneyUtils.formatCurrency(amount, currencySymbol, formatMode = formatMode)
        }

        // All settled or evenly balanced — never ask for zero.
        if (netMinor == 0L) {
            val isEvenUnpaid = person.hasAnyUnpaid
            return when (tone) {
                ReminderTone.FRIENDLY -> if (isEvenUnpaid) {
                    "Hi $name, just checking in — our entries currently balance out evenly (${fmt(person.lentRemainingMinor)} each way), so nothing is pending between us right now. Thanks!"
                } else {
                    "Hi $name, thank you so much! Everything between us is now completely settled (${fmt(0L)} pending). Really appreciate it!"
                }
                ReminderTone.SHORT -> if (isEvenUnpaid) {
                    "Hi $name, our accounts are currently even — nothing pending right now. Thanks!"
                } else {
                    "Hi $name, all settled — no balance pending. Thank you!"
                }
                ReminderTone.FORMAL -> if (isEvenUnpaid) {
                    "Hello $name,\n\nThis is a quick confirmation that our current balances offset evenly (net balance: ${fmt(0L)}). No payment is pending at this time.\n\nThank you."
                } else {
                    "Hello $name,\n\nThis is to confirm that all entries between us are fully settled, with no remaining balance pending.\n\nThank you."
                }
            }
        }

        val isOwedToYou = netMinor > 0L
        val absNetText = fmt(abs(netMinor))
        val relevantDirection = if (isOwedToYou) LoanDirection.LENT else LoanDirection.BORROWED
        val relevantDueEpochDay = person.entries
            .asSequence()
            .filter { it.loan.direction == relevantDirection && it.remainingMinor > 0L && it.loan.dueDateEpochDay != null }
            .mapNotNull { it.loan.dueDateEpochDay }
            .minOrNull()

        val dueContext = relevantDueEpochDay?.let { dueDay ->
            val dueFormatted = DateUtils.formatEpochDay(dueDay, currentYear)
            val daysDelta = dueDay - todayEpochDay
            when {
                daysDelta < 0L -> DueContext(
                    dateText = dueFormatted,
                    isOverdue = true,
                    overdueDays = -daysDelta
                )
                daysDelta == 0L -> DueContext(
                    dateText = dueFormatted,
                    isDueToday = true
                )
                else -> DueContext(dateText = dueFormatted)
            }
        }

        val mixedBreakdown = if (person.hasBothUnpaidDirections) {
            "Lent ${fmt(person.lentRemainingMinor)}, borrowed ${fmt(person.borrowedRemainingMinor)}"
        } else {
            null
        }

        return if (isOwedToYou) {
            when (tone) {
                ReminderTone.FRIENDLY -> buildString {
                    append("Hi $name, hope you're doing well! Just a gentle reminder about the $absNetText balance")
                    when {
                        dueContext?.isOverdue == true -> {
                            val d = dueContext.overdueDays
                            append(" that was due on ${dueContext.dateText} ($d ${if (d == 1L) "day" else "days"} ago)")
                        }
                        dueContext?.isDueToday == true -> append(" due today (${dueContext.dateText})")
                        dueContext != null -> append(" due on ${dueContext.dateText}")
                    }
                    if (mixedBreakdown != null) {
                        append(" ($mixedBreakdown)")
                    }
                    append(". Whenever it's convenient, please let me know. Thanks!")
                }
                ReminderTone.SHORT -> buildString {
                    append("Hi $name, quick reminder: $absNetText pending")
                    when {
                        dueContext?.isOverdue == true -> append(" (overdue since ${dueContext.dateText})")
                        dueContext?.isDueToday == true -> append(" (due today)")
                        dueContext != null -> append(" (due ${dueContext.dateText})")
                    }
                    append(". Thanks!")
                }
                ReminderTone.FORMAL -> buildString {
                    append("Hello $name,\n\n")
                    append("This is a polite reminder regarding the pending balance of $absNetText owed to me")
                    when {
                        dueContext?.isOverdue == true -> append(", which was due on ${dueContext.dateText} and is now overdue")
                        dueContext?.isDueToday == true -> append(", which is due today (${dueContext.dateText})")
                        dueContext != null -> append(", due on ${dueContext.dateText}")
                    }
                    append(".")
                    if (mixedBreakdown != null) {
                        append(" (Breakdown: $mixedBreakdown.)")
                    }
                    append("\n\nPlease share an update on when it would be convenient to settle this.\n\nThank you.")
                }
            }
        } else {
            // You owe them (BORROWED) — polite acknowledgement; never ask them to pay you.
            when (tone) {
                ReminderTone.FRIENDLY -> buildString {
                    append("Hi $name, just a quick note so you know I haven't forgotten — I still owe you $absNetText")
                    when {
                        dueContext?.isOverdue == true -> append(" (was due ${dueContext.dateText})")
                        dueContext?.isDueToday == true -> append(" (due today, ${dueContext.dateText})")
                        dueContext != null -> append(" (due ${dueContext.dateText})")
                    }
                    if (mixedBreakdown != null) {
                        append(" ($mixedBreakdown)")
                    }
                    append(". I'll keep you posted and settle it soon. Thanks for your patience!")
                }
                ReminderTone.SHORT -> buildString {
                    append("Hi $name, just confirming I owe you $absNetText")
                    when {
                        dueContext?.isOverdue == true -> append(" (was due ${dueContext.dateText})")
                        dueContext?.isDueToday == true -> append(" (due today)")
                        dueContext != null -> append(" (due ${dueContext.dateText})")
                    }
                    append(". Will update you soon!")
                }
                ReminderTone.FORMAL -> buildString {
                    append("Hello $name,\n\n")
                    append("I am writing to acknowledge the pending balance of $absNetText that I owe you")
                    when {
                        dueContext?.isOverdue == true -> append(", which was due on ${dueContext.dateText}")
                        dueContext?.isDueToday == true -> append(", which is due today (${dueContext.dateText})")
                        dueContext != null -> append(", due on ${dueContext.dateText}")
                    }
                    append(".")
                    if (mixedBreakdown != null) {
                        append(" (Breakdown: $mixedBreakdown.)")
                    }
                    append("\n\nI will arrange to settle this and keep you updated.\n\nThank you for your patience.")
                }
            }
        }
    }

    private data class DueContext(
        val dateText: String,
        val isOverdue: Boolean = false,
        val isDueToday: Boolean = false,
        val overdueDays: Long = 0L
    )
}
