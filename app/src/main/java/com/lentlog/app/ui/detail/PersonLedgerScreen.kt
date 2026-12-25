package com.lentlog.app.ui.detail

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ShareCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Summarize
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lentlog.app.domain.DateUtils
import com.lentlog.app.data.logs.ErrorLogManager
import com.lentlog.app.domain.LedgerFooterSummary
import com.lentlog.app.domain.LoanCalculations
import com.lentlog.app.domain.LoanDirection
import com.lentlog.app.domain.LoanStatus
import com.lentlog.app.domain.LoanSummary
import com.lentlog.app.domain.MoneyUtils
import com.lentlog.app.domain.PersonDirectionFilter
import com.lentlog.app.domain.PersonRepaymentItem
import com.lentlog.app.domain.PersonSummary
import com.lentlog.app.domain.ReminderTemplates
import com.lentlog.app.domain.ReminderTone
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
import com.lentlog.app.ui.lock.AppLockManager
import com.lentlog.app.ui.theme.LentLogColors
import com.lentlog.app.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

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
        note: String,
        direction: LoanDirection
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
    val formatMode = LentLogColors.numberFormatMode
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
    var editorInitialDirection by remember { mutableStateOf(LoanDirection.LENT) }
    var showRepaymentSheet by remember { mutableStateOf(false) }
    var repaymentInitialLoanId by remember { mutableStateOf<Long?>(null) }
    var repaymentInitialDirection by remember { mutableStateOf<LoanDirection?>(null) }
    var editingRepaymentItem by remember { mutableStateOf<PersonRepaymentItem?>(null) }
    var viewingEntryId by remember { mutableStateOf<Long?>(null) }
    var deletingLoan by remember { mutableStateOf<LoanSummary?>(null) }
    var deletingRepaymentItem by remember { mutableStateOf<PersonRepaymentItem?>(null) }
    var sortNewestFirst by rememberSaveable { mutableStateOf(false) }
    var showShareMenu by remember { mutableStateOf(false) }
    var showReminderSheet by remember { mutableStateOf(false) }
    var isExportingPdf by remember { mutableStateOf(false) }

    val person = uiState.person
    var tableDirectionFilter by rememberSaveable(person?.personKey) {
        mutableStateOf(PersonDirectionFilter.ALL)
    }
    val effectiveTableFilter = if (person?.hasBothDirections == true) {
        tableDirectionFilter
    } else if (person?.hasBorrowed == true) {
        PersonDirectionFilter.BORROWED
    } else {
        PersonDirectionFilter.LENT
    }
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
                        currentYear = currentYear,
                        formatMode = formatMode
                    )
                }
                snackbarHostState.showSnackbar("PDF statement saved.")
            } catch (e: Exception) {
                ErrorLogManager.recordNonFatal(context, "PDF save", e)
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
        containerColor = MaterialTheme.colorScheme.background,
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
                                                            currentYear = currentYear,
                                                            formatMode = formatMode
                                                        )
                                                    }
                                                    AppLockManager.suppressNextExternalLaunch()
                                                    try {
                                                        ShareCompat.IntentBuilder(context)
                                                            .setType("application/pdf")
                                                            .setStream(uri)
                                                            .setSubject("LentLog Statement – ${person.displayName}")
                                                            .setChooserTitle("Share PDF statement")
                                                            .startChooser()
                                                    } catch (_: ActivityNotFoundException) {
                                                        AppLockManager.clearSuppress()
                                                        snackbarHostState.showSnackbar("No app available to share PDF")
                                                    }
                                                } catch (e: Exception) {
                                                    AppLockManager.clearSuppress()
                                                    ErrorLogManager.recordNonFatal(context, "PDF export", e)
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
                                            AppLockManager.suppressNextExternalLaunch()
                                            try {
                                                savePdfLauncher.launch(filename)
                                            } catch (e: Exception) {
                                                AppLockManager.clearSuppress()
                                                ErrorLogManager.recordNonFatal(context, "PDF save", e)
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
                                                currentYear = currentYear,
                                                formatMode = formatMode
                                            )
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, "LentLog Summary – ${person.displayName}")
                                                putExtra(Intent.EXTRA_TEXT, shareText)
                                            }
                                            try {
                                                AppLockManager.suppressNextExternalLaunch()
                                                context.startActivity(Intent.createChooser(sendIntent, "Share balance"))
                                            } catch (_: ActivityNotFoundException) {
                                                AppLockManager.clearSuppress()
                                                coroutineScope.launch {
                                                    snackbarHostState.showSnackbar("No app available to share this summary")
                                                }
                                            } catch (e: Exception) {
                                                AppLockManager.clearSuppress()
                                                coroutineScope.launch {
                                                    snackbarHostState.showSnackbar(
                                                        "Could not share summary: ${e.message ?: "unavailable"}"
                                                    )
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
                        scrolledContainerColor = MaterialTheme.colorScheme.background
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
                            editorInitialDirection = when (effectiveTableFilter) {
                                PersonDirectionFilter.BORROWED -> LoanDirection.BORROWED
                                PersonDirectionFilter.LENT -> LoanDirection.LENT
                                PersonDirectionFilter.ALL -> if (person.hasBorrowed && !person.hasLent) {
                                    LoanDirection.BORROWED
                                } else {
                                    LoanDirection.LENT
                                }
                            }
                            showLoanEditor = true
                        },
                        onRecordReturn = {
                            editingRepaymentItem = null
                            repaymentInitialDirection = when (effectiveTableFilter) {
                                PersonDirectionFilter.LENT -> LoanDirection.LENT
                                PersonDirectionFilter.BORROWED -> LoanDirection.BORROWED
                                PersonDirectionFilter.ALL -> null
                            }
                            val targetList = when (repaymentInitialDirection) {
                                LoanDirection.LENT -> person.unpaidLentOldestFirst
                                LoanDirection.BORROWED -> person.unpaidBorrowedOldestFirst
                                null -> person.unpaidEntriesOldestFirst
                            }
                            repaymentInitialLoanId = targetList.firstOrNull()?.loan?.id
                                ?: person.unpaidEntriesOldestFirst.firstOrNull()?.loan?.id
                            showRepaymentSheet = true
                        },
                        onOpenReminderSheet = { showReminderSheet = true }
                    )
                }

                item(key = "table_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                    text = "· ${person.entriesForDirection(effectiveTableFilter).size}",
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

                        if (person.hasBothDirections) {
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                PersonDirectionFilter.entries.forEachIndexed { index, option ->
                                    SegmentedButton(
                                        selected = tableDirectionFilter == option,
                                        onClick = { tableDirectionFilter = option },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = index,
                                            count = PersonDirectionFilter.entries.size
                                        ),
                                        label = {
                                            Text(
                                                text = option.label,
                                                maxLines = 1,
                                                softWrap = false,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "ledger_table") {
                    val displayedEntries = remember(person.entries, effectiveTableFilter, sortNewestFirst) {
                        val base = person.entriesForDirection(effectiveTableFilter)
                        if (sortNewestFirst) base.reversed() else base
                    }
                    val footerSummary = remember(displayedEntries, effectiveTableFilter) {
                        if (displayedEntries.isNotEmpty()) {
                            LoanCalculations.calculateLedgerFooterSummary(displayedEntries, effectiveTableFilter)
                        } else {
                            null
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        displayedEntries.forEach { entry ->
                            LedgerEntryCard(
                                entry = entry,
                                showDirectionBadge = person.hasBothDirections,
                                currencySymbol = uiState.currencySymbol,
                                currentYear = currentYear,
                                onClick = { viewingEntryId = entry.loan.id },
                                onRecordReturn = {
                                    editingRepaymentItem = null
                                    repaymentInitialLoanId = entry.loan.id
                                    repaymentInitialDirection = entry.loan.direction
                                    showRepaymentSheet = true
                                },
                                onEdit = {
                                    editingLoanSummary = entry
                                    editorInitialDirection = entry.loan.direction
                                    showLoanEditor = true
                                },
                                onViewRepayments = {
                                    viewingEntryId = entry.loan.id
                                },
                                onDelete = { deletingLoan = entry }
                            )
                        }

                        if (footerSummary != null) {
                            // 10.dp Column spacing + 6.dp spacer = 16.dp separation from entry cards.
                            Spacer(modifier = Modifier.height(6.dp))
                            LedgerSummaryFooterCard(
                                summary = footerSummary,
                                currencySymbol = uiState.currencySymbol
                            )
                        }
                    }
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
                                if (person.repayments.size == 1) "entry" else "entries"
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
                            title = "No repayments recorded yet",
                            subtitle = "Use \"Record return\" or \"Record payment\" to apply against a specific entry or split oldest first."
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
                                repaymentInitialDirection = item.loan.direction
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
            initialDirection = editing?.loan?.direction ?: editorInitialDirection,
            existingReturnedMinor = editing?.totalReturnedMinor ?: 0L,
            onDismiss = {
                showLoanEditor = false
                editingLoanSummary = null
            },
            onSave = { id, name, amountMinor, lentDay, dueDay, note, direction ->
                onSaveLoan(id, name, amountMinor, lentDay, dueDay, note, direction)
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
                initialDirection = repaymentInitialDirection,
                editingRepayment = editingItem?.repayment,
                editingLoanSummary = editingLoanSummary,
                onDismiss = {
                    showRepaymentSheet = false
                    editingRepaymentItem = null
                    repaymentInitialLoanId = null
                    repaymentInitialDirection = null
                },
                onSaveSingle = { id, loanId, amountMinor, dateEpochDay, note ->
                    onSaveRepayment(id, loanId, amountMinor, dateEpochDay, note)
                    showRepaymentSheet = false
                    editingRepaymentItem = null
                    repaymentInitialLoanId = null
                    repaymentInitialDirection = null
                },
                onSaveSplit = { allocations, dateEpochDay, note ->
                    onSaveSplitRepayments(allocations, dateEpochDay, note)
                    showRepaymentSheet = false
                    editingRepaymentItem = null
                    repaymentInitialLoanId = null
                    repaymentInitialDirection = null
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
                repaymentInitialDirection = viewingEntry.loan.direction
                showRepaymentSheet = true
            },
            onEditLoan = {
                viewingEntryId = null
                editingLoanSummary = viewingEntry
                editorInitialDirection = viewingEntry.loan.direction
                showLoanEditor = true
            },
            onEditRepayment = { repayment ->
                viewingEntryId = null
                editingRepaymentItem = PersonRepaymentItem(repayment = repayment, loan = viewingEntry.loan)
                repaymentInitialLoanId = viewingEntry.loan.id
                repaymentInitialDirection = viewingEntry.loan.direction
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
                MoneyUtils.formatCurrency(deleteLoanTarget.loan.amountMinor, uiState.currencySymbol, formatMode = formatMode)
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
                            uiState.currencySymbol, formatMode = formatMode)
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

    if (showReminderSheet && person != null) {
        ReminderTemplateSheet(
            person = person,
            currencySymbol = uiState.currencySymbol,
            todayEpochDay = uiState.todayEpochDay,
            currentYear = currentYear,
            onDismiss = { showReminderSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTemplateSheet(
    person: PersonSummary,
    currencySymbol: String,
    todayEpochDay: Long,
    currentYear: Int,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val sheetSnackbarHostState = remember { SnackbarHostState() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val formatMode = LentLogColors.numberFormatMode
    val isEvenOrSettled = person.netRemainingMinor == 0L

    var selectedTone by rememberSaveable(person.personKey) {
        mutableStateOf(ReminderTone.FRIENDLY)
    }
    val generatedText = remember(person, selectedTone, currencySymbol, todayEpochDay, currentYear, formatMode) {
        ReminderTemplates.generate(
            person = person,
            tone = selectedTone,
            currencySymbol = currencySymbol,
            todayEpochDay = todayEpochDay,
            currentYear = currentYear,
            formatMode = formatMode
        )
    }
    var draftText by rememberSaveable(person.personKey, selectedTone) {
        mutableStateOf(generatedText)
    }
    val isEdited = draftText != generatedText

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        com.lentlog.app.ui.lock.ProtectOverlayWindow()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .padding(horizontal = 24.dp)
                .padding(bottom = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isEvenOrSettled) "Balance note" else "Polite reminder",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Customize the message before copying or sharing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ReminderTone.entries.forEachIndexed { index, tone ->
                        SegmentedButton(
                            selected = selectedTone == tone,
                            onClick = {
                                selectedTone = tone
                                draftText = ReminderTemplates.generate(
                                    person = person,
                                    tone = tone,
                                    currencySymbol = currencySymbol,
                                    todayEpochDay = todayEpochDay,
                                    currentYear = currentYear,
                                    formatMode = formatMode
                                )
                            },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = ReminderTone.entries.size
                            ),
                            label = {
                                Text(
                                    text = tone.label,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                    }
                }

                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    label = { Text("Message") },
                    minLines = 4,
                    maxLines = 8,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (isEdited) {
                    TextButton(
                        onClick = { draftText = generatedText },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset template")
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        if (clipboard != null) {
                            clipboard.setPrimaryClip(
                                ClipData.newPlainText("LentLog message", draftText)
                            )
                            coroutineScope.launch {
                                sheetSnackbarHostState.showSnackbar("Message copied")
                            }
                        } else {
                            coroutineScope.launch {
                                sheetSnackbarHostState.showSnackbar("Clipboard unavailable")
                            }
                        }
                    },
                    enabled = draftText.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Copy",
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Button(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_SUBJECT,
                                if (isEvenOrSettled) {
                                    "LentLog – Balance note"
                                } else {
                                    "LentLog – Gentle reminder"
                                }
                            )
                            putExtra(Intent.EXTRA_TEXT, draftText)
                        }
                        AppLockManager.suppressNextExternalLaunch()
                        try {
                            context.startActivity(
                                Intent.createChooser(
                                    sendIntent,
                                    if (isEvenOrSettled) "Share balance note" else "Share reminder"
                                )
                            )
                        } catch (_: ActivityNotFoundException) {
                            AppLockManager.clearSuppress()
                            coroutineScope.launch {
                                sheetSnackbarHostState.showSnackbar("No app available to share this message")
                            }
                        } catch (e: Exception) {
                            AppLockManager.clearSuppress()
                            // Do NOT log message text, person name, or amount.
                            ErrorLogManager.recordNonFatal(
                                context,
                                "Reminder share",
                                IllegalStateException(e.javaClass.simpleName)
                            )
                            coroutineScope.launch {
                                sheetSnackbarHostState.showSnackbar(
                                    "Could not share message — please try Copy instead."
                                )
                            }
                        }
                    },
                    enabled = draftText.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Share",
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            SnackbarHost(hostState = sheetSnackbarHostState)
        }
    }
}

private data class LedgerHeadline(
    val label: String,
    val value: String,
    val subtitle: String,
    val color: Color
)

@Composable
private fun PersonLedgerSummaryCard(
    person: PersonSummary,
    currencySymbol: String,
    onAddEntry: () -> Unit,
    onRecordReturn: () -> Unit,
    onOpenReminderSheet: () -> Unit
) {
    val formatMode = LentLogColors.numberFormatMode
    val semantic = LentLogColors.semantic
    val isSettled = person.status == LoanStatus.SETTLED
    val isBorrowedOnly = person.hasBorrowed && !person.hasLent

    val headline = when {
        isSettled -> LedgerHeadline(
            label = if (person.hasBothDirections) "Net balance" else if (isBorrowedOnly) "You owe" else "Balance left",
            value = "NIL",
            subtitle = "",
            color = semantic.settled
        )
        person.hasBothDirections -> when {
            person.netRemainingMinor > 0L -> LedgerHeadline(
                label = "Net balance",
                value = MoneyUtils.formatCurrency(person.netRemainingMinor, currencySymbol, formatMode = formatMode),
                subtitle = "Owed to you",
                color = MaterialTheme.colorScheme.onSurface
            )
            person.netRemainingMinor < 0L -> LedgerHeadline(
                label = "Net balance",
                value = MoneyUtils.formatCurrency(-person.netRemainingMinor, currencySymbol, formatMode = formatMode),
                subtitle = "You owe",
                color = semantic.borrowed
            )
            else -> LedgerHeadline(
                label = "Net balance",
                value = MoneyUtils.formatCurrency(0L, currencySymbol, formatMode = formatMode),
                subtitle = "Even",
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        isBorrowedOnly -> LedgerHeadline(
            label = "You owe",
            value = MoneyUtils.formatCurrency(person.borrowedRemainingMinor, currencySymbol, formatMode = formatMode),
            subtitle = "",
            color = semantic.borrowed
        )
        else -> LedgerHeadline(
            label = "Balance left",
            value = MoneyUtils.formatCurrency(person.lentRemainingMinor, currencySymbol, formatMode = formatMode),
            subtitle = "",
            color = MaterialTheme.colorScheme.onSurface
        )
    }

    val leftMetaLabel = when {
        person.hasBothDirections -> "Owed to you"
        isBorrowedOnly -> "Total borrowed"
        else -> "Total lent"
    }
    val leftMetaAmount = when {
        person.hasBothDirections -> person.lentRemainingMinor
        isBorrowedOnly -> person.totalBorrowedMinor
        else -> person.totalLentMinor
    }
    val leftMetaColor = when {
        person.hasBothDirections && person.lentRemainingMinor > 0L -> semantic.settled
        person.hasBothDirections -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onSurface
    }

    val rightMetaLabel = when {
        person.hasBothDirections -> "You owe"
        isBorrowedOnly -> "Total paid"
        else -> "Total returned"
    }
    val rightMetaAmount = when {
        person.hasBothDirections -> person.borrowedRemainingMinor
        isBorrowedOnly -> person.totalBorrowedPaidMinor
        else -> person.totalLentReturnedMinor
    }
    val rightMetaColor = when {
        person.hasBothDirections && person.borrowedRemainingMinor > 0L -> semantic.borrowed
        person.hasBothDirections -> MaterialTheme.colorScheme.onSurfaceVariant
        rightMetaAmount > 0L -> if (isBorrowedOnly) semantic.borrowed else semantic.settled
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val actionLabel = if (isBorrowedOnly) "Record payment" else "Record return"

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, LentLogColors.cardBorder),
        tonalElevation = 0.dp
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
                        text = headline.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = headline.value,
                            style = MaterialTheme.typography.displaySmall,
                            color = headline.color
                        )
                        if (headline.subtitle.isNotEmpty()) {
                            Text(
                                text = headline.subtitle,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = if (person.netRemainingMinor < 0L) semantic.borrowed else semantic.settled,
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }
                    }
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
                color = if (isBorrowedOnly && !isSettled) semantic.borrowed else semantic.settled,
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
                        text = leftMetaLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = MoneyUtils.formatCurrency(leftMetaAmount, currencySymbol, formatMode = formatMode),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = leftMetaColor
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = rightMetaLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = MoneyUtils.formatCurrency(rightMetaAmount, currencySymbol, formatMode = formatMode),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = rightMetaColor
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
                    enabled = person.hasAnyUnpaid,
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
                        text = actionLabel,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val hasNetBalance = person.netRemainingMinor != 0L
            val reminderLabel = ReminderTemplates.actionButtonLabel(person.netRemainingMinor)
            Surface(
                onClick = onOpenReminderSheet,
                shape = RoundedCornerShape(12.dp),
                color = if (hasNetBalance) {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                } else {
                    Color.Transparent
                },
                contentColor = if (hasNetBalance) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                border = if (hasNetBalance) {
                    null
                } else {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 40.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChatBubbleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = reminderLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// Exact height of a standard 4-line entry card at fontScale = 1.0f:
// 12dp top + 40dp top row (IconButton) + 8dp + 22dp badge row + 8dp + 16dp amount row +
// 8dp + 18dp 1-line remark + 14dp bottom = 146dp. Uses heightIn(min = ...) so wrapping remarks,
// narrow FlowRow wraps, and larger font scales expand naturally with zero clipping.
private val LedgerEntryCardMinHeight = 146.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LedgerEntryCard(
    entry: LoanSummary,
    showDirectionBadge: Boolean,
    currencySymbol: String,
    currentYear: Int,
    onClick: () -> Unit,
    onRecordReturn: () -> Unit,
    onEdit: () -> Unit,
    onViewRepayments: () -> Unit,
    onDelete: () -> Unit
) {
    val formatMode = LentLogColors.numberFormatMode
    val semantic = LentLogColors.semantic
    val isSettled = entry.status == LoanStatus.SETTLED
    val isOverdue = entry.status == LoanStatus.OVERDUE
    val isBorrowed = entry.loan.direction == LoanDirection.BORROWED
    val mutedContent = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)

    val dateLabel = remember(entry.loan.lentDateEpochDay, currentYear) {
        DateUtils.formatEpochDay(entry.loan.lentDateEpochDay, currentYear)
    }
    val balanceText = if (entry.remainingMinor == 0L) {
        "NIL"
    } else {
        MoneyUtils.formatCurrency(entry.remainingMinor, currencySymbol, formatMode = formatMode)
    }
    val balanceColor = when {
        entry.remainingMinor == 0L -> semantic.settled
        isBorrowed -> semantic.borrowed
        else -> MaterialTheme.colorScheme.onSurface
    }
    val principalLabel = if (isBorrowed) "Borrowed" else "Lent"
    val paidColor = when {
        isSettled -> mutedContent
        entry.totalReturnedMinor > 0L -> if (isBorrowed) semantic.borrowed else semantic.settled
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val rowActions = remember(entry.loan.id, isSettled, isBorrowed, entry) {
        buildList {
            if (!isSettled) {
                add(
                    OverflowMenuAction(
                        label = if (isBorrowed) "Record payment" else "Record return",
                        icon = Icons.AutoMirrored.Rounded.CallReceived,
                        onClick = onRecordReturn
                    )
                )
            }
            add(
                OverflowMenuAction(
                    label = "Edit entry",
                    icon = Icons.Rounded.Edit,
                    onClick = onEdit
                )
            )
            add(
                OverflowMenuAction(
                    label = "View repayments",
                    icon = Icons.Rounded.Visibility,
                    onClick = onViewRepayments
                )
            )
            add(
                OverflowMenuAction(
                    label = "Delete entry",
                    icon = Icons.Rounded.DeleteOutline,
                    destructive = true,
                    onClick = onDelete
                )
            )
        }
    }

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = LedgerEntryCardMinHeight),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, LentLogColors.cardBorder),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top row: Date on left, remaining balance + overflow menu on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (isSettled) mutedContent else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = balanceText,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = balanceColor
                )

                OverflowActionMenu(
                    actions = rowActions,
                    compact = false,
                    contentDescription = "Actions for $dateLabel entry"
                )
            }

            // Badge & due-date row
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                StatusBadge(status = entry.status)
                if (showDirectionBadge) {
                    DirectionBadge(direction = entry.loan.direction)
                }
                val dueDay = entry.loan.dueDateEpochDay
                if (dueDay != null && !isSettled) {
                    val dueText = remember(dueDay, isOverdue, entry.daysOverdue, currentYear) {
                        val formatted = DateUtils.formatEpochDay(dueDay, currentYear)
                        if (isOverdue) {
                            "Due $formatted · ${entry.daysOverdue}d late"
                        } else {
                            "Due $formatted"
                        }
                    }
                    Text(
                        text = dueText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (isOverdue) semantic.overdue else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Amount breakdown row
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "$principalLabel ${MoneyUtils.formatCurrency(entry.loan.amountMinor, currencySymbol, formatMode = formatMode)}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (isSettled) mutedContent else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Paid ${MoneyUtils.formatCurrency(entry.totalReturnedMinor, currencySymbol, formatMode = formatMode)}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        fontWeight = if (!isSettled && entry.totalReturnedMinor > 0L) FontWeight.SemiBold else FontWeight.Normal,
                        fontFeatureSettings = "tnum"
                    ),
                    color = paidColor
                )
            }

            // Full wrapping remark (shown only when present)
            if (entry.loan.note.isNotBlank()) {
                Text(
                    text = entry.loan.note,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    ),
                    color = if (isSettled) mutedContent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun DirectionBadge(direction: LoanDirection) {
    val semantic = LentLogColors.semantic
    val isBorrowed = direction == LoanDirection.BORROWED
    Surface(
        color = if (isBorrowed) semantic.borrowedContainer else semantic.settledContainer,
        contentColor = if (isBorrowed) semantic.onBorrowedContainer else semantic.onSettledContainer,
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = direction.shortLabel,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.5.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.SemiBold
            ),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LedgerSummaryFooterCard(
    summary: LedgerFooterSummary,
    currencySymbol: String
) {
    val formatMode = LentLogColors.numberFormatMode
    val semantic = LentLogColors.semantic
    val isDark = LocalIsDarkTheme.current

    val accentColor = when (summary) {
        is LedgerFooterSummary.Mixed -> when {
            summary.status == LoanStatus.SETTLED || summary.netRemainingMinor > 0L -> semantic.settled
            summary.netRemainingMinor < 0L -> semantic.borrowed
            else -> MaterialTheme.colorScheme.primary
        }
        is LedgerFooterSummary.SingleDirection -> when {
            summary.remainingMinor == 0L -> semantic.settled
            summary.direction == LoanDirection.BORROWED -> semantic.borrowed
            else -> semantic.settled
        }
    }
    val summaryStatus = when (summary) {
        is LedgerFooterSummary.Mixed -> summary.status
        is LedgerFooterSummary.SingleDirection -> summary.status
    }
    val containerColor = accentColor
        .copy(alpha = if (isDark) 0.11f else 0.06f)
        .compositeOver(MaterialTheme.colorScheme.surfaceContainerHigh)
    val borderColor = accentColor.copy(alpha = if (isDark) 0.42f else 0.34f)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.25.dp, borderColor),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRect(
                        color = accentColor,
                        size = Size(width = 4.dp.toPx(), height = size.height)
                    )
                }
                .padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Distinct uppercase SUMMARY header with icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Summarize,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "SUMMARY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.9.sp
                        ),
                        color = accentColor
                    )
                }
                StatusBadge(status = summaryStatus)
            }

            when (summary) {
                is LedgerFooterSummary.Mixed -> {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Lent ${MoneyUtils.formatCurrency(summary.lentTotalMinor, currencySymbol, formatMode = formatMode)}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Received ${MoneyUtils.formatCurrency(summary.lentReceivedMinor, currencySymbol, formatMode = formatMode)}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                fontWeight = if (summary.lentReceivedMinor > 0L) FontWeight.SemiBold else FontWeight.Normal,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (summary.lentReceivedMinor > 0L) {
                                semantic.settled
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Borrowed ${MoneyUtils.formatCurrency(summary.borrowedTotalMinor, currencySymbol, formatMode = formatMode)}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Paid back ${MoneyUtils.formatCurrency(summary.borrowedPaidBackMinor, currencySymbol, formatMode = formatMode)}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                fontWeight = if (summary.borrowedPaidBackMinor > 0L) FontWeight.SemiBold else FontWeight.Normal,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (summary.borrowedPaidBackMinor > 0L) {
                                semantic.borrowed
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f))

                    val netLabel = when {
                        summary.netRemainingMinor > 0L -> "Net owed to you"
                        summary.netRemainingMinor < 0L -> "Net you owe"
                        summary.status == LoanStatus.SETTLED -> "All settled"
                        else -> "Even balance"
                    }
                    val netValue = if (summary.netRemainingMinor == 0L) {
                        "NIL"
                    } else {
                        MoneyUtils.formatCurrency(
                            kotlin.math.abs(summary.netRemainingMinor),
                            currencySymbol,
                            formatMode = formatMode
                        )
                    }
                    val netColor = when {
                        summary.status == LoanStatus.SETTLED || summary.netRemainingMinor > 0L -> semantic.settled
                        summary.netRemainingMinor < 0L -> semantic.borrowed
                        else -> MaterialTheme.colorScheme.onSurface
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = netLabel,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = netColor,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = netValue,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 17.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = netColor
                        )
                    }
                }

                is LedgerFooterSummary.SingleDirection -> {
                    val isBorrowed = summary.direction == LoanDirection.BORROWED
                    val principalLabel = if (isBorrowed) "Borrowed" else "Lent"
                    val paidLabel = if (isBorrowed) "Paid back" else "Received"

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "$principalLabel ${MoneyUtils.formatCurrency(summary.totalMinor, currencySymbol, formatMode = formatMode)}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$paidLabel ${MoneyUtils.formatCurrency(summary.paidMinor, currencySymbol, formatMode = formatMode)}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                fontWeight = if (summary.paidMinor > 0L) FontWeight.SemiBold else FontWeight.Normal,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (summary.paidMinor > 0L) {
                                if (isBorrowed) semantic.borrowed else semantic.settled
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f))

                    val totalLabel = if (summary.remainingMinor == 0L) "All settled" else "Balance left"
                    val totalColor = when {
                        summary.remainingMinor == 0L -> semantic.settled
                        isBorrowed -> semantic.borrowed
                        else -> MaterialTheme.colorScheme.onSurface
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = totalLabel,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = if (summary.remainingMinor == 0L || isBorrowed) totalColor else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (summary.remainingMinor == 0L) {
                                "NIL"
                            } else {
                                MoneyUtils.formatCurrency(summary.remainingMinor, currencySymbol, formatMode = formatMode)
                            },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 17.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = totalColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonRepaymentsCard(
    repayments: List<PersonRepaymentItem>,
    currencySymbol: String,
    currentYear: Int,
    onEdit: (PersonRepaymentItem) -> Unit,
    onDelete: (PersonRepaymentItem) -> Unit
) {
    val formatMode = LentLogColors.numberFormatMode
    val semantic = LentLogColors.semantic

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, LentLogColors.cardBorder),
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            repayments.forEachIndexed { index, item ->
                val isBorrowed = item.direction == LoanDirection.BORROWED
                val loanDateLabel = DateUtils.formatEpochDay(item.loan.lentDateEpochDay, currentYear)
                val targetLabel = if (item.loan.note.isNotBlank()) {
                    "for $loanDateLabel · ${item.loan.note}"
                } else {
                    "for $loanDateLabel loan"
                }
                val verb = if (isBorrowed) "paid back" else "received"

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${MoneyUtils.formatCurrency(item.repayment.amountMinor, currencySymbol, formatMode = formatMode)} $verb",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (isBorrowed) semantic.borrowed else semantic.settled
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
    val formatMode = LentLogColors.numberFormatMode
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = LentLogColors.semantic
    val isSettled = entry.status == LoanStatus.SETTLED
    val isBorrowed = entry.loan.direction == LoanDirection.BORROWED

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        com.lentlog.app.ui.lock.ProtectOverlayWindow()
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${DateUtils.formatEpochDay(entry.loan.lentDateEpochDay, currentYear)} ${
                                if (isBorrowed) "borrowed" else "loan"
                            }",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = entry.loan.direction.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isBorrowed) semantic.borrowed else semantic.settled
                        )
                    }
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
                            if (isBorrowed) "Borrowed" else "Lent",
                            MoneyUtils.formatCurrency(entry.loan.amountMinor, currencySymbol, formatMode = formatMode)
                        )
                        EntryMetaRow(
                            "Paid",
                            MoneyUtils.formatCurrency(entry.totalReturnedMinor, currencySymbol, formatMode = formatMode),
                            valueColor = if (entry.totalReturnedMinor > 0L) {
                                if (isBorrowed) semantic.borrowed else semantic.settled
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        EntryMetaRow(
                            if (isBorrowed) "You owe" else "Balance left",
                            if (entry.remainingMinor == 0L) {
                                "NIL"
                            } else {
                                MoneyUtils.formatCurrency(entry.remainingMinor, currencySymbol, formatMode = formatMode)
                            },
                            valueColor = when {
                                entry.status == LoanStatus.SETTLED -> semantic.settled
                                entry.status == LoanStatus.OVERDUE -> semantic.overdue
                                isBorrowed -> semantic.borrowed
                                else -> MaterialTheme.colorScheme.onSurface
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
                        text = if (isBorrowed) {
                            "No payments recorded against this entry yet."
                        } else {
                            "No returns recorded against this entry yet."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, LentLogColors.cardBorder),
                        tonalElevation = 0.dp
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
                                        text = "${if (isBorrowed) "−" else "+"}${
                                            MoneyUtils.formatCurrency(repayment.amountMinor, currencySymbol, formatMode = formatMode)
                                        }",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = if (isBorrowed) semantic.borrowed else semantic.settled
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
                    Text("Edit entry", maxLines = 1, softWrap = false)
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
                            text = if (isBorrowed) "Record payment" else "Record return",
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
