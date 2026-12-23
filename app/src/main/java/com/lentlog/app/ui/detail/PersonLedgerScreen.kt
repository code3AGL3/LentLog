package com.lentlog.app.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lentlog.app.domain.DateUtils
import com.lentlog.app.domain.LoanRecord
import com.lentlog.app.domain.LoanStatus
import com.lentlog.app.domain.LoanSummary
import com.lentlog.app.domain.MoneyUtils
import com.lentlog.app.domain.PersonRepaymentItem
import com.lentlog.app.domain.PersonSummary
import com.lentlog.app.domain.RepaymentAllocation
import com.lentlog.app.domain.RepaymentRecord
import com.lentlog.app.ui.components.ConfirmDeleteDialog
import com.lentlog.app.ui.components.EmptyStateView
import com.lentlog.app.ui.components.OverflowActionMenu
import com.lentlog.app.ui.components.OverflowMenuAction
import com.lentlog.app.ui.components.StatusBadge
import com.lentlog.app.ui.editor.LoanEditorSheet
import com.lentlog.app.ui.editor.RecordRepaymentSheet
import com.lentlog.app.ui.theme.LentLogColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonLedgerScreen(
    uiState: PersonLedgerUiState,
    onNavigateBack: () -> Unit,
    onSaveLoan: (
        id: Long?,
        personName: String,
        amountMinor: Long,
        lentDateEpochDay: Long,
        dueDateEpochDay: Long?,
        note: String
    ) -> Unit,
    onDeleteLoan: (Long) -> Unit,
    onSaveRepayment: (
        repaymentId: Long?,
        loanId: Long,
        amountMinor: Long,
        dateEpochDay: Long,
        note: String
    ) -> Unit,
    onSaveSplitRepayments: (
        allocations: List<RepaymentAllocation>,
        dateEpochDay: Long,
        note: String
    ) -> Unit,
    onDeleteRepayment: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(uiState.shouldNavigateBack, uiState.isLoading) {
        if (!uiState.isLoading && uiState.shouldNavigateBack) {
            onNavigateBack()
        }
    }

    var showLoanEditor by remember { mutableStateOf(false) }
    var editingLoanSummary by remember { mutableStateOf<LoanSummary?>(null) }
    var showRepaymentSheet by remember { mutableStateOf(false) }
    var repaymentInitialLoanId by remember { mutableStateOf<Long?>(null) }
    var editingRepaymentItem by remember { mutableStateOf<PersonRepaymentItem?>(null) }
    var viewingEntryId by remember { mutableStateOf<Long?>(null) }
    var deletingLoan by remember { mutableStateOf<LoanSummary?>(null) }
    var deletingRepaymentItem by remember { mutableStateOf<PersonRepaymentItem?>(null) }

    val person = uiState.person
    val viewingEntry = remember(person, viewingEntryId) {
        viewingEntryId?.let { id -> person?.entries?.firstOrNull { it.loan.id == id } }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = person?.displayName ?: "Ledger",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        if (person == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                if (!uiState.isLoading) {
                    Text(
                        text = "No entries found",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 36.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "person_summary") {
                    PersonLedgerSummaryCard(
                        person = person,
                        currencySymbol = uiState.currencySymbol,
                        onAddEntry = {
                            editingLoanSummary = null
                            showLoanEditor = true
                        },
                        onRecordReturn = {
                            editingRepaymentItem = null
                            repaymentInitialLoanId = person.unpaidEntriesOldestFirst.firstOrNull()?.loan?.id
                            showRepaymentSheet = true
                        }
                    )
                }

                item(key = "table_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Entries",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${person.entryCount} ${if (person.entryCount == 1) "entry" else "entries"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item(key = "ledger_table") {
                    PersonLedgerTable(
                        person = person,
                        currencySymbol = uiState.currencySymbol,
                        todayEpochDay = uiState.todayEpochDay,
                        onRowClick = { entry -> viewingEntryId = entry.loan.id },
                        onRecordReturnForEntry = { entry ->
                            editingRepaymentItem = null
                            repaymentInitialLoanId = entry.loan.id
                            showRepaymentSheet = true
                        },
                        onEditEntry = { entry ->
                            editingLoanSummary = entry
                            showLoanEditor = true
                        },
                        onViewEntryRepayments = { entry ->
                            viewingEntryId = entry.loan.id
                        },
                        onDeleteEntry = { entry -> deletingLoan = entry }
                    )
                }

                item(key = "repayment_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Repayment history",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${person.repayments.size} ${
                                if (person.repayments.size == 1) "return" else "returns"
                            }",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (person.repayments.isEmpty()) {
                    item(key = "empty_repayments") {
                        EmptyStateView(
                            icon = Icons.Rounded.History,
                            title = "No returns recorded yet",
                            subtitle = "Use \"Record return\" to apply a payment to a specific entry or split oldest first."
                        )
                    }
                } else {
                    items(
                        items = person.repayments,
                        key = { "rep_${it.repayment.id}" }
                    ) { item ->
                        PersonRepaymentRow(
                            item = item,
                            currencySymbol = uiState.currencySymbol,
                            onEdit = {
                                editingRepaymentItem = item
                                repaymentInitialLoanId = item.loan.id
                                showRepaymentSheet = true
                            },
                            onDelete = { deletingRepaymentItem = item }
                        )
                    }
                }
            }
        }
    }

    if (showLoanEditor && person != null) {
        val editing = editingLoanSummary
        LoanEditorSheet(
            currencySymbol = uiState.currencySymbol,
            borrowerSuggestions = uiState.borrowerSuggestions,
            editingLoan = editing?.loan,
            initialPersonName = if (editing == null) person.displayName else "",
            existingReturnedMinor = editing?.totalReturnedMinor ?: 0L,
            onDismiss = {
                showLoanEditor = false
                editingLoanSummary = null
            },
            onSave = { id, name, amountMinor, lentDay, dueDay, note ->
                onSaveLoan(id, name, amountMinor, lentDay, dueDay, note)
                showLoanEditor = false
                editingLoanSummary = null
            }
        )
    }

    if (showRepaymentSheet && person != null) {
        val editingItem = editingRepaymentItem
        val editingLoanSummary = editingItem?.let { target ->
            person.entries.firstOrNull { it.loan.id == target.loan.id }
        }
        if (editingItem != null || person.unpaidEntriesOldestFirst.isNotEmpty()) {
            RecordRepaymentSheet(
                personName = person.displayName,
                currencySymbol = uiState.currencySymbol,
                unpaidEntries = person.unpaidEntriesOldestFirst,
                initialLoanId = repaymentInitialLoanId,
                editingRepayment = editingItem?.repayment,
                editingLoanSummary = editingLoanSummary,
                onDismiss = {
                    showRepaymentSheet = false
                    editingRepaymentItem = null
                    repaymentInitialLoanId = null
                },
                onSaveSingle = { id, loanId, amountMinor, dateEpochDay, note ->
                    onSaveRepayment(id, loanId, amountMinor, dateEpochDay, note)
                    showRepaymentSheet = false
                    editingRepaymentItem = null
                    repaymentInitialLoanId = null
                },
                onSaveSplit = { allocations, dateEpochDay, note ->
                    onSaveSplitRepayments(allocations, dateEpochDay, note)
                    showRepaymentSheet = false
                    editingRepaymentItem = null
                    repaymentInitialLoanId = null
                }
            )
        }
    }

    if (viewingEntry != null && person != null) {
        EntryDetailSheet(
            entry = viewingEntry,
            currencySymbol = uiState.currencySymbol,
            todayEpochDay = uiState.todayEpochDay,
            onDismiss = { viewingEntryId = null },
            onRecordReturn = {
                viewingEntryId = null
                editingRepaymentItem = null
                repaymentInitialLoanId = viewingEntry.loan.id
                showRepaymentSheet = true
            },
            onEditLoan = {
                viewingEntryId = null
                editingLoanSummary = viewingEntry
                showLoanEditor = true
            },
            onEditRepayment = { repayment ->
                viewingEntryId = null
                editingRepaymentItem = PersonRepaymentItem(repayment = repayment, loan = viewingEntry.loan)
                repaymentInitialLoanId = viewingEntry.loan.id
                showRepaymentSheet = true
            },
            onDeleteRepayment = { repayment ->
                viewingEntryId = null
                deletingRepaymentItem = PersonRepaymentItem(repayment = repayment, loan = viewingEntry.loan)
            }
        )
    }

    val deleteLoanTarget = deletingLoan
    if (deleteLoanTarget != null) {
        val dateLabel = DateUtils.formatEpochDayFull(deleteLoanTarget.loan.lentDateEpochDay)
        ConfirmDeleteDialog(
            title = "Delete entry?",
            message = "Remove the $dateLabel loan of ${
                MoneyUtils.formatCurrency(deleteLoanTarget.loan.amountMinor, uiState.currencySymbol)
            } and its ${deleteLoanTarget.repayments.size} repayment record(s)? This cannot be undone.",
            onConfirm = {
                onDeleteLoan(deleteLoanTarget.loan.id)
                deletingLoan = null
            },
            onDismiss = { deletingLoan = null }
        )
    }

    val deleteRepaymentTarget = deletingRepaymentItem
    if (deleteRepaymentTarget != null && person != null) {
        val entry = person.entries.firstOrNull { it.loan.id == deleteRepaymentTarget.loan.id }
        val willReopen = entry?.status == LoanStatus.SETTLED
        val loanDateLabel = DateUtils.formatEpochDay(deleteRepaymentTarget.loan.lentDateEpochDay)
        ConfirmDeleteDialog(
            title = "Delete repayment?",
            message = buildString {
                append(
                    "Remove the ${
                        MoneyUtils.formatCurrency(
                            deleteRepaymentTarget.repayment.amountMinor,
                            uiState.currencySymbol
                        )
                    } return for the $loanDateLabel loan?"
                )
                if (willReopen) {
                    append(" That entry will reopen as Pending or Overdue.")
                }
            },
            onConfirm = {
                onDeleteRepayment(deleteRepaymentTarget.repayment.id)
                deletingRepaymentItem = null
            },
            onDismiss = { deletingRepaymentItem = null }
        )
    }
}

