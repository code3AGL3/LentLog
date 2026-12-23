package com.lentlog.app.ui.detail

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.lentlog.app.data.preferences.ThemeMode
import com.lentlog.app.domain.LoanCalculations
import com.lentlog.app.domain.LoanRecord
import com.lentlog.app.domain.RepaymentRecord
import com.lentlog.app.ui.theme.LentLogTheme
import java.time.LocalDate

private val previewToday = LocalDate.of(2026, 12, 22).toEpochDay()

private fun sampleDetailUiState(): LoanDetailUiState {
    val summary = LoanCalculations.calculateLoanSummary(
        loan = LoanRecord(
            id = 1L,
            personName = "Aarav Mehta",
            amountMinor = 1500000L,
            lentDateEpochDay = previewToday - 20,
            dueDateEpochDay = previewToday + 5,
            note = "Security deposit for short trip",
            createdAtEpochMillis = 1L
        ),
        repayments = listOf(
            RepaymentRecord(
                id = 10L,
                loanId = 1L,
                amountMinor = 500000L,
                dateEpochDay = previewToday - 10,
                note = "Bank transfer",
                createdAtEpochMillis = 2L
            ),
            RepaymentRecord(
                id = 11L,
                loanId = 1L,
                amountMinor = 250000L,
                dateEpochDay = previewToday - 3,
                note = "UPI",
                createdAtEpochMillis = 3L
            )
        ),
        todayEpochDay = previewToday
    )

    return LoanDetailUiState(
        summary = summary,
        currencySymbol = "₹",
        borrowerSuggestions = listOf("Aarav Mehta", "Priya Nair"),
        todayEpochDay = previewToday,
        isLoading = false
    )
}

@Preview(name = "Detail - Light", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun LoanDetailLightPreview() {
    LentLogTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
        LoanDetailScreen(
            uiState = sampleDetailUiState(),
            onNavigateBack = {},
            onUpdateLoan = { _, _, _, _, _ -> },
            onDeleteLoan = {},
            onSaveRepayment = { _, _, _, _ -> },
            onDeleteRepayment = {}
        )
    }
}

@Preview(name = "Detail - Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun LoanDetailDarkPreview() {
    LentLogTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
        LoanDetailScreen(
            uiState = sampleDetailUiState(),
            onNavigateBack = {},
            onUpdateLoan = { _, _, _, _, _ -> },
            onDeleteLoan = {},
            onSaveRepayment = { _, _, _, _ -> },
            onDeleteRepayment = {}
        )
    }
}
