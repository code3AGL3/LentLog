package com.lentlog.app.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lentlog.app.domain.DateUtils
import com.lentlog.app.domain.LoanCalculations
import com.lentlog.app.domain.LoanStatus
import com.lentlog.app.domain.LoanSummary
import com.lentlog.app.domain.MoneyUtils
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
fun LoanDetailScreen(
    uiState: LoanDetailUiState,
    onNavigateBack: () -> Unit,
    onUpdateLoan: (
        personName: String,
        amountMinor: Long,
        lentDateEpochDay: Long,
        dueDateEpochDay: Long?,
        note: String
    ) -> Unit,
    onDeleteLoan: () -> Unit,
    onSaveRepayment: (repaymentId: Long?, amountMinor: Long, dateEpochDay: Long, note: String) -> Unit,
    onDeleteRepayment: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) {
            onNavigateBack()
        }
    }

    var showEditLoanSheet by remember { mutableStateOf(false) }
    var showDeleteLoanDialog by remember { mutableStateOf(false) }
    var showRepaymentSheet by remember { mutableStateOf(false) }
    var editingRepayment by remember { mutableStateOf<RepaymentRecord?>(null) }
    var deletingRepayment by remember { mutableStateOf<RepaymentRecord?>(null) }

    val summary = uiState.summary
    val isSettled = summary?.status == LoanStatus.SETTLED

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = summary?.loan?.personName ?: "Loan details",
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
                    if (summary != null) {
                        OverflowActionMenu(
                            contentDescription = "Loan options",
                            actions = listOf(
                                OverflowMenuAction(
                                    label = "Edit loan",
                                    icon = Icons.Rounded.Edit,
                                    onClick = { showEditLoanSheet = true }
                                ),
                                OverflowMenuAction(
                                    label = "Delete loan",
                                    icon = Icons.Rounded.DeleteOutline,
                                    destructive = true,
                                    onClick = { showDeleteLoanDialog = true }
                                )
                            )
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            if (summary != null && !isSettled) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingRepayment = null
                        showRepaymentSheet = true
                    },
                    icon = {
                        Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                    },
                    text = { Text("Record return") },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    ) { innerPadding ->
        if (summary == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                if (!uiState.isLoading) {
                    Text(
                        text = "Loan not found",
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
                    bottom = 104.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "hero") {
                    LoanBalanceHeroCard(
                        summary = summary,
                        currencySymbol = uiState.currencySymbol,
                        todayEpochDay = uiState.todayEpochDay
                    )
                }

                item(key = "meta") {
                    LoanMetadataCard(
                        summary = summary,
                        todayEpochDay = uiState.todayEpochDay
                    )
                }

                item(key = "history_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Repayment history",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${summary.repayments.size} ${
                                if (summary.repayments.size == 1) "entry" else "entries"
                            }",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (summary.repayments.isEmpty()) {
                    item(key = "no_repayments") {
                        EmptyStateView(
                            icon = Icons.Rounded.History,
                            title = "No returns recorded yet",
                            subtitle = "Use \"Record return\" to log a partial or full repayment."
                        )
                    }
                } else {
                    items(
                        items = summary.repayments,
                        key = { it.id }
                    ) { repayment ->
                        RepaymentEntryRow(
                            repayment = repayment,
                            currencySymbol = uiState.currencySymbol,
                            onEdit = {
                                editingRepayment = repayment
                                showRepaymentSheet = true
                            },
                            onDelete = { deletingRepayment = repayment }
                        )
                    }
                }
            }
        }
    }

    if (showEditLoanSheet && summary != null) {
        LoanEditorSheet(
            currencySymbol = uiState.currencySymbol,
            borrowerSuggestions = uiState.borrowerSuggestions,
            editingLoan = summary.loan,
            existingReturnedMinor = summary.totalReturnedMinor,
            onDismiss = { showEditLoanSheet = false },
            onSave = { _, name, amountMinor, lentDay, dueDay, note ->
                onUpdateLoan(name, amountMinor, lentDay, dueDay, note)
                showEditLoanSheet = false
            }
        )
    }

    if (showRepaymentSheet && summary != null) {
        val editing = editingRepayment
        val maxAllowed = LoanCalculations.maxAllowedRepaymentMinor(
            loanAmountMinor = summary.loan.amountMinor,
            existingRepayments = summary.repayments,
            editingRepaymentId = editing?.id
        )
        RecordRepaymentSheet(
            personName = summary.loan.personName,
            currencySymbol = uiState.currencySymbol,
            maxAllowedMinor = maxAllowed,
            editingRepayment = editing,
            onDismiss = {
                showRepaymentSheet = false
                editingRepayment = null
            },
            onSave = { id, amountMinor, dateEpochDay, note ->
                onSaveRepayment(id, amountMinor, dateEpochDay, note)
                showRepaymentSheet = false
                editingRepayment = null
            }
        )
    }

    if (showDeleteLoanDialog && summary != null) {
        ConfirmDeleteDialog(
            title = "Delete loan?",
            message = "Delete ${summary.loan.personName}'s loan and all ${summary.repayments.size} repayment entries? This cannot be undone.",
            onConfirm = {
                showDeleteLoanDialog = false
                onDeleteLoan()
            },
            onDismiss = { showDeleteLoanDialog = false }
        )
    }

    val deleteRepaymentTarget = deletingRepayment
    if (deleteRepaymentTarget != null && summary != null) {
        val willReopen = summary.status == LoanStatus.SETTLED
        ConfirmDeleteDialog(
            title = "Delete repayment?",
            message = buildString {
                append(
                    "Remove the ${
                        MoneyUtils.formatCurrency(deleteRepaymentTarget.amountMinor, uiState.currencySymbol)
                    } return recorded on ${DateUtils.formatEpochDayFull(deleteRepaymentTarget.dateEpochDay)}?"
                )
                if (willReopen) {
                    append(" This loan will move back to active status.")
                }
            },
            onConfirm = {
                onDeleteRepayment(deleteRepaymentTarget.id)
                deletingRepayment = null
            },
            onDismiss = { deletingRepayment = null }
        )
    }
}

