package com.lentlog.app.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lentlog.app.domain.DashboardTotals
import com.lentlog.app.domain.LoanCalculations
import com.lentlog.app.domain.LoanRecord
import com.lentlog.app.domain.LoanStatus
import com.lentlog.app.domain.LoanSummary
import com.lentlog.app.domain.MoneyUtils
import com.lentlog.app.ui.components.ConfirmDeleteDialog
import com.lentlog.app.ui.components.EmptyStateView
import com.lentlog.app.ui.components.LoanCard
import com.lentlog.app.ui.editor.LoanEditorSheet
import com.lentlog.app.ui.editor.RecordRepaymentSheet
import com.lentlog.app.ui.theme.LentLogColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onSelectFilter: (LoanStatus) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenLoanDetail: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onSaveLoan: (
        id: Long?,
        personName: String,
        amountMinor: Long,
        lentDateEpochDay: Long,
        dueDateEpochDay: Long?,
        note: String
    ) -> Unit,
    onDeleteLoan: (Long) -> Unit,
    onRecordRepayment: (loanId: Long, amountMinor: Long, dateEpochDay: Long, note: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    var showLoanEditor by remember { mutableStateOf(false) }
    var editingLoanSummary by remember { mutableStateOf<LoanSummary?>(null) }
    var recordingReturnFor by remember { mutableStateOf<LoanSummary?>(null) }
    var deletingLoan by remember { mutableStateOf<LoanRecord?>(null) }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "LentLog",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                scrollBehavior = scrollBehavior
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingLoanSummary = null
                    showLoanEditor = true
                },
                shape = RoundedCornerShape(18.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Log new loan"
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "summary_card") {
                DashboardSummaryCard(
                    totals = uiState.totals,
                    currencySymbol = uiState.currencySymbol,
                    onOverdueClick = { onSelectFilter(LoanStatus.OVERDUE) }
                )
            }

            item(key = "search_and_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = {
                            Text(
                                text = "Search by name",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            AnimatedVisibility(visible = uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear search",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    FilterChipsRow(
                        selectedFilter = uiState.selectedFilter,
                        totals = uiState.totals,
                        onSelectFilter = onSelectFilter
                    )
                }
            }

            if (uiState.filteredLoans.isEmpty() && !uiState.isLoading) {
                item(key = "empty_state") {
                    val (icon, title, subtitle) = when {
                        uiState.searchQuery.isNotBlank() -> Triple(
                            Icons.Rounded.Search,
                            "No matches found",
                            "No ${uiState.selectedFilter.name.lowercase()} loans match \"${uiState.searchQuery.trim()}\"."
                        )
                        !uiState.hasAnyLoans -> Triple(
                            Icons.AutoMirrored.Rounded.ReceiptLong,
                            "Your ledger is empty",
                            "Tap + to log money you've lent to someone. Everything stays offline on your phone."
                        )
                        uiState.selectedFilter == LoanStatus.OVERDUE -> Triple(
                            Icons.Rounded.CheckCircleOutline,
                            "Nothing overdue",
                            "You're all caught up on expected return dates."
                        )
                        uiState.selectedFilter == LoanStatus.PENDING -> Triple(
                            Icons.Rounded.CheckCircleOutline,
                            "No pending loans",
                            "Active loans that aren't overdue will appear here."
                        )
                        else -> Triple(
                            Icons.AutoMirrored.Rounded.ReceiptLong,
                            "No settled loans yet",
                            "Loans move here automatically once fully repaid."
                        )
                    }
                    EmptyStateView(
                        icon = icon,
                        title = title,
                        subtitle = subtitle
                    )
                }
            } else {
                items(
                    items = uiState.filteredLoans,
                    key = { it.loan.id }
                ) { summary ->
                    LoanCard(
                        summary = summary,
                        currencySymbol = uiState.currencySymbol,
                        todayEpochDay = uiState.todayEpochDay,
                        onClick = { onOpenLoanDetail(summary.loan.id) },
                        onRecordReturn = { recordingReturnFor = summary },
                        onEdit = {
                            editingLoanSummary = summary
                            showLoanEditor = true
                        },
                        onDelete = { deletingLoan = summary.loan }
                    )
                }
            }
        }
    }

    if (showLoanEditor) {
        val editing = editingLoanSummary
        LoanEditorSheet(
            currencySymbol = uiState.currencySymbol,
            borrowerSuggestions = uiState.borrowerSuggestions,
            editingLoan = editing?.loan,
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

    val returnTarget = recordingReturnFor
    if (returnTarget != null) {
        val maxAllowed = LoanCalculations.maxAllowedRepaymentMinor(
            loanAmountMinor = returnTarget.loan.amountMinor,
            existingRepayments = returnTarget.repayments
        )
        RecordRepaymentSheet(
            personName = returnTarget.loan.personName,
            currencySymbol = uiState.currencySymbol,
            maxAllowedMinor = maxAllowed,
            onDismiss = { recordingReturnFor = null },
            onSave = { _, amountMinor, dateEpochDay, note ->
                onRecordRepayment(returnTarget.loan.id, amountMinor, dateEpochDay, note)
                recordingReturnFor = null
            }
        )
    }

    val deleteTarget = deletingLoan
    if (deleteTarget != null) {
        ConfirmDeleteDialog(
            title = "Delete loan?",
            message = "Remove ${deleteTarget.personName}'s loan of ${
                MoneyUtils.formatCurrency(deleteTarget.amountMinor, uiState.currencySymbol)
            } and its repayment history? This cannot be undone.",
            onConfirm = {
                onDeleteLoan(deleteTarget.id)
                deletingLoan = null
            },
            onDismiss = { deletingLoan = null }
        )
    }
}

