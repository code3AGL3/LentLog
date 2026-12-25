package com.lentlog.app.domain

import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class StatementEntryRow(
    val dateLabel: String,
    val dueLabel: String,
    val lentMinor: Long,
    val paidMinor: Long,
    val balanceMinor: Long,
    val status: LoanStatus,
    val remark: String,
    val direction: LoanDirection = LoanDirection.LENT
)

data class StatementRepaymentRow(
    val dateLabel: String,
    val amountMinor: Long,
    val linkedLoanDateLabel: String,
    val linkedLoanNote: String,
    val note: String,
    val direction: LoanDirection = LoanDirection.LENT
)

data class StatementData(
    val personName: String,
    val currencySymbol: String,
    val generatedDateLabel: String,
    val totalLentMinor: Long,
    val totalReturnedMinor: Long,
    val remainingMinor: Long,
    val status: LoanStatus,
    val entries: List<StatementEntryRow>,
    val repayments: List<StatementRepaymentRow>,
    val totalLentReturnedMinor: Long = totalReturnedMinor,
    val lentRemainingMinor: Long = (totalLentMinor - totalLentReturnedMinor).coerceAtLeast(0L),
    val totalBorrowedMinor: Long = 0L,
    val totalBorrowedPaidMinor: Long = 0L,
    val borrowedRemainingMinor: Long = (totalBorrowedMinor - totalBorrowedPaidMinor).coerceAtLeast(0L),
    val hasLent: Boolean = entries.any { it.direction == LoanDirection.LENT },
    val hasBorrowed: Boolean = entries.any { it.direction == LoanDirection.BORROWED }
) {
    val hasBothDirections: Boolean
        get() = hasLent && hasBorrowed

    /** Positive = owed to you, negative = you owe, zero = settled/even. */
    val netRemainingMinor: Long
        get() = lentRemainingMinor - borrowedRemainingMinor
}

object StatementPdfHelpers {
    private val unsafeFilenameChars = Regex("[^A-Za-z0-9]+")
    private val isoDateFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    /**
     * Produces a safe, readable cache/export filename like `LentLog_Mari_Nair_2026-12-24.pdf`.
     */
    fun sanitizePdfFilename(personName: String, date: LocalDate = LocalDate.now()): String {
        val cleaned = personName.trim()
            .replace(unsafeFilenameChars, "_")
            .trim('_')
            .take(40)
            .ifBlank { "Person" }
        return "LentLog_${cleaned}_${date.format(isoDateFormatter)}.pdf"
    }

    /**
     * Maps a [PersonSummary] into print-ready statement rows and totals,
     * preserving two-way (`LENT` / `BORROWED`) breakdowns when present.
     */
    fun buildStatementData(
        person: PersonSummary,
        currencySymbol: String,
        currentYear: Int,
        generatedDateLabel: String
    ): StatementData {
        val entryRows = person.entries.map { entry ->
            StatementEntryRow(
                dateLabel = DateUtils.formatEpochDay(entry.loan.lentDateEpochDay, currentYear),
                dueLabel = entry.loan.dueDateEpochDay?.let { due ->
                    DateUtils.formatEpochDay(due, currentYear)
                } ?: "—",
                lentMinor = entry.loan.amountMinor,
                paidMinor = entry.totalReturnedMinor,
                balanceMinor = entry.remainingMinor,
                status = entry.status,
                remark = entry.loan.note.trim().ifBlank { "—" },
                direction = entry.loan.direction
            )
        }

        val repaymentRows = person.repayments.map { item ->
            StatementRepaymentRow(
                dateLabel = DateUtils.formatEpochDay(item.repayment.dateEpochDay, currentYear),
                amountMinor = item.repayment.amountMinor,
                linkedLoanDateLabel = DateUtils.formatEpochDay(item.loan.lentDateEpochDay, currentYear),
                linkedLoanNote = item.loan.note.trim(),
                note = item.repayment.note.trim(),
                direction = item.loan.direction
            )
        }

        return StatementData(
            personName = person.displayName,
            currencySymbol = currencySymbol,
            generatedDateLabel = generatedDateLabel,
            totalLentMinor = person.totalLentMinor,
            totalReturnedMinor = person.totalReturnedMinor,
            remainingMinor = person.remainingMinor,
            status = person.status,
            entries = entryRows,
            repayments = repaymentRows,
            totalLentReturnedMinor = person.totalLentReturnedMinor,
            lentRemainingMinor = person.lentRemainingMinor,
            totalBorrowedMinor = person.totalBorrowedMinor,
            totalBorrowedPaidMinor = person.totalBorrowedPaidMinor,
            borrowedRemainingMinor = person.borrowedRemainingMinor,
            hasLent = person.hasLent,
            hasBorrowed = person.hasBorrowed
        )
    }

    /**
     * Pure JVM pagination planner: given row heights and usable page heights, returns
     * the 0-based page index for each item so both the PDF renderer and unit tests agree.
     */
    fun assignItemsToPages(
        itemHeights: List<Float>,
        firstPageAvailableHeight: Float,
        continuationPageAvailableHeight: Float
    ): List<Int> {
        if (itemHeights.isEmpty()) return emptyList()
        val pages = ArrayList<Int>(itemHeights.size)
        var pageIndex = 0
        var remaining = firstPageAvailableHeight.coerceAtLeast(1f)

        for (rawHeight in itemHeights) {
            val height = rawHeight.coerceAtLeast(0f)
            if (height > remaining && pages.isNotEmpty()) {
                pageIndex += 1
                remaining = continuationPageAvailableHeight.coerceAtLeast(1f)
            }
            pages.add(pageIndex)
            remaining -= height
        }
        return pages
    }
}