@Composable
private fun LoanBalanceHeroCard(
    summary: LoanSummary,
    currencySymbol: String,
    todayEpochDay: Long
) {
    val semantic = LentLogColors.semantic
    val isSettled = summary.status == LoanStatus.SETTLED
    val isOverdue = summary.status == LoanStatus.OVERDUE

    val heroColor = when (summary.status) {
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
                Text(
                    text = if (isSettled) "Fully settled" else "Remaining balance",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StatusBadge(status = summary.status)
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = MoneyUtils.formatCurrency(summary.remainingMinor, currencySymbol),
                style = MaterialTheme.typography.displaySmall,
                color = heroColor
            )

            if (isOverdue && summary.loan.dueDateEpochDay != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = DateUtils.formatRelativeDue(summary.loan.dueDateEpochDay, todayEpochDay),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = semantic.overdue
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            LinearProgressIndicator(
                progress = { summary.repaymentProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = when {
                    isSettled -> semantic.settled
                    isOverdue -> semantic.overdue
                    else -> semantic.settled
                },
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Original loan",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = MoneyUtils.formatCurrency(summary.loan.amountMinor, currencySymbol),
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
                        text = MoneyUtils.formatCurrency(summary.totalReturnedMinor, currencySymbol),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = semantic.settled
                    )
                }
            }
        }
    }
}

@Composable
private fun LoanMetadataCard(
    summary: LoanSummary,
    todayEpochDay: Long
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DetailMetaRow(
                label = "Date lent",
                value = DateUtils.formatEpochDayFull(summary.loan.lentDateEpochDay)
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            DetailMetaRow(
                label = "Expected return",
                value = summary.loan.dueDateEpochDay?.let { due ->
                    val suffix = if (summary.status != LoanStatus.SETTLED) {
                        " · ${DateUtils.formatRelativeDue(due, todayEpochDay)}"
                    } else {
                        ""
                    }
                    DateUtils.formatEpochDayFull(due) + suffix
                } ?: "No due date set"
            )
            if (summary.loan.note.isNotBlank()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Note",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = summary.loan.note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailMetaRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun RepaymentEntryRow(
    repayment: RepaymentRecord,
    currencySymbol: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val semantic = LentLogColors.semantic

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
                Text(
                    text = DateUtils.formatEpochDayFull(repayment.dateEpochDay),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (repayment.note.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = repayment.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = "+${MoneyUtils.formatCurrency(repayment.amountMinor, currencySymbol)}",
                style = MaterialTheme.typography.titleMedium.copy(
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