@Composable
private fun PersonLedgerSummaryCard(
    person: PersonSummary,
    currencySymbol: String,
    onAddEntry: () -> Unit,
    onRecordReturn: () -> Unit
) {
    val semantic = LentLogColors.semantic
    val isSettled = person.status == LoanStatus.SETTLED
    val isOverdue = person.status == LoanStatus.OVERDUE

    val balanceColor = when (person.status) {
        LoanStatus.SETTLED -> semantic.settled
        LoanStatus.OVERDUE -> semantic.overdue
        LoanStatus.PENDING -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isSettled) "Balance left" else "Balance left",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = MoneyUtils.formatCurrency(person.remainingMinor, currencySymbol),
                        style = MaterialTheme.typography.displaySmall,
                        color = balanceColor
                    )
                }
                StatusBadge(status = person.status)
            }

            Spacer(modifier = Modifier.height(16.dp))

            LinearProgressIndicator(
                progress = { person.repaymentProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = if (isOverdue) semantic.overdue else semantic.settled,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Total lent",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = MoneyUtils.formatCurrency(person.totalLentMinor, currencySymbol),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Total returned",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = MoneyUtils.formatCurrency(person.totalReturnedMinor, currencySymbol),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = semantic.settled
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onAddEntry,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add entry", maxLines = 1, softWrap = false)
                }

                Button(
                    onClick = onRecordReturn,
                    enabled = person.remainingMinor > 0L,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Payments,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Record return",
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

private val DateColWidth: Dp = 74.dp
private val LentColWidth: Dp = 72.dp
private val PaidColWidth: Dp = 72.dp
private val StatusColWidth: Dp = 76.dp
private val MenuColWidth: Dp = 40.dp
private val MinTableWidth: Dp = 460.dp

@Composable
private fun PersonLedgerTable(
    person: PersonSummary,
    currencySymbol: String,
    todayEpochDay: Long,
    onRowClick: (LoanSummary) -> Unit,
    onRecordReturnForEntry: (LoanSummary) -> Unit,
    onEditEntry: (LoanSummary) -> Unit,
    onViewEntryRepayments: (LoanSummary) -> Unit,
    onDeleteEntry: (LoanSummary) -> Unit
) {
    val semantic = LentLogColors.semantic
    val horizontalScrollState = rememberScrollState()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val tableWidth = maxOf(maxWidth, MinTableWidth)

            Column(
                modifier = Modifier
                    .horizontalScroll(horizontalScrollState)
                    .width(tableWidth)
            ) {
                // Header row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(start = 14.dp, end = 4.dp, top = 11.dp, bottom = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TableHeaderText("Date", Modifier.width(DateColWidth))
                    TableHeaderText("Remark", Modifier.weight(1f).padding(end = 8.dp))
                    TableHeaderText("Lent", Modifier.width(LentColWidth), textAlign = TextAlign.End)
                    TableHeaderText("Paid", Modifier.width(PaidColWidth), textAlign = TextAlign.End)
                    TableHeaderText("Status", Modifier.width(StatusColWidth), textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.width(MenuColWidth))
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Data rows
                person.entries.forEachIndexed { index, entry ->
                    val isSettled = entry.status == LoanStatus.SETTLED
                    val isOverdue = entry.status == LoanStatus.OVERDUE

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onRowClick(entry) }
                            .padding(start = 14.dp, end = 4.dp, top = 11.dp, bottom = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.width(DateColWidth)) {
                            Text(
                                text = DateUtils.formatEpochDay(entry.loan.lentDateEpochDay),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            val dueDay = entry.loan.dueDateEpochDay
                            if (dueDay != null && !isSettled) {
                                Text(
                                    text = if (isOverdue) {
                                        "${entry.daysOverdue}d late"
                                    } else {
                                        "Due ${DateUtils.formatEpochDay(dueDay)}"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (isOverdue) {
                                        semantic.overdue
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1
                                )
                            }
                        }

                        Text(
                            text = entry.loan.note.ifBlank { "—" },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (entry.loan.note.isBlank()) {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )

                        Text(
                            text = MoneyUtils.formatCurrency(entry.loan.amountMinor, currencySymbol),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            modifier = Modifier.width(LentColWidth)
                        )

                        Text(
                            text = MoneyUtils.formatCurrency(entry.totalReturnedMinor, currencySymbol),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (entry.totalReturnedMinor > 0L) FontWeight.SemiBold else FontWeight.Normal,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (entry.totalReturnedMinor > 0L) {
                                semantic.settled
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.End,
                            maxLines = 1,
                            modifier = Modifier.width(PaidColWidth)
                        )

                        Box(
                            modifier = Modifier
                                .width(StatusColWidth)
                                .padding(start = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            StatusBadge(status = entry.status)
                        }

                        val rowActions = buildList {
                            if (!isSettled) {
                                add(
                                    OverflowMenuAction(
                                        label = "Record return",
                                        icon = Icons.Rounded.Payments,
                                        onClick = { onRecordReturnForEntry(entry) }
                                    )
                                )
                            }
                            add(
                                OverflowMenuAction(
                                    label = "Edit loan",
                                    icon = Icons.Rounded.Edit,
                                    onClick = { onEditEntry(entry) }
                                )
                            )
                            add(
                                OverflowMenuAction(
                                    label = "View repayments",
                                    icon = Icons.Rounded.Visibility,
                                    onClick = { onViewEntryRepayments(entry) }
                                )
                            )
                            add(
                                OverflowMenuAction(
                                    label = "Delete loan",
                                    icon = Icons.Rounded.DeleteOutline,
                                    destructive = true,
                                    onClick = { onDeleteEntry(entry) }
                                )
                            )
                        }

                        OverflowActionMenu(
                            actions = rowActions,
                            contentDescription = "Actions for ${DateUtils.formatEpochDay(entry.loan.lentDateEpochDay)} loan",
                            modifier = Modifier.width(MenuColWidth)
                        )
                    }

                    if (index < person.entries.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Total footer row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(start = 14.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Total",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.width(DateColWidth)
                    )
                    Text(
                        text = if (person.remainingMinor == 0L) {
                            "All settled"
                        } else {
                            "Left ${MoneyUtils.formatCurrency(person.remainingMinor, currencySymbol)}"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        ),
                        color = when {
                            person.remainingMinor == 0L -> semantic.settled
                            person.overdueCount > 0 -> semantic.overdue
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    )
                    Text(
                        text = MoneyUtils.formatCurrency(person.totalLentMinor, currencySymbol),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        modifier = Modifier.width(LentColWidth)
                    )
                    Text(
                        text = MoneyUtils.formatCurrency(person.totalReturnedMinor, currencySymbol),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = semantic.settled,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        modifier = Modifier.width(PaidColWidth)
                    )
                    Box(
                        modifier = Modifier
                            .width(StatusColWidth + MenuColWidth - 8.dp)
                            .padding(start = 6.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        StatusBadge(status = person.status)
                    }
                }
            }
        }
    }
}

@Composable
private fun TableHeaderText(
    text: String,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Start
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = textAlign,
        maxLines = 1,
        modifier = modifier
    )
}

@Composable
private fun PersonRepaymentRow(
    item: PersonRepaymentItem,
    currencySymbol: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val semantic = LentLogColors.semantic
    val loanDateLabel = DateUtils.formatEpochDay(item.loan.lentDateEpochDay)
    val targetLabel = if (item.loan.note.isNotBlank()) {
        "for $loanDateLabel · ${item.loan.note}"
    } else {
        "for $loanDateLabel loan"
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 6.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${MoneyUtils.formatCurrency(item.repayment.amountMinor, currencySymbol)} returned",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = semantic.settled
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${DateUtils.formatEpochDayFull(item.repayment.dateEpochDay)} · $targetLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.repayment.note.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.repayment.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            OverflowActionMenu(
                contentDescription = "Repayment actions",
                actions = listOf(
                    OverflowMenuAction(
                        label = "Edit",
                        icon = Icons.Rounded.Edit,
                        onClick = onEdit
                    ),
                    OverflowMenuAction(
                        label = "Delete",
                        icon = Icons.Rounded.DeleteOutline,
                        destructive = true,
                        onClick = onDelete
                    )
                )
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EntryDetailSheet(
    entry: LoanSummary,
    currencySymbol: String,
    todayEpochDay: Long,
    onDismiss: () -> Unit,
    onRecordReturn: () -> Unit,
    onEditLoan: () -> Unit,
    onEditRepayment: (RepaymentRecord) -> Unit,
    onDeleteRepayment: (RepaymentRecord) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = LentLogColors.semantic
    val isSettled = entry.status == LoanStatus.SETTLED

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${DateUtils.formatEpochDayFull(entry.loan.lentDateEpochDay)} loan",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    StatusBadge(status = entry.status)
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EntryMetaRow(
                            "Lent",
                            MoneyUtils.formatCurrency(entry.loan.amountMinor, currencySymbol)
                        )
                        EntryMetaRow(
                            "Paid",
                            MoneyUtils.formatCurrency(entry.totalReturnedMinor, currencySymbol),
                            valueColor = semantic.settled
                        )
                        EntryMetaRow(
                            "Balance left",
                            MoneyUtils.formatCurrency(entry.remainingMinor, currencySymbol),
                            valueColor = when (entry.status) {
                                LoanStatus.SETTLED -> semantic.settled
                                LoanStatus.OVERDUE -> semantic.overdue
                                LoanStatus.PENDING -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                        entry.loan.dueDateEpochDay?.let { due ->
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            EntryMetaRow(
                                "Due date",
                                DateUtils.formatEpochDayFull(due) + if (!isSettled) {
                                    " (${DateUtils.formatRelativeDue(due, todayEpochDay)})"
                                } else {
                                    ""
                                }
                            )
                        }
                        if (entry.loan.note.isNotBlank()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Remark",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = entry.loan.note,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Repayments (${entry.repayments.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (entry.repayments.isEmpty()) {
                    Text(
                        text = "No returns recorded against this entry yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    entry.repayments.forEach { repayment ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            tonalElevation = 1.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = DateUtils.formatEpochDayFull(repayment.dateEpochDay),
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (repayment.note.isNotBlank()) {
                                        Text(
                                            text = repayment.note,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = "+${MoneyUtils.formatCurrency(repayment.amountMinor, currencySymbol)}",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = semantic.settled
                                )
                                OverflowActionMenu(
                                    contentDescription = "Repayment actions",
                                    actions = listOf(
                                        OverflowMenuAction(
                                            label = "Edit",
                                            icon = Icons.Rounded.Edit,
                                            onClick = { onEditRepayment(repayment) }
                                        ),
                                        OverflowMenuAction(
                                            label = "Delete",
                                            icon = Icons.Rounded.DeleteOutline,
                                            destructive = true,
                                            onClick = { onDeleteRepayment(repayment) }
                                        )
                                    )
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onEditLoan,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Edit loan", maxLines = 1, softWrap = false)
                }

                if (!isSettled) {
                    Button(
                        onClick = onRecordReturn,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "Record return",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                } else {
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Close", maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun EntryMetaRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = valueColor,
            textAlign = TextAlign.End
        )
    }
}
