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
import com.lentlog.app.domain.LoanDirection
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

/**
 * Stress-test mixed person with 7-digit Indian amounts, full due date including year,
 * long wrapping remark, overdue entry, settled entry, and 0-paid borrowed entry.
 */
private fun sampleMixedLedgerPerson(): PersonSummary {
    val settledEntry = LoanCalculations.calculateLoanSummary(
        loan = LoanRecord(
            id = 11L,
            personName = "Mari",
            amountMinor = 50_000_00L,
            lentDateEpochDay = LocalDate.of(2026, 11, 12).toEpochDay(),
            dueDateEpochDay = LocalDate.of(2026, 11, 30).toEpochDay(),
            note = "Diwali travel tickets settled in full",
            direction = LoanDirection.LENT,
            createdAtEpochMillis = 1_000L
        ),
        repayments = listOf(
            RepaymentRecord(
                id = 201L,
                loanId = 11L,
                amountMinor = 50_000_00L,
                dateEpochDay = LocalDate.of(2026, 11, 28).toEpochDay(),
                note = "Bank transfer",
                createdAtEpochMillis = 2_000L
            )
        ),
        todayEpochDay = previewToday
    )

    val largeLentOverdue = LoanCalculations.calculateLoanSummary(
        loan = LoanRecord(
            id = 12L,
            personName = "Mari",
            amountMinor = 15_50_000_00L, // ₹15,50,000
            lentDateEpochDay = LocalDate.of(2026, 12, 5).toEpochDay(),
            dueDateEpochDay = LocalDate.of(2026, 12, 19).toEpochDay(), // 4d late
            note = "Plot booking token advance and registration expenses shared between both families",
            direction = LoanDirection.LENT,
            createdAtEpochMillis = 3_000L
        ),
        repayments = listOf(
            RepaymentRecord(
                id = 202L,
                loanId = 12L,
                amountMinor = 27_500_00L, // ₹27,500 paid
                dateEpochDay = LocalDate.of(2026, 12, 15).toEpochDay(),
                note = "First NEFT instalment",
                createdAtEpochMillis = 4_000L
            )
        ),
        todayEpochDay = previewToday
    )

    val dec23WithRemark = LoanCalculations.calculateLoanSummary(
        loan = LoanRecord(
            id = 13L,
            personName = "Mari",
            amountMinor = 25_000_00L, // ₹25,000
            lentDateEpochDay = LocalDate.of(2026, 12, 23).toEpochDay(),
            dueDateEpochDay = LocalDate.of(2027, 1, 30).toEpochDay(), // Due 30 Jan 2027
            note = "Car service bill",
            direction = LoanDirection.BORROWED,
            createdAtEpochMillis = 5_000L
        ),
        repayments = emptyList(), // ₹0 paid
        todayEpochDay = previewToday
    )

    val dec24NoRemark = LoanCalculations.calculateLoanSummary(
        loan = LoanRecord(
            id = 14L,
            personName = "Mari",
            amountMinor = 5_000_00L, // ₹5,000
            lentDateEpochDay = LocalDate.of(2026, 12, 24).toEpochDay(),
            dueDateEpochDay = null,
            note = "", // No remark -> should match 23 Dec's height cleanly
            direction = LoanDirection.LENT,
            createdAtEpochMillis = 6_000L
        ),
        repayments = emptyList(),
        todayEpochDay = previewToday
    )

    return LoanCalculations.groupByPerson(
        listOf(settledEntry, largeLentOverdue, dec23WithRemark, dec24NoRemark)
    ).first()
}

private fun sampleMariUnpaidEntries() = sampleMariThreeEntries().unpaidEntriesOldestFirst

