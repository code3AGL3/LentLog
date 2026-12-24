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

/**
 * Mari's 3-entry example:
 * - 19 Dec: Lent ₹5,000, Paid ₹5,000 -> Bal NIL (Settled)
 * - 21 Dec: Lent ₹1,300, Paid ₹1,000 -> Bal ₹300 (Pending)
 * - 23 Dec: Lent ₹1,000, Paid ₹0     -> Bal ₹1,000 (Pending)
 * Total: Lent ₹7,300 | Paid ₹6,000 | Balance ₹1,300 (Pending)
 */
private fun sampleMariThreeEntries(): PersonSummary {
    val dec19 = LoanCalculations.calculateLoanSummary(
        loan = LoanRecord(
            id = 1L,
            personName = "Mari",
            amountMinor = 500000L,
            lentDateEpochDay = LocalDate.of(2026, 12, 19).toEpochDay(),
            dueDateEpochDay = null,
            note = "House rent",
            createdAtEpochMillis = 1_000L
        ),
        repayments = listOf(
            RepaymentRecord(
                id = 101L,
                loanId = 1L,
                amountMinor = 500000L,
                dateEpochDay = LocalDate.of(2026, 12, 20).toEpochDay(),
                note = "UPI full return",
                createdAtEpochMillis = 4_000L
            )
        ),
        todayEpochDay = previewToday
    )

    val dec21 = LoanCalculations.calculateLoanSummary(
        loan = LoanRecord(
            id = 2L,
            personName = "Mari",
            amountMinor = 130000L,
            lentDateEpochDay = LocalDate.of(2026, 12, 21).toEpochDay(),
            dueDateEpochDay = LocalDate.of(2026, 12, 29).toEpochDay(),
            note = "Sons birthday",
            createdAtEpochMillis = 2_000L
        ),
        repayments = listOf(
            RepaymentRecord(
                id = 102L,
                loanId = 2L,
                amountMinor = 100000L,
                dateEpochDay = LocalDate.of(2026, 12, 22).toEpochDay(),
                note = "Cash",
                createdAtEpochMillis = 5_000L
            )
        ),
        todayEpochDay = previewToday
    )

    val dec23 = LoanCalculations.calculateLoanSummary(
        loan = LoanRecord(
            id = 3L,
            personName = "Mari",
            amountMinor = 100000L,
            lentDateEpochDay = LocalDate.of(2026, 12, 23).toEpochDay(),
            dueDateEpochDay = null,
            note = "Groceries",
            createdAtEpochMillis = 3_000L
        ),
        repayments = emptyList(),
        todayEpochDay = previewToday
    )

    return LoanCalculations.groupByPerson(listOf(dec19, dec21, dec23)).first()
}

private fun sampleMariUnpaidEntries() = sampleMariThreeEntries().unpaidEntriesOldestFirst

@Preview(
    name = "Person Ledger 360dp - Light",
    showBackground = true,
    widthDp = 360,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun PersonLedger360LightPreview() {
    LentLogTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
        PersonLedgerScreen(
            uiState = PersonLedgerUiState(
                person = sampleMariThreeEntries(),
                currencySymbol = "₹",
                borrowerSuggestions = listOf("Mari", "Rohan Kulkarni"),
                todayEpochDay = previewToday,
                isLoading = false
            ),
            onNavigateBack = {},
            onSaveLoan = { _, _, _, _, _, _, _ -> },
            onDeleteLoan = {},
            onSaveRepayment = { _, _, _, _, _ -> },
            onSaveSplitRepayments = { _, _, _ -> },
            onDeleteRepayment = {}
        )
    }
}

@Preview(
    name = "Person Ledger 412dp - Light",
    showBackground = true,
    widthDp = 412,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun PersonLedger412LightPreview() {
    LentLogTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
        PersonLedgerScreen(
            uiState = PersonLedgerUiState(
                person = sampleMariThreeEntries(),
                currencySymbol = "₹",
                borrowerSuggestions = listOf("Mari", "Rohan Kulkarni"),
                todayEpochDay = previewToday,
                isLoading = false
            ),
            onNavigateBack = {},
            onSaveLoan = { _, _, _, _, _, _, _ -> },
            onDeleteLoan = {},
            onSaveRepayment = { _, _, _, _, _ -> },
            onSaveSplitRepayments = { _, _, _ -> },
            onDeleteRepayment = {}
        )
    }
}

@Preview(
    name = "Person Ledger 360dp - Dark",
    showBackground = true,
    widthDp = 360,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun PersonLedgerDarkPreview() {
    LentLogTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
        PersonLedgerScreen(
            uiState = PersonLedgerUiState(
                person = sampleMariThreeEntries(),
                currencySymbol = "₹",
                borrowerSuggestions = listOf("Mari", "Rohan Kulkarni"),
                todayEpochDay = previewToday,
                isLoading = false
            ),
            onNavigateBack = {},
            onSaveLoan = { _, _, _, _, _, _, _ -> },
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
