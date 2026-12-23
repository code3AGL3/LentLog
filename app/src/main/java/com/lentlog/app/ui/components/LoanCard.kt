package com.lentlog.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lentlog.app.domain.DateUtils
import com.lentlog.app.domain.LoanStatus
import com.lentlog.app.domain.LoanSummary
import com.lentlog.app.domain.MoneyUtils
import com.lentlog.app.domain.PersonSummary
import com.lentlog.app.ui.theme.LentLogColors

@Composable
fun PersonSummaryCard(
    person: PersonSummary,
    currencySymbol: String,
    todayEpochDay: Long,
    onClick: () -> Unit,
    onAddLoanForPerson: () -> Unit,
    onRecordReturn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LentLogColors.semantic
    val isSettled = person.status == LoanStatus.SETTLED
    val isOverdue = person.status == LoanStatus.OVERDUE

    val primaryAmountText = if (isSettled) {
        MoneyUtils.formatCurrency(person.totalLentMinor, currencySymbol)
    } else {
        MoneyUtils.formatCurrency(person.remainingMinor, currencySymbol)
    }

    val amountColor = when (person.status) {
        LoanStatus.SETTLED -> semantic.settled
        LoanStatus.OVERDUE -> semantic.overdue
        LoanStatus.PENDING -> MaterialTheme.colorScheme.onSurface
    }

    val entrySummaryText = buildString {
        append(person.entryCount)
        append(if (person.entryCount == 1) " entry" else " entries")
        if (person.entryCount > 1) {
            val parts = buildList {
                if (person.overdueCount > 0) add("${person.overdueCount} overdue")
                val pendingOnly = person.activeCount - person.overdueCount
                if (pendingOnly > 0) add("$pendingOnly active")
                if (person.settledCount > 0) add("${person.settledCount} settled")
            }
            if (parts.isNotEmpty()) {
                append(" · ")
                append(parts.joinToString(", "))
            }
        }
    }

    val actions = buildList {
        add(
            OverflowMenuAction(
                label = "Open ledger",
                icon = Icons.AutoMirrored.Rounded.ListAlt,
                onClick = onClick
            )
        )
        add(
            OverflowMenuAction(
                label = "Add loan for ${person.displayName}",
                icon = Icons.Rounded.Add,
                onClick = onAddLoanForPerson
            )
        )
        if (!isSettled) {
            add(
                OverflowMenuAction(
                    label = "Record return",
                    icon = Icons.Rounded.Payments,
                    onClick = onRecordReturn
                )
            )
        }
    }

    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 6.dp, top = 16.dp, bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = person.displayName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusBadge(status = person.status)
                        Text(
                            text = entrySummaryText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = primaryAmountText,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = amountColor,
                        maxLines = 1
                    )
                    Text(
                        text = if (isSettled) "settled" else "left",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OverflowActionMenu(
                    actions = actions,
                    contentDescription = "Actions for ${person.displayName}"
                )
            }

            if (person.isPartiallyRepaid) {
                Spacer(modifier = Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { person.repaymentProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 12.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = if (isOverdue) semantic.overdue else semantic.settled,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Lent ${MoneyUtils.formatCurrency(person.totalLentMinor, currencySymbol)} · " +
                        "Returned ${MoneyUtils.formatCurrency(person.totalReturnedMinor, currencySymbol)}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                val dueDay = person.earliestDueEpochDay
                if (dueDay != null && !isSettled) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = DateUtils.formatRelativeDue(dueDay, todayEpochDay),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = if (isOverdue) semantic.overdue else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (isSettled) {
                    val lastReturnDay = person.repayments.firstOrNull()?.repayment?.dateEpochDay
                    if (lastReturnDay != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        MetadataPill(
                            label = "Settled",
                            value = DateUtils.formatEpochDay(lastReturnDay),
                            valueColor = semantic.settled
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LoanCard(
    summary: LoanSummary,
    currencySymbol: String,
    todayEpochDay: Long,
    onClick: () -> Unit,
    onRecordReturn: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LentLogColors.semantic
    val isSettled = summary.status == LoanStatus.SETTLED
    val isOverdue = summary.status == LoanStatus.OVERDUE

    val primaryAmountText = if (isSettled) {
        MoneyUtils.formatCurrency(summary.loan.amountMinor, currencySymbol)
    } else {
        MoneyUtils.formatCurrency(summary.remainingMinor, currencySymbol)
    }

    val amountColor = when (summary.status) {
        LoanStatus.SETTLED -> semantic.settled
        LoanStatus.OVERDUE -> semantic.overdue
        LoanStatus.PENDING -> MaterialTheme.colorScheme.onSurface
    }

    val actions = buildList {
        if (!isSettled) {
            add(
                OverflowMenuAction(
                    label = "Record Return",
                    icon = Icons.Rounded.Payments,
                    onClick = onRecordReturn
                )
            )
        }
        add(
            OverflowMenuAction(
                label = "Edit",
                icon = Icons.Rounded.Edit,
                onClick = onEdit
            )
        )
        add(
            OverflowMenuAction(
                label = "Delete",
                icon = Icons.Rounded.DeleteOutline,
                destructive = true,
                onClick = onDelete
            )
        )
    }

    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 6.dp, top = 16.dp, bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = summary.loan.personName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusBadge(status = summary.status)
                        if (isSettled) {
                            Text(
                                text = "Repaid in full",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.settled
                            )
                        } else if (summary.isPartiallyRepaid) {
                            Text(
                                text = "of ${MoneyUtils.formatCurrency(summary.loan.amountMinor, currencySymbol)}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = primaryAmountText,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = amountColor,
                        maxLines = 1
                    )
                    Text(
                        text = if (isSettled) "settled" else "left",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OverflowActionMenu(
                    actions = actions,
                    contentDescription = "Actions for ${summary.loan.personName}"
                )
            }

            if (summary.isPartiallyRepaid) {
                Spacer(modifier = Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { summary.repaymentProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 12.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = if (isOverdue) semantic.overdue else semantic.settled,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MetadataPill(
                    label = "Lent",
                    value = DateUtils.formatEpochDay(summary.loan.lentDateEpochDay)
                )

                val dueDay = summary.loan.dueDateEpochDay
                if (dueDay != null && !isSettled) {
                    Text(
                        text = DateUtils.formatRelativeDue(dueDay, todayEpochDay),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = if (isOverdue) semantic.overdue else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (isSettled) {
                    val lastReturnDay = summary.repayments.firstOrNull()?.dateEpochDay
                    if (lastReturnDay != null) {
                        MetadataPill(
                            label = "Settled",
                            value = DateUtils.formatEpochDay(lastReturnDay),
                            valueColor = semantic.settled
                        )
                    }
                }
            }

            if (summary.loan.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = summary.loan.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 12.dp)
                )
            }
        }
    }
}
