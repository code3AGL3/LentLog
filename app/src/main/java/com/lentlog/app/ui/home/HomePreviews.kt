package com.lentlog.app.ui.home

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.lentlog.app.data.preferences.ThemeMode
import com.lentlog.app.domain.LoanCalculations
import com.lentlog.app.domain.LoanRecord
import com.lentlog.app.domain.LoanStatus
import com.lentlog.app.domain.RepaymentRecord
import com.lentlog.app.ui.theme.LentLogTheme
import java.time.LocalDate

private val previewToday = LocalDate.of(2026, 12, 23).toEpochDay()

private fun sampleHomeUiState(filter: LoanStatus = LoanStatus.PENDING): HomeUiState {
    val mariDec22 = LoanCalculations.calculateLoanSummary(
        loan = LoanRecord(
            id = 1L,
            personName = "Mari",
            amountMinor = 100000L, // ₹1,000
            lentDateEpochDay = LocalDate.of(2026, 12, 22).toEpochDay(),
            dueDateEpochDay = LocalDate.of(2026, 12, 29).toEpochDay(),
            note = "Sons birthday",
            createdAtEpochMillis = 1_000L
        ),
        repayments = listOf(
            RepaymentRecord(
                id = 11L,
                loanId = 1L,
                amountMinor = 100000L,
                dateEpochDay = LocalDate.of(2026, 12, 23).toEpochDay(),
                note = "UPI",
                createdAtEpochMillis = 3_000L
            )
        ),
        todayEpochDay = previewToday
    )

    val mariDec23 = LoanCalculations.calculateLoanSummary(
        loan = LoanRecord(
            id = 2L,
            personName = "mari ",
            amountMinor = 50000L, // ₹500
            lentDateEpochDay = LocalDate.of(2026, 12, 23).toEpochDay(),
            dueDateEpochDay = null,
            note = "More for Sons birthday",
            createdAtEpochMillis = 2_000L
        ),
        repayments = emptyList(),
        todayEpochDay = previewToday
    )

    val rohan = LoanCalculations.calculateLoanSummary(
        loan = LoanRecord(
            id = 3L,
            personName = "Rohan Kulkarni",
            amountMinor = 800000L, // ₹8,000
            lentDateEpochDay = previewToday - 30,
            dueDateEpochDay = previewToday - 5,
            note = "Bike service",
            createdAtEpochMillis = 4_000L
        ),
        repayments = emptyList(),
        todayEpochDay = previewToday
    )

    val priyaBorrowed = LoanCalculations.calculateLoanSummary(
        loan = LoanRecord(
            id = 4L,
            personName = "Priya",
            amountMinor = 250000L, // ₹2,500
            lentDateEpochDay = previewToday - 7,
            dueDateEpochDay = previewToday + 4,
            note = "Train tickets",
            createdAtEpochMillis = 5_000L,
            direction = com.lentlog.app.domain.LoanDirection.BORROWED
        ),
        repayments = emptyList(),
        todayEpochDay = previewToday
    )

    val all = listOf(mariDec22, mariDec23, rohan, priyaBorrowed)
    val people = LoanCalculations.groupByPerson(all)

    return HomeUiState(
        selectedFilter = filter,
        currencySymbol = "₹",
        totals = LoanCalculations.calculateDashboardTotals(all),
        peopleCounts = LoanCalculations.calculatePeopleFilterCounts(people),
        filteredPeople = LoanCalculations.filterAndSortPeople(people, filter, ""),
        borrowerSuggestions = LoanCalculations.deduplicateBorrowerSuggestions(all),
        todayEpochDay = previewToday,
        isLoading = false
    )
}

@Preview(name = "Home Grouped - Light", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun HomeScreenLightPreview() {
    LentLogTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
        HomeScreen(
            uiState = sampleHomeUiState(LoanStatus.PENDING),
            onSelectFilter = {},
            onSelectDirectionFilter = {},
            onSearchQueryChange = {},
            onOpenPersonLedger = {},
            onOpenSettings = {},
            onSaveLoan = { _, _, _, _, _, _, _ -> },
            onRecordRepayment = { _, _, _, _ -> },
            onRecordSplitRepayments = { _, _, _ -> }
        )
    }
}

@Preview(name = "Home Grouped - Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HomeScreenDarkPreview() {
    LentLogTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
        HomeScreen(
            uiState = sampleHomeUiState(LoanStatus.OVERDUE),
            onSelectFilter = {},
            onSelectDirectionFilter = {},
            onSearchQueryChange = {},
            onOpenPersonLedger = {},
            onOpenSettings = {},
            onSaveLoan = { _, _, _, _, _, _, _ -> },
            onRecordRepayment = { _, _, _, _ -> },
            onRecordSplitRepayments = { _, _, _ -> }
        )
    }
}

@Preview(
    name = "Home Grouped 360dp - AMOLED",
    showBackground = true,
    widthDp = 360,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun HomeScreenAmoledPreview() {
    LentLogTheme(themeMode = ThemeMode.AMOLED, dynamicColor = false) {
        HomeScreen(
            uiState = sampleHomeUiState(LoanStatus.PENDING),
            onSelectFilter = {},
            onSelectDirectionFilter = {},
            onSearchQueryChange = {},
            onOpenPersonLedger = {},
            onOpenSettings = {},
            onSaveLoan = { _, _, _, _, _, _, _ -> },
            onRecordRepayment = { _, _, _, _ -> },
            onRecordSplitRepayments = { _, _, _ -> }
        )
    }
}
