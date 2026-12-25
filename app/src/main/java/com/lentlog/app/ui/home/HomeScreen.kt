package com.lentlog.app.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lentlog.app.domain.DashboardTotals
import com.lentlog.app.domain.LoanDirection
import com.lentlog.app.domain.LoanStatus
import com.lentlog.app.domain.MoneyUtils
import com.lentlog.app.domain.PeopleFilterCounts
import com.lentlog.app.domain.PersonDirectionFilter
import com.lentlog.app.domain.PersonSummary
import com.lentlog.app.domain.RepaymentAllocation
import com.lentlog.app.ui.changelog.ChangelogEntry
import com.lentlog.app.ui.changelog.WhatsNewModalSheet
import com.lentlog.app.ui.components.EmptyStateView
import com.lentlog.app.ui.components.PersonSummaryCard
import com.lentlog.app.ui.editor.LoanEditorSheet
import com.lentlog.app.ui.editor.RecordRepaymentSheet
import com.lentlog.app.ui.theme.LentLogColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onSelectFilter: (LoanStatus) -> Unit,
    onSelectDirectionFilter: (PersonDirectionFilter) -> Unit = {},
    onSearchQueryChange: (String) -> Unit,
    onOpenPersonLedger: (personKey: String) -> Unit,
    onOpenSettings: () -> Unit,
    onSaveLoan: (
        id: Long?,
        personName: String,
        amountMinor: Long,
        lentDateEpochDay: Long,
        dueDateEpochDay: Long?,
        note: String,
        direction: LoanDirection
    ) -> Unit,
    onRecordRepayment: (loanId: Long, amountMinor: Long, dateEpochDay: Long, note: String) -> Unit,
    onRecordSplitRepayments: (
        allocations: List<RepaymentAllocation>,
        dateEpochDay: Long,
        note: String
    ) -> Unit,
    modifier: Modifier = Modifier,
    whatsNewEntry: ChangelogEntry? = null,
    onDismissWhatsNew: () -> Unit = {},
    onViewFullChangelog: () -> Unit = {}
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    var showLoanEditor by remember { mutableStateOf(false) }
    var prefillPersonName by remember { mutableStateOf("") }
    var prefillDirection by remember { mutableStateOf(LoanDirection.LENT) }
    var recordingReturnForPerson by remember { mutableStateOf<PersonSummary?>(null) }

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
                    scrolledContainerColor = MaterialTheme.colorScheme.background
                ),
                scrollBehavior = scrollBehavior
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    prefillPersonName = ""
                    prefillDirection = if (uiState.selectedDirectionFilter == PersonDirectionFilter.BORROWED) {
                        LoanDirection.BORROWED
                    } else {
                        LoanDirection.LENT
                    }
                    showLoanEditor = true
                },
                shape = RoundedCornerShape(18.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Log new entry"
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
                    val searchShape = RoundedCornerShape(999.dp)
                    TextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = {
                            Text(
                                text = "Search name, remark, or amount",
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
                        shape = searchShape,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(BorderStroke(1.dp, LentLogColors.cardBorder), searchShape)
                    )

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        PersonDirectionFilter.entries.forEachIndexed { index, option ->
                            SegmentedButton(
                                selected = uiState.selectedDirectionFilter == option,
                                onClick = { onSelectDirectionFilter(option) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = PersonDirectionFilter.entries.size
                                ),
                                label = {
                                    Text(
                                        text = option.label,
                                        maxLines = 1,
                                        softWrap = false,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val openLoanCount = uiState.totals.pendingCount + uiState.totals.overdueCount
                        Text(
                            text = "By person",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$openLoanCount open ${if (openLoanCount == 1) "entry" else "entries"}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    FilterChipsRow(
                        selectedFilter = uiState.selectedFilter,
                        counts = uiState.peopleCounts,
                        onSelectFilter = onSelectFilter
                    )
                }
            }

            if (uiState.filteredPeople.isEmpty() && !uiState.isLoading) {
                item(key = "empty_state") {
                    val directionNoun = when (uiState.selectedDirectionFilter) {
                        PersonDirectionFilter.ALL -> "entries"
                        PersonDirectionFilter.LENT -> "lent entries"
                        PersonDirectionFilter.BORROWED -> "borrowed entries"
                    }
                    val (icon, title, subtitle) = when {
                        uiState.searchQuery.isNotBlank() -> Triple(
                            Icons.Rounded.Search,
                            "No matches found",
                            "No ${uiState.selectedFilter.name.lowercase()} people match \"${uiState.searchQuery.trim()}\"."
                        )
                        !uiState.hasAnyLoans -> Triple(
                            Icons.AutoMirrored.Rounded.ReceiptLong,
                            "Your ledger is empty",
                            "Tap + to log money you've lent or borrowed. Everything stays offline on your phone."
                        )
                        uiState.selectedFilter == LoanStatus.OVERDUE -> Triple(
                            Icons.Rounded.CheckCircleOutline,
                            "Nothing overdue",
                            "You're all caught up on expected return dates for $directionNoun."
                        )
                        uiState.selectedFilter == LoanStatus.PENDING -> Triple(
                            Icons.Rounded.CheckCircleOutline,
                            "No pending balances",
                            "People with remaining $directionNoun will appear here."
                        )
                        else -> Triple(
                            Icons.AutoMirrored.Rounded.ReceiptLong,
                            "No settled ledgers yet",
                            "People move here automatically once all their $directionNoun are settled."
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
                    items = uiState.filteredPeople,
                    key = { it.personKey }
                ) { person ->
                    PersonSummaryCard(
                        person = person,
                        currencySymbol = uiState.currencySymbol,
                        todayEpochDay = uiState.todayEpochDay,
                        searchMatchHint = uiState.searchMatchHints[person.personKey],
                        onClick = { onOpenPersonLedger(person.personKey) },
                        onAddLoanForPerson = {
                            prefillPersonName = person.displayName
                            prefillDirection = when (uiState.selectedDirectionFilter) {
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
                        onRecordReturn = { recordingReturnForPerson = person }
                    )
                }
            }
        }
    }

    if (showLoanEditor) {
        LoanEditorSheet(
            currencySymbol = uiState.currencySymbol,
            borrowerSuggestions = uiState.borrowerSuggestions,
            initialPersonName = prefillPersonName,
            initialDirection = prefillDirection,
            onDismiss = {
                showLoanEditor = false
                prefillPersonName = ""
            },
            onSave = { id, name, amountMinor, lentDay, dueDay, note, direction ->
                onSaveLoan(id, name, amountMinor, lentDay, dueDay, note, direction)
                showLoanEditor = false
                prefillPersonName = ""
            }
        )
    }

    val returnTarget = recordingReturnForPerson
    if (returnTarget != null && returnTarget.unpaidEntriesOldestFirst.isNotEmpty()) {
        val initialDirection = when (uiState.selectedDirectionFilter) {
            PersonDirectionFilter.LENT -> LoanDirection.LENT
            PersonDirectionFilter.BORROWED -> LoanDirection.BORROWED
            PersonDirectionFilter.ALL -> null
        }
        RecordRepaymentSheet(
            personName = returnTarget.displayName,
            currencySymbol = uiState.currencySymbol,
            unpaidEntries = returnTarget.unpaidEntriesOldestFirst,
            initialDirection = initialDirection,
            onDismiss = { recordingReturnForPerson = null },
            onSaveSingle = { _, loanId, amountMinor, dateEpochDay, note ->
                onRecordRepayment(loanId, amountMinor, dateEpochDay, note)
                recordingReturnForPerson = null
            },
            onSaveSplit = { allocations, dateEpochDay, note ->
                onRecordSplitRepayments(allocations, dateEpochDay, note)
                recordingReturnForPerson = null
            }
        )
    }

    if (whatsNewEntry != null) {
        WhatsNewModalSheet(
            entry = whatsNewEntry,
            onDismiss = onDismissWhatsNew,
            onViewFullChangelog = onViewFullChangelog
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
    val formatMode = LentLogColors.numberFormatMode
    val net = totals.netBalanceMinor
    val netSubtitle = when {
        net > 0L -> "You're owed"
        net < 0L -> "You owe"
        else -> "All settled"
    }
    val netColor = when {
        net > 0L -> MaterialTheme.colorScheme.onSurface
        net < 0L -> semantic.borrowed
        else -> semantic.settled
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, LentLogColors.cardBorder),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Text(
                text = "Net balance",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = MoneyUtils.formatCurrency(kotlin.math.abs(net), currencySymbol, formatMode = formatMode),
                    style = MaterialTheme.typography.displaySmall,
                    color = netColor
                )
                Text(
                    text = netSubtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = when {
                        net > 0L -> semantic.settled
                        net < 0L -> semantic.borrowed
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(bottom = 5.dp)
                )
            }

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
                        text = "To receive",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = MoneyUtils.formatCurrency(totals.toReceiveMinor, currencySymbol, formatMode = formatMode),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (totals.toReceiveMinor > 0L) {
                            semantic.settled
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "To pay",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = MoneyUtils.formatCurrency(totals.toPayMinor, currencySymbol, formatMode = formatMode),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (totals.toPayMinor > 0L) {
                            semantic.borrowed
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(0.85f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOverdueClick)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "Overdue",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${totals.overdueCount} ${if (totals.overdueCount == 1) "entry" else "entries"}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (totals.overdueCount > 0) {
                            semantic.overdue
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterChipsRow(
    selectedFilter: LoanStatus,
    counts: PeopleFilterCounts,
    onSelectFilter: (LoanStatus) -> Unit
) {
    val semantic = LentLogColors.semantic

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val items = listOf(
            Triple(LoanStatus.PENDING, "Pending", counts.pendingPeopleCount),
            Triple(LoanStatus.OVERDUE, "Overdue", counts.overduePeopleCount),
            Triple(LoanStatus.SETTLED, "Settled", counts.settledPeopleCount)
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
                    borderColor = LentLogColors.cardBorder,
                    selectedBorderColor = selectedContainerColor
                )
            )
        }
    }
}
