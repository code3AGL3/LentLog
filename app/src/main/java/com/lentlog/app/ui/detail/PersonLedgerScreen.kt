package com.lentlog.app.ui.detail

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ShareCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lentlog.app.domain.DateUtils
import com.lentlog.app.domain.LoanCalculations
import com.lentlog.app.domain.LoanStatus
import com.lentlog.app.domain.LoanSummary
import com.lentlog.app.domain.MoneyUtils
import com.lentlog.app.domain.PersonRepaymentItem
import com.lentlog.app.domain.PersonSummary
import com.lentlog.app.domain.RepaymentAllocation
import com.lentlog.app.domain.RepaymentRecord
import com.lentlog.app.domain.StatementPdfHelpers
import com.lentlog.app.ui.components.ConfirmDeleteDialog
import com.lentlog.app.ui.components.EmptyStateView
import com.lentlog.app.ui.components.OverflowActionMenu
import com.lentlog.app.ui.components.OverflowMenuAction
import com.lentlog.app.ui.components.StatusBadge
import com.lentlog.app.ui.editor.LoanEditorSheet
import com.lentlog.app.ui.editor.RecordRepaymentSheet
import com.lentlog.app.ui.theme.LauncherIconManager
import com.lentlog.app.ui.theme.LentLogColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * Shared column layout specification reused across the Entries table header,
 * every entry row, and the Total footer row so vertical alignment never drifts.
 */
private object LedgerTableSpec {
    val CardHorizontalPadding = 8.dp
    val ColumnGap = 4.dp
    const val DateWeight = 0.95f
    const val LentWeight = 0.84f
    const val PaidWeight = 0.84f
    const val BalWeight = 0.84f
    const val StatusWeight = 1.12f
    const val RemarkWeight = 1.31f
    val MenuWidth = 22.dp

