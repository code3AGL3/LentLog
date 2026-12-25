package com.lentlog.app.ui.editor

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.lentlog.app.data.logs.ErrorLogManager
import com.lentlog.app.domain.ContactNameHelper
import com.lentlog.app.domain.DateUtils
import com.lentlog.app.domain.LoanDirection
import com.lentlog.app.domain.LoanRecord
import com.lentlog.app.domain.MoneyUtils
import com.lentlog.app.ui.lock.AppLockManager
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LoanEditorSheet(
    currencySymbol: String,
    borrowerSuggestions: List<String>,
    editingLoan: LoanRecord? = null,
    initialPersonName: String = "",
    initialDirection: LoanDirection = LoanDirection.LENT,
    existingReturnedMinor: Long = 0L,
    onDismiss: () -> Unit,
    onSave: (
        id: Long?,
        personName: String,
        amountMinor: Long,
        lentDateEpochDay: Long,
        dueDateEpochDay: Long?,
        note: String,
        direction: LoanDirection
    ) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val sheetSnackbarHostState = remember { SnackbarHostState() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val formatMode = com.lentlog.app.ui.theme.LentLogColors.numberFormatMode
    val today = remember { DateUtils.todayEpochDay() }
    val directionLocked = editingLoan != null && existingReturnedMinor > 0L

    var directionName by rememberSaveable(editingLoan?.id, initialDirection) {
        mutableStateOf((editingLoan?.direction ?: initialDirection).name)
    }
    val selectedDirection = remember(directionName) {
        LoanDirection.fromStorage(directionName)
    }

    var personName by rememberSaveable(editingLoan?.id, initialPersonName) {
        mutableStateOf(editingLoan?.personName ?: initialPersonName)
    }
    var amountText by rememberSaveable(editingLoan?.id) {
        mutableStateOf(editingLoan?.let { MoneyUtils.minorToPlainInput(it.amountMinor) }.orEmpty())
    }
    var lentDateEpochDay by rememberSaveable(editingLoan?.id) {
        mutableLongStateOf(editingLoan?.lentDateEpochDay ?: today)
    }
    var dueDateEpochDay by rememberSaveable(editingLoan?.id) {
        mutableStateOf(editingLoan?.dueDateEpochDay)
    }
    var note by rememberSaveable(editingLoan?.id) {
        mutableStateOf(editingLoan?.note.orEmpty())
    }

    var nameError by remember { mutableStateOf<String?>(null) }
    var amountError by remember { mutableStateOf<String?>(null) }
    var dateError by remember { mutableStateOf<String?>(null) }

    var showLentDatePicker by remember { mutableStateOf(false) }
    var showDueDatePicker by remember { mutableStateOf(false) }

    // Uses Android's system contact picker Intent — requires ZERO READ_CONTACTS permission.
    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val contactUri = result.data?.data ?: run {
            coroutineScope.launch {
                sheetSnackbarHostState.showSnackbar("Couldn't read contact name — please type it manually.")
            }
            return@rememberLauncherForActivityResult
        }

        val pickedName = runCatching {
            val resolver = context.contentResolver
            val primary = runCatching {
                resolver.query(
                    contactUri,
                    arrayOf(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
            }.getOrNull()

            ContactNameHelper.sanitizePickedName(primary) ?: run {
                val fallback = resolver.query(
                    contactUri,
                    arrayOf(ContactsContract.Contacts.DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
                ContactNameHelper.sanitizePickedName(fallback)
            }
        }.onFailure { err ->
            // Do NOT log contact name or URI details to preserve privacy.
            ErrorLogManager.recordNonFatal(
                context,
                "Contact picker",
                IllegalStateException(err.javaClass.simpleName)
            )
        }.getOrNull()

        if (pickedName != null) {
            personName = pickedName
            nameError = null
        } else {
            coroutineScope.launch {
                sheetSnackbarHostState.showSnackbar("Couldn't read contact name — please type it manually.")
            }
        }
    }

    val matchingSuggestions = remember(personName, borrowerSuggestions) {
        val query = personName.trim()
        borrowerSuggestions
            .filter { name ->
                !name.equals(query, ignoreCase = true) &&
                    (query.isEmpty() || name.contains(query, ignoreCase = true))
            }
            .take(5)
    }

    val isBorrowed = selectedDirection == LoanDirection.BORROWED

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
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = if (editingLoan == null) "Log an entry" else "Edit entry",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Stored privately on this device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    LoanDirection.entries.forEachIndexed { index, option ->
                        SegmentedButton(
                            selected = selectedDirection == option,
                            onClick = { if (!directionLocked) directionName = option.name },
                            enabled = !directionLocked,
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = LoanDirection.entries.size
                            ),
                            label = {
                                Text(
                                    text = option.label,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                    }
                }

                if (directionLocked) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Direction is locked because repayments are already recorded for this entry.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = personName,
                    onValueChange = {
                        personName = it
                        nameError = null
                    },
                    label = { Text("Person name") },
                    placeholder = { Text("e.g. Aarav") },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                val pickIntent = Intent(
                                    Intent.ACTION_PICK,
                                    ContactsContract.Contacts.CONTENT_URI
                                )
                                AppLockManager.suppressNextExternalLaunch()
                                try {
                                    contactPickerLauncher.launch(pickIntent)
                                } catch (_: ActivityNotFoundException) {
                                    AppLockManager.clearSuppress()
                                    coroutineScope.launch {
                                        sheetSnackbarHostState.showSnackbar(
                                            "No contacts app found — type the name manually."
                                        )
                                    }
                                } catch (e: Exception) {
                                    AppLockManager.clearSuppress()
                                    ErrorLogManager.recordNonFatal(
                                        context,
                                        "Contact picker",
                                        IllegalStateException(e.javaClass.simpleName)
                                    )
                                    coroutineScope.launch {
                                        sheetSnackbarHostState.showSnackbar(
                                            "Couldn't open contacts — type the name manually."
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Contacts,
                                contentDescription = "Pick name from contacts"
                            )
                        }
                    },
                    singleLine = true,
                    isError = nameError != null,
                    supportingText = nameError?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (matchingSuggestions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        matchingSuggestions.forEach { suggestion ->
                            AssistChip(
                                onClick = {
                                    personName = suggestion
                                    nameError = null
                                },
                                label = {
                                    Text(
                                        text = suggestion,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        amountText = raw.filter { it.isDigit() || it == '.' }
                        amountError = null
                    },
                    label = { Text("Amount") },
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

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DateSelectorField(
                        label = if (isBorrowed) "Date borrowed" else "Date lent",
                        valueText = DateUtils.formatEpochDayFull(lentDateEpochDay),
                        icon = Icons.Rounded.CalendarToday,
                        onClick = { showLentDatePicker = true },
                        modifier = Modifier.weight(1f)
                    )

                    DateSelectorField(
                        label = "Due date",
                        valueText = dueDateEpochDay?.let { DateUtils.formatEpochDayFull(it) } ?: "Optional",
                        icon = Icons.Rounded.Event,
                        isPlaceholder = dueDateEpochDay == null,
                        onClick = { showDueDatePicker = true },
                        onClear = if (dueDateEpochDay != null) {
                            {
                                dueDateEpochDay = null
                                dateError = null
                            }
                        } else null,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(androidx.compose.foundation.rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    com.lentlog.app.domain.DueDatePreset.entries.forEach { preset ->
                        val targetDay = preset.applyTo(lentDateEpochDay)
                        val selected = dueDateEpochDay == targetDay
                        androidx.compose.material3.FilterChip(
                            selected = selected,
                            onClick = {
                                dueDateEpochDay = targetDay
                                dateError = null
                            },
                            label = {
                                Text(
                                    text = preset.label,
                                    maxLines = 1,
                                    softWrap = false,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        )
                    }
                    if (dueDateEpochDay != null) {
                        androidx.compose.material3.FilterChip(
                            selected = false,
                            onClick = {
                                dueDateEpochDay = null
                                dateError = null
                            },
                            label = {
                                Text(
                                    text = "Clear",
                                    maxLines = 1,
                                    softWrap = false,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        )
                    }
                }

                if (dateError != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = dateError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note or reason (optional)") },
                    placeholder = { Text("Dinner split, rent deposit…") },
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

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
                        val trimmedName = personName.trim()
                        val parsedAmount = MoneyUtils.parseToMinorUnits(amountText)
                        var valid = true

                        if (trimmedName.isEmpty()) {
                            nameError = "Please enter a name"
                            valid = false
                        }
                        if (parsedAmount == null) {
                            amountError = "Enter a valid positive amount"
                            valid = false
                        } else if (existingReturnedMinor > 0L && parsedAmount < existingReturnedMinor) {
                            amountError = "Cannot be less than ${
                                MoneyUtils.formatCurrency(
                                    existingReturnedMinor,
                                    currencySymbol,
                                    formatMode = formatMode
                                )
                            } already repaid"
                            valid = false
                        }
                        val due = dueDateEpochDay
                        if (due != null && due < lentDateEpochDay) {
                            dateError = if (isBorrowed) {
                                "Due date cannot be before the borrowed date"
                            } else {
                                "Due date cannot be before the lent date"
                            }
                            valid = false
                        }

                        if (valid && parsedAmount != null) {
                            onSave(
                                editingLoan?.id,
                                trimmedName,
                                parsedAmount,
                                lentDateEpochDay,
                                due,
                                note.trim(),
                                if (directionLocked) editingLoan!!.direction else selectedDirection
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        text = if (editingLoan == null) {
                            if (isBorrowed) "Save borrowed" else "Save lent"
                        } else {
                            "Update"
                        },
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            SnackbarHost(hostState = sheetSnackbarHostState)
        }
    }

    if (showLentDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.epochDayToPickerMillis(lentDateEpochDay)
        )
        DatePickerDialog(
            onDismissRequest = { showLentDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            lentDateEpochDay = DateUtils.pickerMillisToEpochDay(millis)
                            dateError = null
                        }
                        showLentDatePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLentDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            com.lentlog.app.ui.lock.ProtectOverlayWindow()
            DatePicker(state = pickerState)
        }
    }

    if (showDueDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.epochDayToPickerMillis(
                dueDateEpochDay ?: maxOf(today, lentDateEpochDay)
            )
        )
        DatePickerDialog(
            onDismissRequest = { showDueDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            dueDateEpochDay = DateUtils.pickerMillisToEpochDay(millis)
                            dateError = null
                        }
                        showDueDatePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDueDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            com.lentlog.app.ui.lock.ProtectOverlayWindow()
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun DateSelectorField(
    label: String,
    valueText: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPlaceholder: Boolean = false,
    onClear: (() -> Unit)? = null
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(
            start = 12.dp,
            end = if (onClear != null) 4.dp else 12.dp,
            top = 10.dp,
            bottom = 10.dp
        ),
        modifier = modifier.heightIn(min = 58.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isPlaceholder) FontWeight.Normal else FontWeight.Medium
                    ),
                    color = if (isPlaceholder) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }
            if (onClear != null) {
                IconButton(
                    onClick = onClear,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear due date",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
