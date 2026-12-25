package com.lentlog.app.ui.logs

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lentlog.app.data.logs.ErrorLogEntry
import com.lentlog.app.data.logs.ErrorLogManager
import com.lentlog.app.data.preferences.ThemeMode
import com.lentlog.app.ui.components.EmptyStateView
import com.lentlog.app.ui.lock.AppLockManager
import com.lentlog.app.ui.lock.ProtectOverlayWindow
import com.lentlog.app.ui.theme.LentLogColors
import com.lentlog.app.ui.theme.LentLogTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ErrorLogsScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialLogs: List<ErrorLogEntry>? = null
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    var logs by remember { mutableStateOf(initialLogs ?: emptyList()) }
    var expandedId by remember { mutableStateOf<String?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (initialLogs == null) {
            logs = ErrorLogManager.getLogs(context)
        }
    }

    fun copyText(label: String, text: String, confirmation: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
            coroutineScope.launch { snackbarHostState.showSnackbar(confirmation) }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Error logs",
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
                    if (logs.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                copyText(
                                    label = "LentLog error logs",
                                    text = ErrorLogManager.formatAllForShare(logs),
                                    confirmation = "Copied ${logs.size} log(s) to clipboard."
                                )
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy all"
                            )
                        }
                        IconButton(
                            onClick = {
                                val text = ErrorLogManager.formatAllForShare(logs)
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "LentLog Error Logs")
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                AppLockManager.suppressNextExternalLaunch()
                                try {
                                    context.startActivity(
                                        Intent.createChooser(sendIntent, "Share error logs")
                                    )
                                } catch (_: ActivityNotFoundException) {
                                    AppLockManager.clearSuppress()
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("No app available to share logs.")
                                    }
                                } catch (_: Exception) {
                                    AppLockManager.clearSuppress()
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Could not share logs.")
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share logs"
                            )
                        }
                        IconButton(onClick = { showClearDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Clear logs"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background
                ),
                scrollBehavior = scrollBehavior
            )
        }
    ) { innerPadding ->
        if (logs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateView(
                    icon = Icons.Rounded.BugReport,
                    title = "No errors recorded",
                    subtitle = "Crash and error diagnostics stay strictly on this device. No names, remarks, or amounts are ever stored."
                )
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "privacy_note") {
                    Text(
                        text = "Stored strictly on this device (latest ${ErrorLogManager.MAX_ENTRIES} entries). No names, remarks, amounts, or backup contents are logged.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }

                items(items = logs, key = { it.id }) { entry ->
                    ErrorLogCard(
                        entry = entry,
                        expanded = expandedId == entry.id,
                        onToggleExpand = {
                            expandedId = if (expandedId == entry.id) null else entry.id
                        },
                        onCopy = {
                            copyText(
                                label = "LentLog error log",
                                text = ErrorLogManager.formatEntryForShare(entry),
                                confirmation = "Copied log entry."
                            )
                        }
                    )
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = {
                ProtectOverlayWindow()
                Text("Clear error logs?")
            },
            text = {
                Text("This removes all ${logs.size} diagnostic log(s) stored on this device.")
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        ErrorLogManager.clearLogs(context)
                        logs = emptyList()
                        expandedId = null
                        showClearDialog = false
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Error logs cleared.")
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = LentLogColors.semantic.overdue
                    )
                ) {
                    Text("Clear")
                }
            }
        )
    }
}

@Composable
private fun ErrorLogCard(
    entry: ErrorLogEntry,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onCopy: () -> Unit
) {
    val semantic = LentLogColors.semantic
    val isCrash = entry.type == ErrorLogManager.TYPE_CRASH
    val apiLevel = remember(entry.androidRelease) {
        Regex("API\\s+(\\d+)").find(entry.androidRelease)?.groupValues?.getOrNull(1)
    }
    val metaLine = buildString {
        append("v${entry.versionName}")
        if (apiLevel != null) append(" · API $apiLevel")
        if (entry.source.isNotBlank()) append(" · ${entry.source}")
    }
    val shortException = entry.exceptionClass.substringAfterLast('.')

    Surface(
        onClick = onToggleExpand,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, LentLogColors.cardBorder),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = if (isCrash) semantic.overdueContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (isCrash) semantic.onOverdueContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = entry.type,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = ErrorLogManager.formatTimestamp(entry.timestampMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy log",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = metaLine,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = shortException,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = if (expanded) Int.MAX_VALUE else 1,
                overflow = TextOverflow.Ellipsis
            )

            if (entry.message.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = entry.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (expanded) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${entry.device} · Android ${entry.androidRelease} · Thread: ${entry.threadName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = entry.stackTrace.ifBlank { "No stack trace available." },
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            softWrap = false,
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Error Logs - Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun ErrorLogsLightPreview() {
    LentLogTheme(themeMode = ThemeMode.LIGHT, dynamicColor = false) {
        ErrorLogsScreen(
            onNavigateBack = {},
            initialLogs = listOf(
                ErrorLogEntry(
                    id = "1",
                    timestampMillis = 1766620800000L,
                    type = ErrorLogManager.TYPE_ERROR,
                    source = "PDF export",
                    versionName = "0.1.7",
                    versionCode = 15,
                    androidRelease = "16 (API 36)",
                    device = "Samsung SM-S928B",
                    threadName = "DefaultDispatcher-worker-1",
                    exceptionClass = "java.io.IOException",
                    message = "Unable to open destination file.",
                    stackTrace = "java.io.IOException: Unable to open destination file.\n\tat com.lentlog.app.ui.detail.StatementPdfGenerator.writeToUri"
                )
            )
        )
    }
}
