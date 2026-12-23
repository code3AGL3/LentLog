package com.lentlog.app.ui.detail

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lentlog.app.data.preferences.ThemeMode
import com.lentlog.app.domain.LoanCalculations
import com.lentlog.app.domain.LoanRecord
import com.lentlog.app.domain.PersonSummary
import com.lentlog.app.domain.RepaymentRecord
import com.lentlog.app.ui.editor.RecordRepaymentSheetContent
import com.lentlog.app.ui.theme.LentLogTheme
import java.time.LocalDate

private val previewToday = LocalDate.of(2026, 12, 23).toEpochDay()

private fun sampleMariPerson(): PersonSummary {
    val dec22 = LoanCalculations.calculateLoanSummary(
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
                id = 10L,
                loanId = 1L,
                amountMinor = 100000L,
                dateEpochDay = LocalDate.of(2026, 12, 23).toEpochDay(),
                note = "UPI transfer",
                createdAtEpochMillis = 3_000L
            )
        ),
        todayEpochDay = previewToday
    )

    val dec23 = LoanCalculations.calculateLoanSummary(
        loan = LoanRecord(
            id = 2L,
            personName = "Mari",
            amountMinor = 50000L, // ₹500
            lentDateEpochDay = LocalDate.of(2026, 12, 23).toEpochDay(),
            dueDateEpochDay = null,
            note = "More for Sons birthday",
            createdAtEpochMillis = 2_000L
        ),
        repayments = emptyList(),
        todayEpochDay = previewToday
    )

    return LoanCalculations.groupByPerson(listOf(dec22, dec23)).first()
}

private fun sampleMariUnpaidEntries() = listOf(
    LoanCalculations.calculateLoanSummary(
        loan = LoanRecord(
            id = 1L,
            personName = "Mari",
            amountMinor = 100000L,
            lentDateEpochDay = LocalDate.of(2026, 12, 22).toEpochDay(),
            dueDateEpochDay = LocalDate.of(2026, 12, 29).toEpochDay(),
            note = "Sons birthday",
            createdAtEpochMillis = 1_000L
        ),
        repayments = emptyList(),
        todayEpochDay = previewToday
    ),
    LoanCalculations.calculateLoanSummary(
        loan = LoanRecord(
            id = 2L,
            personName = "Mari",
            amountMinor = 50000L,
            lentDateEpochDay = LocalDate.of(2026, 12, 23).toEpochDay(),
            dueDateEpochDay = null,
            note = "More for Sons birthday",
            createdAtEpochMillis = 2_000L
        ),
        repayments = emptyList(),
        todayEpochDay = previewToday
    )
)

@Preview(name = "Person Ledger - Light", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun PersonLedgerLightPreview() {
    LentLogTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
        PersonLedgerScreen(
            uiState = PersonLedgerUiState(
                person = sampleMariPerson(),
                currencySymbol = "₹",
                borrowerSuggestions = listOf("Mari", "Rohan Kulkarni"),
                todayEpochDay = previewToday,
                isLoading = false
            ),
            onNavigateBack = {},
            onSaveLoan = { _, _, _, _, _, _ -> },
            onDeleteLoan = {},
            onSaveRepayment = { _, _, _, _, _ -> },
            onSaveSplitRepayments = { _, _, _ -> },
            onDeleteRepayment = {}
        )
    }
}

@Preview(name = "Person Ledger - Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PersonLedgerDarkPreview() {
    LentLogTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
        PersonLedgerScreen(
            uiState = PersonLedgerUiState(
                person = sampleMariPerson(),
                currencySymbol = "₹",
                borrowerSuggestions = listOf("Mari", "Rohan Kulkarni"),
                todayEpochDay = previewToday,
                isLoading = false
            ),
            onNavigateBack = {},
            onSaveLoan = { _, _, _, _, _, _ -> },
            onDeleteLoan = {},
            onSaveRepayment = { _, _, _, _, _ -> },
            onSaveSplitRepayments = { _, _, _ -> },
            onDeleteRepayment = {}
        )
    }
}

@Preview(
    name = "Record Return Sheet - Keyboard Height",
    showBackground = true,
    heightDp = 360,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun RecordRepaymentKeyboardHeightPreview() {
    LentLogTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp)
            ) {
                RecordRepaymentSheetContent(
                    personName = "Mari",
                    currencySymbol = "₹",
                    unpaidEntries = sampleMariUnpaidEntries(),
                    dateEpochDay = previewToday,
                    onOpenDatePicker = {},
                    onDismiss = {},
                    onSaveSingle = { _, _, _, _, _ -> },
                    onSaveSplit = { _, _, _ -> }
                )
            }
        }
    }
}