@Composable
private fun DashboardSummaryCard(
    totals: DashboardTotals,
    currencySymbol: String,
    onOverdueClick: () -> Unit
) {
    val semantic = LentLogColors.semantic

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Text(
                text = "Still to receive",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = MoneyUtils.formatCurrency(totals.totalPendingMinor, currencySymbol),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Returned",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = MoneyUtils.formatCurrency(totals.totalReturnedMinor, currencySymbol),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = semantic.settled
                    )
                }

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOverdueClick)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "Overdue",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${totals.overdueCount} ${if (totals.overdueCount == 1) "loan" else "loans"}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (totals.overdueCount > 0) {
                            semantic.overdue
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterChipsRow(
    selectedFilter: LoanStatus,
    totals: DashboardTotals,
    onSelectFilter: (LoanStatus) -> Unit
) {
    val semantic = LentLogColors.semantic

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val items = listOf(
            Triple(LoanStatus.PENDING, "Pending", totals.pendingCount),
            Triple(LoanStatus.OVERDUE, "Overdue", totals.overdueCount),
            Triple(LoanStatus.SETTLED, "Settled", totals.settledCount)
        )

        items.forEach { (status, label, count) ->
            val selected = selectedFilter == status
            val selectedContainerColor = when (status) {
                LoanStatus.OVERDUE -> semantic.overdueContainer
                LoanStatus.SETTLED -> semantic.settledContainer
                LoanStatus.PENDING -> MaterialTheme.colorScheme.primary
            }
            val selectedLabelColor = when (status) {
                LoanStatus.OVERDUE -> semantic.onOverdueContainer
                LoanStatus.SETTLED -> semantic.onSettledContainer
                LoanStatus.PENDING -> MaterialTheme.colorScheme.onPrimary
            }

            FilterChip(
                selected = selected,
                onClick = { onSelectFilter(status) },
                label = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = count.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (selected) {
                                selectedLabelColor.copy(alpha = 0.85f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = selectedContainerColor,
                    selectedLabelColor = selectedLabelColor,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                    selectedBorderColor = selectedContainerColor
                )
            )
        }
    }
}