@Preview(
    name = "Person Ledger Mixed 360dp - Light",
    showBackground = true,
    widthDp = 360,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun PersonLedgerMixed360LightPreview() {
    LentLogTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
        PersonLedgerScreen(
            uiState = PersonLedgerUiState(
                person = sampleMixedLedgerPerson(),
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
    name = "Person Ledger Mixed 360dp - Dark",
    showBackground = true,
    widthDp = 360,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun PersonLedgerMixed360DarkPreview() {
    LentLogTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
        PersonLedgerScreen(
            uiState = PersonLedgerUiState(
                person = sampleMixedLedgerPerson(),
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
    name = "Person Ledger Mixed 360dp - AMOLED",
    showBackground = true,
    widthDp = 360,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun PersonLedgerMixed360AmoledPreview() {
    LentLogTheme(themeMode = ThemeMode.AMOLED, dynamicColor = false) {
        PersonLedgerScreen(
            uiState = PersonLedgerUiState(
                person = sampleMixedLedgerPerson(),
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
    name = "Person Ledger Mixed 360dp - Font 1.3x",
    showBackground = true,
    widthDp = 360,
    fontScale = 1.3f,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun PersonLedgerMixed360LargeFontPreview() {
    LentLogTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
        PersonLedgerScreen(
            uiState = PersonLedgerUiState(
                person = sampleMixedLedgerPerson(),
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

private fun sampleYouOwePerson(): PersonSummary {
    val borrowed = LoanCalculations.calculateLoanSummary(
        loan = LoanRecord(
            id = 21L,
            personName = "Rohan",
            amountMinor = 4_500_00L,
            lentDateEpochDay = LocalDate.of(2026, 12, 18).toEpochDay(),
            dueDateEpochDay = LocalDate.of(2026, 12, 30).toEpochDay(),
            note = "Dinner split and cab fare",
            direction = LoanDirection.BORROWED,
            createdAtEpochMillis = 1_000L
        ),
        repayments = listOf(
            RepaymentRecord(
                id = 301L,
                loanId = 21L,
                amountMinor = 1_000_00L,
                dateEpochDay = LocalDate.of(2026, 12, 20).toEpochDay(),
                note = "UPI partial",
                createdAtEpochMillis = 2_000L
            )
        ),
        todayEpochDay = previewToday
    )
    return LoanCalculations.groupByPerson(listOf(borrowed)).first()
}

private fun sampleSettledPerson(): PersonSummary {
    val settled = LoanCalculations.calculateLoanSummary(
        loan = LoanRecord(
            id = 31L,
            personName = "Neha",
            amountMinor = 2_000_00L,
            lentDateEpochDay = LocalDate.of(2026, 12, 10).toEpochDay(),
            dueDateEpochDay = LocalDate.of(2026, 12, 18).toEpochDay(),
            note = "Concert tickets",
            direction = LoanDirection.LENT,
            createdAtEpochMillis = 1_000L
        ),
        repayments = listOf(
            RepaymentRecord(
                id = 401L,
                loanId = 31L,
                amountMinor = 2_000_00L,
                dateEpochDay = LocalDate.of(2026, 12, 17).toEpochDay(),
                note = "Paid in full",
                createdAtEpochMillis = 2_000L
            )
        ),
        todayEpochDay = previewToday
    )
    return LoanCalculations.groupByPerson(listOf(settled)).first()
}

@Preview(
    name = "Person Ledger You Owe 360dp - Light",
    showBackground = true,
    widthDp = 360,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun PersonLedgerYouOweLightPreview() {
    LentLogTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
        PersonLedgerScreen(
            uiState = PersonLedgerUiState(
                person = sampleYouOwePerson(),
                currencySymbol = "₹",
                borrowerSuggestions = listOf("Mari", "Rohan"),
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
    name = "Person Ledger You Owe 360dp - Dark",
    showBackground = true,
    widthDp = 360,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun PersonLedgerYouOweDarkPreview() {
    LentLogTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
        PersonLedgerScreen(
            uiState = PersonLedgerUiState(
                person = sampleYouOwePerson(),
                currencySymbol = "₹",
                borrowerSuggestions = listOf("Mari", "Rohan"),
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
    name = "Person Ledger Settled 360dp - Light",
    showBackground = true,
    widthDp = 360,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
private fun PersonLedgerSettledLightPreview() {
    LentLogTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
        PersonLedgerScreen(
            uiState = PersonLedgerUiState(
                person = sampleSettledPerson(),
                currencySymbol = "₹",
                borrowerSuggestions = listOf("Mari", "Neha"),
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
    name = "Person Ledger Settled 360dp - Dark",
    showBackground = true,
    widthDp = 360,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun PersonLedgerSettledDarkPreview() {
    LentLogTheme(themeMode = ThemeMode.DARK, dynamicColor = false) {
        PersonLedgerScreen(
            uiState = PersonLedgerUiState(
                person = sampleSettledPerson(),
                currencySymbol = "₹",
                borrowerSuggestions = listOf("Mari", "Neha"),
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
