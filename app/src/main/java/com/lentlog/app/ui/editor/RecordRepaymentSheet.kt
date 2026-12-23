package com.lentlog.app.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lentlog.app.domain.DateUtils
import com.lentlog.app.domain.LoanCalculations
import com.lentlog.app.domain.LoanSummary
import com.lentlog.app.domain.MoneyUtils
import com.lentlog.app.domain.RepaymentAllocation
import com.lentlog.app.domain.RepaymentRecord
import com.lentlog.app.ui.theme.LentLogColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordRepaymentSheet(
    personName: String,
    currencySymbol: String,
    unpaidEntries: List<LoanSummary>,
    initialLoanId: Long? = null,
    editingRepayment: RepaymentRecord? = null,
    editingLoanSummary: LoanSummary? = null,
    onDismiss: () -> Unit,
    onSaveSingle: (
        repaymentId: Long?,
        loanId: Long,
        amountMinor: Long,
        dateEpochDay: Long,
        note: String
    ) -> Unit,
    onSaveSplit: (
        allocations: List<RepaymentAllocation>,
        dateEpochDay: Long,
        note: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val today = remember { DateUtils.todayEpochDay() }
    var showDatePicker by remember { mutableStateOf(false) }

    var dateEpochDay by rememberSaveable(editingRepayment?.id, initialLoanId) {
        mutableLongStateOf(editingRepayment?.dateEpochDay ?: today)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        // Handle navigation bar + IME union explicitly once inside content to avoid double-padding or clipping.
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        RecordRepaymentSheetContent(
            personName = personName,
            currencySymbol = currencySymbol,
            unpaidEntries = unpaidEntries,
            initialLoanId = initialLoanId,
            editingRepayment = editingRepayment,
            editingLoanSummary = editingLoanSummary,
            dateEpochDay = dateEpochDay,
            onOpenDatePicker = { showDatePicker = true },
            onDismiss = onDismiss,
            onSaveSingle = onSaveSingle,
            onSaveSplit = onSaveSplit,
            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
        )
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.epochDayToPickerMillis(dateEpochDay)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            dateEpochDay = DateUtils.pickerMillisToEpochDay(millis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

private const val AUTO_SPLIT_SENTINEL = -1L

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RecordRepaymentSheetContent(
    personName: String,
    currencySymbol: String,
    unpaidEntries: List<LoanSummary>,
    initialLoanId: Long? = null,
    editingRepayment: RepaymentRecord? = null,
    editingLoanSummary: LoanSummary? = null,
    dateEpochDay: Long = DateUtils.todayEpochDay(),
    onOpenDatePicker: () -> Unit,
    onDismiss: () -> Unit,
    onSaveSingle: (
        repaymentId: Long?,
        loanId: Long,
        amountMinor: Long,
        dateEpochDay: Long,
        note: String
    ) -> Unit,
    onSaveSplit: (
        allocations: List<RepaymentAllocation>,
        dateEpochDay: Long,
        note: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val isEditing = editingRepayment != null
    val orderedUnpaid = remember(unpaidEntries) {
        unpaidEntries
            .filter { it.remainingMinor > 0L }
            .sortedWith(
                compareBy<LoanSummary> { it.loan.lentDateEpochDay }
                    .thenBy { it.loan.createdAtEpochMillis }
                    .thenBy { it.loan.id }
            )
    }

    val defaultTargetLoanId = remember(isEditing, editingRepayment?.id, initialLoanId, orderedUnpaid) {
        when {
            isEditing -> editingRepayment!!.loanId
            initialLoanId != null && orderedUnpaid.any { it.loan.id == initialLoanId } -> initialLoanId
            else -> orderedUnpaid.firstOrNull()?.loan?.id ?: AUTO_SPLIT_SENTINEL
        }
    }

    var selectedTargetId by rememberSaveable(editingRepayment?.id, initialLoanId) {
        mutableLongStateOf(defaultTargetLoanId)
    }
    var amountText by rememberSaveable(editingRepayment?.id) {
        mutableStateOf(
            editingRepayment?.let { MoneyUtils.minorToPlainInput(it.amountMinor) }.orEmpty()
        )
    }
    var note by rememberSaveable(editingRepayment?.id) {
        mutableStateOf(editingRepayment?.note.orEmpty())
    }
    var amountError by remember { mutableStateOf<String?>(null) }

    val canChooseTarget = !isEditing && orderedUnpaid.size > 1
    val isAutoSplit = !isEditing && canChooseTarget && selectedTargetId == AUTO_SPLIT_SENTINEL

    val selectedEntry = remember(isEditing, editingLoanSummary, orderedUnpaid, selectedTargetId) {
        if (isEditing) {
            editingLoanSummary
        } else {
            orderedUnpaid.firstOrNull { it.loan.id == selectedTargetId } ?: orderedUnpaid.firstOrNull()
        }
    }

    val totalUnpaidMinor = remember(orderedUnpaid) {
        orderedUnpaid.fold(0L) { acc, item -> acc + item.remainingMinor }
    }

    val maxAllowedMinor = remember(isEditing, editingRepayment, editingLoanSummary, isAutoSplit, totalUnpaidMinor, selectedEntry) {
        when {
            isEditing && editingLoanSummary != null -> LoanCalculations.maxAllowedRepaymentMinor(
                loanAmountMinor = editingLoanSummary.loan.amountMinor,
                existingRepayments = editingLoanSummary.repayments,
                editingRepaymentId = editingRepayment?.id
            )
            isAutoSplit -> totalUnpaidMinor
            selectedEntry != null -> selectedEntry.remainingMinor
            else -> 0L
        }
    }

    val parsedPreviewAmount = remember(amountText) {
        MoneyUtils.parseToMinorUnits(amountText)
    }

    val splitPreview = remember(isAutoSplit, parsedPreviewAmount, orderedUnpaid, totalUnpaidMinor) {
        if (isAutoSplit && parsedPreviewAmount != null && parsedPreviewAmount in 1L..totalUnpaidMinor) {
            LoanCalculations.allocateOldestFirst(orderedUnpaid, parsedPreviewAmount)
        } else {
            emptyList()
        }
    }

    val entryById = remember(orderedUnpaid) {
        orderedUnpaid.associateBy { it.loan.id }
    }

    val exceedsSingleCanSplit = !isEditing &&
        !isAutoSplit &&
        canChooseTarget &&
        parsedPreviewAmount != null &&
        parsedPreviewAmount > maxAllowedMinor &&
        parsedPreviewAmount <= totalUnpaidMinor

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 16.dp)
    ) {
        // Scrollable form body shrinks cleanly when the soft keyboard is visible.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = if (isEditing) "Edit return" else "Record return",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = buildString {
                    append("From $personName")
                    if (isEditing && editingLoanSummary != null) {
                        append(" · ${DateUtils.formatEpochDay(editingLoanSummary.loan.lentDateEpochDay)} loan")
                    }
                    append(" · up to ${MoneyUtils.formatCurrency(maxAllowedMinor, currencySymbol)}")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (canChooseTarget) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Apply to",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    orderedUnpaid.forEach { entry ->
                        val selected = selectedTargetId == entry.loan.id
                        val dateLabel = DateUtils.formatEpochDay(entry.loan.lentDateEpochDay)
                        val amountLabel = MoneyUtils.formatCurrency(entry.remainingMinor, currencySymbol)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedTargetId = entry.loan.id
                                amountError = null
                            },
                            label = {
                                Text(
                                    text = "$dateLabel · $amountLabel",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                            },
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                    FilterChip(
                        selected = isAutoSplit,
                        onClick = {
                            selectedTargetId = AUTO_SPLIT_SENTINEL
                            amountError = null
                        },
                        label = {
                            Text(
                                text = "Auto-split oldest first",
                                maxLines = 1,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = amountText,
                onValueChange = { raw ->
                    amountText = raw.filter { it.isDigit() || it == '.' }
                    amountError = null
                },
                label = { Text("Amount returned") },
                placeholder = { Text("0") },
                prefix = {
                    Text(
                        text = "$currencySymbol ",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium)
                    )
                },
                singleLine = true,
                isError = amountError != null,
                supportingText = amountError?.let { msg -> { Text(msg) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (exceedsSingleCanSplit) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    onClick = {
                        selectedTargetId = AUTO_SPLIT_SENTINEL
                        amountError = null
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "Exceeds this entry. Tap to auto-split oldest first across unpaid entries.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            } else if (splitPreview.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LentLogColors.semantic.settledContainer
                ) {
                    val summaryLine = splitPreview.joinToString(" · ") { allocation ->
                        val dateLabel = entryById[allocation.loanId]?.loan?.lentDateEpochDay
                            ?.let { DateUtils.formatEpochDay(it) }
                            ?: "loan"
                        "${MoneyUtils.formatCurrency(allocation.amountMinor, currencySymbol)} → $dateLabel"
                    }
                    Text(
                        text = "Split: $summaryLine",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = FontWeight.Medium
                        ),
                        color = LentLogColors.semantic.onSettledContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            if (maxAllowedMinor > 0L) {
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssistChip(
                        onClick = {
                            amountText = MoneyUtils.minorToPlainInput(maxAllowedMinor)
                            amountError = null
                        },
                        label = {
                            Text(
                                text = "Full ${MoneyUtils.formatCurrency(maxAllowedMinor, currencySymbol)}",
                                maxLines = 1
                            )
                        }
                    )
                    if (maxAllowedMinor >= 200L) {
                        val half = maxAllowedMinor / 2L
                        AssistChip(
                            onClick = {
                                amountText = MoneyUtils.minorToPlainInput(half)
                                amountError = null
                            },
                            label = {
                                Text(
                                    text = "Half ${MoneyUtils.formatCurrency(half, currencySymbol)}",
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedButton(
                onClick = onOpenDatePicker,
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarToday,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Date returned",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = DateUtils.formatEpochDayFull(dateEpochDay),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                placeholder = { Text("UPI, cash, bank transfer…") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(12.dp))

        // Pinned action row guaranteed never to be clipped or squished above the keyboard.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Text(
                    text = "Cancel",
                    maxLines = 1,
                    softWrap = false
                )
            }

            Button(
                onClick = {
                    val parsed = MoneyUtils.parseToMinorUnits(amountText)
                    when {
                        parsed == null -> amountError = "Enter a valid positive amount"
                        parsed > maxAllowedMinor -> amountError =
                            "Cannot exceed ${MoneyUtils.formatCurrency(maxAllowedMinor, currencySymbol)}"
                        isAutoSplit -> {
                            val allocations = LoanCalculations.allocateOldestFirst(orderedUnpaid, parsed)
                            if (allocations.isEmpty()) {
                                amountError = "No unpaid entries available"
                            } else {
                                onSaveSplit(allocations, dateEpochDay, note.trim())
                            }
                        }
                        else -> {
                            val targetLoanId = if (isEditing) {
                                editingRepayment!!.loanId
                            } else {
                                selectedEntry?.loan?.id
                            }
                            if (targetLoanId == null) {
                                amountError = "No loan entry selected"
                            } else {
                                onSaveSingle(
                                    editingRepayment?.id,
                                    targetLoanId,
                                    parsed,
                                    dateEpochDay,
                                    note.trim()
                                )
                            }
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Text(
                    text = if (isEditing) "Update" else "Save return",
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