    val HeaderFontSize = 9.5.sp
    val CellFontSize = 10.5.sp
    val MinAutoFontSize = 7.5.sp
}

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

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    val currentYear = remember(uiState.todayEpochDay) {
        LocalDate.ofEpochDay(uiState.todayEpochDay).year
    }

    var showLoanEditor by remember { mutableStateOf(false) }
    var editingLoanSummary by remember { mutableStateOf<LoanSummary?>(null) }
    var showRepaymentSheet by remember { mutableStateOf(false) }
    var repaymentInitialLoanId by remember { mutableStateOf<Long?>(null) }
    var editingRepaymentItem by remember { mutableStateOf<PersonRepaymentItem?>(null) }
    var viewingEntryId by remember { mutableStateOf<Long?>(null) }
    var deletingLoan by remember { mutableStateOf<LoanSummary?>(null) }
    var deletingRepaymentItem by remember { mutableStateOf<PersonRepaymentItem?>(null) }
    var sortNewestFirst by rememberSaveable { mutableStateOf(false) }
    var showShareMenu by remember { mutableStateOf(false) }
    var isExportingPdf by remember { mutableStateOf(false) }

    val person = uiState.person
    val viewingEntry = remember(person, viewingEntryId) {
        viewingEntryId?.let { id -> person?.entries?.firstOrNull { it.loan.id == id } }
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val target = person ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        coroutineScope.launch {
            isExportingPdf = true
            try {
                withContext(Dispatchers.IO) {
                    StatementPdfGenerator.writeToUri(
                        context = context,
                        destinationUri = uri,
                        person = target,
                        currencySymbol = uiState.currencySymbol,
                        currentYear = currentYear
                    )
                }
                snackbarHostState.showSnackbar("PDF statement saved.")
            } catch (e: Exception) {
                snackbarHostState.showSnackbar("Could not save PDF: ${e.message ?: "unknown error"}")
            } finally {
                isExportingPdf = false
            }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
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
                    actions = {
                        if (person != null) {
                            Box {
                                IconButton(
                                    onClick = { if (!isExportingPdf) showShareMenu = true },
                                    enabled = !isExportingPdf
                                ) {
                                    if (isExportingPdf) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Share,
                                            contentDescription = "Share or export statement"
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = showShareMenu,
                                    onDismissRequest = { showShareMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Share PDF statement") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.PictureAsPdf,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            showShareMenu = false
                                            coroutineScope.launch {
                                                isExportingPdf = true
                                                try {
                                                    val (_, uri) = withContext(Dispatchers.IO) {
                                                        StatementPdfGenerator.generateToCache(
                                                            context = context,
                                                            person = person,
                                                            currencySymbol = uiState.currencySymbol,
                                                            currentYear = currentYear
                                                        )
                                                    }
                                                    LauncherIconManager.suppressNextExternalLaunch()
                                                    try {
                                                        ShareCompat.IntentBuilder(context)
                                                            .setType("application/pdf")
                                                            .setStream(uri)
                                                            .setSubject("LentLog Statement – ${person.displayName}")
                                                            .setChooserTitle("Share PDF statement")
                                                            .startChooser()
                                                    } catch (_: ActivityNotFoundException) {
                                                        LauncherIconManager.clearSuppress()
                                                        snackbarHostState.showSnackbar("No app available to share PDF")
                                                    }
                                                } catch (e: Exception) {
                                                    LauncherIconManager.clearSuppress()
                                                    snackbarHostState.showSnackbar(
                                                        "Could not create PDF: ${e.message ?: "unknown error"}"
                                                    )
                                                } finally {
                                                    isExportingPdf = false
                                                }
                                            }
                                        }
                                    )

                                    DropdownMenuItem(
                                        text = { Text("Save PDF copy") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.SaveAlt,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            showShareMenu = false
                                            val filename = StatementPdfHelpers.sanitizePdfFilename(
                                                person.displayName,
                                                LocalDate.ofEpochDay(uiState.todayEpochDay)
                                            )
                                            LauncherIconManager.suppressNextExternalLaunch()
                                            try {
                                                savePdfLauncher.launch(filename)
                                            } catch (e: Exception) {
                                                LauncherIconManager.clearSuppress()
                                                coroutineScope.launch {
                                                    snackbarHostState.showSnackbar(
                                                        "Could not open file saver: ${e.message ?: "unavailable"}"
                                                    )
                                                }
                                            }
                                        }
                                    )

                                    DropdownMenuItem(
                                        text = { Text("Share text summary") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Description,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            showShareMenu = false
                                            val shareText = LoanCalculations.formatPersonBalanceSummary(
                                                person = person,
                                                currencySymbol = uiState.currencySymbol,
                                                currentYear = currentYear
                                            )
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, "LentLog Summary – ${person.displayName}")
                                                putExtra(Intent.EXTRA_TEXT, shareText)
                                            }
                                            try {
                                                LauncherIconManager.suppressNextExternalLaunch()
                                                context.startActivity(Intent.createChooser(sendIntent, "Share balance"))
                                            } catch (_: ActivityNotFoundException) {
                                                LauncherIconManager.clearSuppress()
                                                coroutineScope.launch {
                                                    snackbarHostState.showSnackbar("No app available to share this summary")
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    scrollBehavior = scrollBehavior
                )
                HorizontalDivider(
                    color = if (scrollBehavior.state.overlappedFraction > 0.01f) {
                        MaterialTheme.colorScheme.outlineVariant
                    } else {
                        Color.Transparent
                    }
                )
            }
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
                    start = 12.dp,
                    end = 12.dp,
                    top = 8.dp,
                    bottom = 32.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Entries",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "· ${person.entryCount}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (person.entryCount > 1) {
                            Surface(
                                onClick = { sortNewestFirst = !sortNewestFirst },
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SwapVert,
                                        contentDescription = "Toggle entry sort order",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (sortNewestFirst) "Newest first" else "Oldest first",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "ledger_table") {
                    val displayedEntries = remember(person.entries, sortNewestFirst) {
                        if (sortNewestFirst) person.entries.reversed() else person.entries
                    }
                    PersonLedgerTable(
                        person = person,
                        entries = displayedEntries,
                        currencySymbol = uiState.currencySymbol,
                        currentYear = currentYear,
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
                    item(key = "repayments_grouped") {
                        PersonRepaymentsCard(
                            repayments = person.repayments,
                            currencySymbol = uiState.currencySymbol,
                            currentYear = currentYear,
                            onEdit = { item ->
                                editingRepaymentItem = item
                                repaymentInitialLoanId = item.loan.id
                                showRepaymentSheet = true
                            },
                            onDelete = { item -> deletingRepaymentItem = item }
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
            currentYear = currentYear,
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
        val dateLabel = DateUtils.formatEpochDay(deleteLoanTarget.loan.lentDateEpochDay, currentYear)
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
        val loanDateLabel = DateUtils.formatEpochDay(deleteRepaymentTarget.loan.lentDateEpochDay, currentYear)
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

    val balanceColor = when (person.status) {
        LoanStatus.SETTLED -> semantic.settled
        LoanStatus.OVERDUE -> MaterialTheme.colorScheme.onSurface
        LoanStatus.PENDING -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Balance left",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (person.remainingMinor <= 0L) {
                            "NIL"
                        } else {
                            MoneyUtils.formatCurrency(person.remainingMinor, currencySymbol)
                        },
                        style = MaterialTheme.typography.displaySmall,
                        color = balanceColor
                    )
                }
                StatusBadge(status = person.status)
            }

            Spacer(modifier = Modifier.height(14.dp))

            LinearProgressIndicator(
                progress = { person.repaymentProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = semantic.settled,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                gapSize = 0.dp,
                drawStopIndicator = {}
            )

            Spacer(modifier = Modifier.height(12.dp))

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
                        color = if (person.totalReturnedMinor > 0L) {
                            semantic.settled
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onAddEntry,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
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
                    Text(
                        text = "Add entry",
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Button(
                    onClick = onRecordReturn,
                    enabled = person.remainingMinor > 0L,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.CallReceived,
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

@Composable
private fun PersonLedgerTable(
    person: PersonSummary,
    entries: List<LoanSummary>,
    currencySymbol: String,
    currentYear: Int,
    onRowClick: (LoanSummary) -> Unit,
    onRecordReturnForEntry: (LoanSummary) -> Unit,
    onEditEntry: (LoanSummary) -> Unit,
    onViewEntryRepayments: (LoanSummary) -> Unit,
    onDeleteEntry: (LoanSummary) -> Unit
) {
    val semantic = LentLogColors.semantic

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(horizontal = LedgerTableSpec.CardHorizontalPadding, vertical = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(LedgerTableSpec.ColumnGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TableHeaderCell("Date", Modifier.weight(LedgerTableSpec.DateWeight), TextAlign.Start)
                TableHeaderCell("Lent ($currencySymbol)", Modifier.weight(LedgerTableSpec.LentWeight), TextAlign.End)
                TableHeaderCell("Paid ($currencySymbol)", Modifier.weight(LedgerTableSpec.PaidWeight), TextAlign.End)
                TableHeaderCell("Bal ($currencySymbol)", Modifier.weight(LedgerTableSpec.BalWeight), TextAlign.End)
                TableHeaderCell("Status", Modifier.weight(LedgerTableSpec.StatusWeight), TextAlign.Center)
                TableHeaderCell("Remark", Modifier.weight(LedgerTableSpec.RemarkWeight), TextAlign.Start)
                Spacer(modifier = Modifier.width(LedgerTableSpec.MenuWidth))
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Entry rows
            entries.forEachIndexed { index, entry ->
                val isSettled = entry.status == LoanStatus.SETTLED
                val isOverdue = entry.status == LoanStatus.OVERDUE
                val mutedContent = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                val primaryCellColor = if (isSettled) mutedContent else MaterialTheme.colorScheme.onSurface

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onRowClick(entry) }
                        .padding(horizontal = LedgerTableSpec.CardHorizontalPadding, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(LedgerTableSpec.ColumnGap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 1. Date
                    Column(modifier = Modifier.weight(LedgerTableSpec.DateWeight)) {
                        TableCellText(
                            text = DateUtils.formatEpochDay(entry.loan.lentDateEpochDay, currentYear),
                            color = primaryCellColor,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Start
                        )
                        val dueDay = entry.loan.dueDateEpochDay
                        if (dueDay != null && !isSettled) {
                            Text(
                                text = if (isOverdue) {
                                    "${entry.daysOverdue}d late"
                                } else {
                                    "Due ${DateUtils.formatEpochDay(dueDay, currentYear)}"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 8.5.sp,
                                    lineHeight = 10.sp,
                                    letterSpacing = (-0.1).sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (isOverdue) semantic.overdue else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip,
                                autoSize = TextAutoSize.StepBased(
                                    minFontSize = 6.5.sp,
                                    maxFontSize = 8.5.sp,
                                    stepSize = 0.5.sp
                                )
                            )
                        }
                    }

                    // 2. Lent
                    TableCellText(
                        text = MoneyUtils.formatAmount(entry.loan.amountMinor, currencySymbol),
                        color = primaryCellColor,
                        fontWeight = if (isSettled) FontWeight.Normal else FontWeight.Medium,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(LedgerTableSpec.LentWeight)
                    )

                    // 3. Paid
                    TableCellText(
                        text = MoneyUtils.formatAmount(entry.totalReturnedMinor, currencySymbol),
                        color = when {
                            isSettled -> mutedContent
                            entry.totalReturnedMinor > 0L -> semantic.settled
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = if (!isSettled && entry.totalReturnedMinor > 0L) {
                            FontWeight.SemiBold
                        } else {
                            FontWeight.Normal
                        },
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(LedgerTableSpec.PaidWeight)
                    )

                    // 4. Bal (NIL in subtle green when 0)
                    TableCellText(
                        text = if (entry.remainingMinor == 0L) {
                            "NIL"
                        } else {
                            MoneyUtils.formatAmount(entry.remainingMinor, currencySymbol)
                        },
                        color = when {
                            entry.remainingMinor == 0L -> semantic.settled
                            isOverdue -> semantic.overdue
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(LedgerTableSpec.BalWeight)
                    )

                    // 5. Status
                    Box(
                        modifier = Modifier.weight(LedgerTableSpec.StatusWeight),
                        contentAlignment = Alignment.Center
                    ) {
                        StatusBadge(status = entry.status, compact = true)
                    }

                    // 6. Remark
                    Text(
                        text = entry.loan.note.ifBlank { "—" },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = LedgerTableSpec.CellFontSize,
                            lineHeight = 13.sp
                        ),
                        color = when {
                            entry.loan.note.isBlank() -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                            isSettled -> mutedContent
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(LedgerTableSpec.RemarkWeight)
                    )

                    // 7. Trailing overflow menu
                    val rowActions = buildList {
                        if (!isSettled) {
                            add(
                                OverflowMenuAction(
                                    label = "Record return",
                                    icon = Icons.AutoMirrored.Rounded.CallReceived,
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
                        compact = true,
                        contentDescription = "Actions for ${DateUtils.formatEpochDay(entry.loan.lentDateEpochDay, currentYear)} loan",
                        modifier = Modifier.width(LedgerTableSpec.MenuWidth)
                    )
                }

                if (index < entries.lastIndex) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Total footer row (shares exact column weights and trailing menu spacer)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .padding(horizontal = LedgerTableSpec.CardHorizontalPadding, vertical = 11.dp),
                horizontalArrangement = Arrangement.spacedBy(LedgerTableSpec.ColumnGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TableCellText(
                    text = "Total",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.weight(LedgerTableSpec.DateWeight)
                )
                TableCellText(
                    text = MoneyUtils.formatAmount(person.totalLentMinor, currencySymbol),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(LedgerTableSpec.LentWeight)
                )
                TableCellText(
                    text = MoneyUtils.formatAmount(person.totalReturnedMinor, currencySymbol),
                    color = if (person.totalReturnedMinor > 0L) {
                        semantic.settled
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(LedgerTableSpec.PaidWeight)
                )
                TableCellText(
                    text = if (person.remainingMinor == 0L) {
                        "NIL"
                    } else {
                        MoneyUtils.formatAmount(person.remainingMinor, currencySymbol)
                    },
                    color = if (person.remainingMinor == 0L) {
                        semantic.settled
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(LedgerTableSpec.BalWeight)
                )
                Box(
                    modifier = Modifier.weight(LedgerTableSpec.StatusWeight),
                    contentAlignment = Alignment.Center
                ) {
                    StatusBadge(status = person.status, compact = true)
                }
                Spacer(modifier = Modifier.weight(LedgerTableSpec.RemarkWeight))
                Spacer(modifier = Modifier.width(LedgerTableSpec.MenuWidth))
            }
        }
    }
}

@Composable
private fun TableHeaderCell(
    text: String,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Start
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = LedgerTableSpec.HeaderFontSize,
            lineHeight = 12.sp,
            fontWeight = FontWeight.SemiBold
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = textAlign,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        autoSize = TextAutoSize.StepBased(
            minFontSize = 7.5.sp,
            maxFontSize = LedgerTableSpec.HeaderFontSize,
            stepSize = 0.5.sp
        ),
        modifier = modifier
    )
}

@Composable
private fun TableCellText(
    text: String,
    color: Color,
    fontWeight: FontWeight,
    textAlign: TextAlign,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(
            fontSize = LedgerTableSpec.CellFontSize,
            lineHeight = 13.sp,
            fontWeight = fontWeight,
            fontFeatureSettings = "tnum"
        ),
        color = color,
        textAlign = textAlign,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        autoSize = TextAutoSize.StepBased(
            minFontSize = LedgerTableSpec.MinAutoFontSize,
            maxFontSize = LedgerTableSpec.CellFontSize,
            stepSize = 0.5.sp
        ),
        modifier = modifier
    )
}

@Composable
private fun PersonRepaymentsCard(
    repayments: List<PersonRepaymentItem>,
    currencySymbol: String,
    currentYear: Int,
    onEdit: (PersonRepaymentItem) -> Unit,
    onDelete: (PersonRepaymentItem) -> Unit
) {
    val semantic = LentLogColors.semantic

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            repayments.forEachIndexed { index, item ->
                val loanDateLabel = DateUtils.formatEpochDay(item.loan.lentDateEpochDay, currentYear)
                val targetLabel = if (item.loan.note.isNotBlank()) {
                    "for $loanDateLabel · ${item.loan.note}"
                } else {
                    "for $loanDateLabel loan"
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${MoneyUtils.formatCurrency(item.repayment.amountMinor, currencySymbol)} returned",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = semantic.settled
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = "${DateUtils.formatEpochDay(item.repayment.dateEpochDay, currentYear)} · $targetLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.repayment.note.isNotBlank()) {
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
                                onClick = { onEdit(item) }
                            ),
                            OverflowMenuAction(
                                label = "Delete",
                                icon = Icons.Rounded.DeleteOutline,
                                destructive = true,
                                onClick = { onDelete(item) }
                            )
                        )
                    )
                }

                if (index < repayments.lastIndex) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EntryDetailSheet(
    entry: LoanSummary,
    currencySymbol: String,
    todayEpochDay: Long,
    currentYear: Int,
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
                        text = "${DateUtils.formatEpochDay(entry.loan.lentDateEpochDay, currentYear)} loan",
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
                            if (entry.remainingMinor == 0L) {
                                "NIL"
                            } else {
                                MoneyUtils.formatCurrency(entry.remainingMinor, currencySymbol)
                            },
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
                                DateUtils.formatEpochDay(due, currentYear) + if (!isSettled) {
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
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        tonalElevation = 1.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            entry.repayments.forEachIndexed { idx, repayment ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = DateUtils.formatEpochDay(repayment.dateEpochDay, currentYear),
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
                                if (idx < entry.repayments.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    )
                                }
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
    valueColor: Color = MaterialTheme.colorScheme.onSurface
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
