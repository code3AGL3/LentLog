package com.lentlog.app.ui.home

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.lentlog.app.data.preferences.ThemeMode
import com.lentlog.app.domain.DashboardTotals
import com.lentlog.app.domain.LoanCalculations
import com.lentlog.app.domain.LoanRecord
import com.lentlog.app.domain.LoanStatus
import com.lentlog.app.domain.RepaymentRecord
import com.lentlog.app.ui.theme.LentLogTheme
import java.time.LocalDate

private val previewToday = LocalDate.of(2026, 12, 22).toEpochDay()

private fun sampleHomeUiState(filter: LoanStatus = LoanStatus.PENDING): HomeUiState {
    val aarav = LoanCalculations.calculateLoanSummary(
        loan = LoanRecord(
            id = 1L,
            personName = "Aarav Mehta",
            amountMinor = 1500000L, // ₹15,000
            lentDateEpochDay = previewToday - 12,
            dueDateEpochDay = previewToday + 6,
            note = "Camera rental deposit",
            createdAtEpochMillis = 1L
        ),
        repayments = listOf(
            RepaymentRecord(
                id = 11L,
                loanId = 1L,
                amountMinor = 500000L,
                dateEpochDay = previewToday - 4,
                note = "UPI partial",
                createdAtEpochMillis = 2L
            )
        ),
        todayEpochDay = previewToday
    )

    val priya = LoanCalculations.calculateLoanSummary(
        loan = LoanRecord(
            id = 2L,
            personName = "Priya Nair",
            amountMinor = 250000L, // ₹2,500
            lentDateEpochDay = previewToday - 5,
            dueDateEpochDay = null,
            note = "Dinner split",
            createdAtEpochMillis = 3L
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
            createdAtEpochMillis = 4L
        ),
        repayments = emptyList(),
        todayEpochDay = previewToday
    )

    val all = listOf(aarav, priya, rohan)
    return HomeUiState(
        selectedFilter = filter,
        currencySymbol = "₹",
        totals = DashboardTotals(
            totalPendingMinor = 2050000L,
            totalReturnedMinor = 500000L,
            overdueCount = 1,
            pendingCount = 2,
            settledCount = 1
        ),
        filteredLoans = LoanCalculations.filterAndSortLoans(all, filter, ""),
        borrowerSuggestions = listOf("Aarav Mehta", "Priya Nair", "Rohan Kulkarni"),
        todayEpochDay = previewToday,
        isLoading = false
    )
}

@Preview(name = "Home - Light", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun HomeScreenLightPreview() {
    LentLogTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
        HomeScreen(
            uiState = sampleHomeUiState(LoanStatus.PENDING),
            onSelectFilter = {},
            onSearchQueryChange = {},
            onOpenLoanDetail = {},
            onOpenSettings = {},
            onSaveLoan = { _, _, _, _, _, _ -> },
            onDeleteLoan = {},
            onRecordRepayment = { _, _, _, _ -> }
        )
    }
}

@Preview(name = "Home - Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HomeScreenDarkPreview() {
    LentLogTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
        HomeScreen(
            uiState = sampleHomeUiState(LoanStatus.OVERDUE),
            onSelectFilter = {},
            onSearchQueryChange = {},
            onOpenLoanDetail = {},
            onOpenSettings = {},
            onSaveLoan = { _, _, _, _, _, _ -> },
            onDeleteLoan = {},
            onRecordRepayment = { _, _, _, _ -> }
        )
    }
}
