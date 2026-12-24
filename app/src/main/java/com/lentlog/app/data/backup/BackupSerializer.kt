package com.lentlog.app.data.backup

import com.lentlog.app.data.local.LoanEntity
import com.lentlog.app.data.local.LoanWithRepayments
import com.lentlog.app.data.local.RepaymentEntity
import com.lentlog.app.domain.DateUtils
import com.lentlog.app.domain.LoanCalculations
import com.lentlog.app.domain.LoanDirection
import com.lentlog.app.domain.MoneyUtils
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class BackupFormat(val label: String) {
    JSON("JSON"),
    CSV("CSV")
}

sealed class BackupParseResult {
    data class Success(
        val payload: BackupPayload,
        val format: BackupFormat = BackupFormat.JSON,
        val effectiveVersion: Int = payload.schemaVersion ?: payload.version,
        val isLegacyBackup: Boolean = effectiveVersion < BackupSerializer.CURRENT_SCHEMA_VERSION
    ) : BackupParseResult() {
        val loanCount: Int get() = payload.loans.size
        val lentCount: Int
            get() = payload.loans.count {
                LoanDirection.parseBackupDirection(it.direction) == LoanDirection.LENT
            }
        val borrowedCount: Int
            get() = payload.loans.count {
                LoanDirection.parseBackupDirection(it.direction) == LoanDirection.BORROWED
            }
        val peopleCount: Int
            get() = payload.loans
                .map { LoanCalculations.normalizePersonKey(it.personName) }
                .toSet()
                .size
        val repaymentCount: Int get() = payload.loans.sumOf { it.repayments.size }
    }

    data class Error(val message: String) : BackupParseResult()
}

object BackupSerializer {
    const val CURRENT_SCHEMA_VERSION = 2

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private const val CSV_HEADER =
        "record_type,loan_key,person_name,amount,lent_date,due_date,note,created_at_millis,direction"

    fun exportToJson(
        items: List<LoanWithRepayments>,
        exportedAtEpochMillis: Long = System.currentTimeMillis()
    ): String {
        val payload = BackupPayload(
            version = CURRENT_SCHEMA_VERSION,
            schemaVersion = CURRENT_SCHEMA_VERSION,
            exportedAtEpochMillis = exportedAtEpochMillis,
            loans = items.map { item ->
                val direction = LoanDirection.fromStorage(item.loan.direction)
                BackupLoan(
                    personName = item.loan.personName,
                    amountMinor = item.loan.amountMinor,
                    lentDateEpochDay = item.loan.lentDateEpochDay,
                    dueDateEpochDay = item.loan.dueDateEpochDay,
                    note = item.loan.note,
                    createdAtEpochMillis = item.loan.createdAtEpochMillis,
                    direction = direction.storageValue,
                    repayments = item.repayments
                        .sortedWith(compareBy({ it.dateEpochDay }, { it.createdAtEpochMillis }, { it.id }))
                        .map { repayment ->
                            BackupRepayment(
                                amountMinor = repayment.amountMinor,
                                dateEpochDay = repayment.dateEpochDay,
                                note = repayment.note,
                                createdAtEpochMillis = repayment.createdAtEpochMillis
                            )
                        }
                )
            }
        )
        return json.encodeToString(payload)
    }

    fun exportToCsv(items: List<LoanWithRepayments>): String {
        val sb = StringBuilder()
        sb.appendLine(CSV_HEADER)
        items.forEachIndexed { index, item ->
            val key = "L${index + 1}"
            val direction = LoanDirection.fromStorage(item.loan.direction)
            sb.appendLine(
                listOf(
                    "LOAN",
                    key,
                    csvEscape(item.loan.personName),
                    MoneyUtils.minorToPlainInput(item.loan.amountMinor),
                    DateUtils.toIsoString(item.loan.lentDateEpochDay),
                    item.loan.dueDateEpochDay?.let { DateUtils.toIsoString(it) } ?: "",
                    csvEscape(item.loan.note),
                    item.loan.createdAtEpochMillis.toString(),
                    direction.csvValue
                ).joinToString(",")
            )
            item.repayments
                .sortedWith(compareBy({ it.dateEpochDay }, { it.createdAtEpochMillis }, { it.id }))
                .forEach { repayment ->
                    sb.appendLine(
                        listOf(
                            "REPAYMENT",
                            key,
                            csvEscape(item.loan.personName),
                            MoneyUtils.minorToPlainInput(repayment.amountMinor),
                            DateUtils.toIsoString(repayment.dateEpochDay),
                            "",
                            csvEscape(repayment.note),
                            repayment.createdAtEpochMillis.toString(),
                            direction.csvValue
                        ).joinToString(",")
                    )
                }
        }
        return sb.toString()
    }

    fun parseBackup(rawContent: String): BackupParseResult {
        val trimmed = rawContent.trimStart('\uFEFF').trim()
        if (trimmed.isEmpty()) {
            return BackupParseResult.Error("The selected file is empty.")
        }
        return if (trimmed.startsWith("{")) {
            parseJson(trimmed)
        } else {
            parseCsv(trimmed)
        }
    }

    private fun parseJson(content: String): BackupParseResult {
        return try {
            val payload = json.decodeFromString<BackupPayload>(content)
            val normalizedLoans = mutableListOf<BackupLoan>()
            for ((index, loan) in payload.loans.withIndex()) {
                if (loan.personName.isBlank() || loan.amountMinor <= 0L) {
                    return BackupParseResult.Error("Backup contains invalid loan or repayment amounts.")
                }
                if (loan.repayments.any { it.amountMinor <= 0L }) {
                    return BackupParseResult.Error("Backup contains invalid loan or repayment amounts.")
                }
                val parsedDirection = LoanDirection.parseBackupDirection(loan.direction)
                    ?: return BackupParseResult.Error(
                        "Unknown direction \"${loan.direction}\" on loan #${index + 1}. Expected LENT or BORROWED."
                    )
                normalizedLoans.add(loan.copy(direction = parsedDirection.storageValue))
            }

            val effectiveVersion = payload.schemaVersion ?: payload.version
            val isLegacy = effectiveVersion < CURRENT_SCHEMA_VERSION
            BackupParseResult.Success(
                payload = payload.copy(
                    version = effectiveVersion,
                    schemaVersion = payload.schemaVersion,
                    loans = normalizedLoans
                ),
                format = BackupFormat.JSON,
                effectiveVersion = effectiveVersion,
                isLegacyBackup = isLegacy
            )
        } catch (e: Exception) {
            BackupParseResult.Error("Could not read JSON backup: ${e.message ?: "invalid format"}")
        }
    }

    private fun parseCsv(content: String): BackupParseResult {
        val lines = parseCsvRows(content)
        if (lines.isEmpty()) {
            return BackupParseResult.Error("CSV file has no rows.")
        }
        val header = lines.first().map { it.trim().lowercase() }
        if (header.size < 5 || header[0] != "record_type" || header[1] != "loan_key") {
            return BackupParseResult.Error("Unrecognized CSV format. Please select a LentLog CSV export.")
        }
        val directionColumnIndex = header.indexOf("direction")
        val hasDirectionColumn = directionColumnIndex >= 0

        val loansByKey = LinkedHashMap<String, BackupLoan>()
        val repaymentsByKey = LinkedHashMap<String, MutableList<BackupRepayment>>()

        for (rowIndex in 1 until lines.size) {
            val cols = lines[rowIndex]
            if (cols.all { it.isBlank() }) continue
            val type = cols.getOrNull(0)?.trim()?.uppercase() ?: continue
            val key = cols.getOrNull(1)?.trim().orEmpty()
            val personName = cols.getOrNull(2)?.trim().orEmpty()
            val amountStr = cols.getOrNull(3)?.trim().orEmpty()
            val dateStr = cols.getOrNull(4)?.trim().orEmpty()
            val dueDateStr = cols.getOrNull(5)?.trim().orEmpty()
            val note = cols.getOrNull(6)?.trim().orEmpty()
            val createdAt = cols.getOrNull(7)?.trim()?.toLongOrNull() ?: System.currentTimeMillis()
            val rawDirection = if (hasDirectionColumn) cols.getOrNull(directionColumnIndex) else null

            val amountMinor = MoneyUtils.parseToMinorUnits(amountStr)
                ?: return BackupParseResult.Error("Invalid amount \"$amountStr\" on row ${rowIndex + 1}.")
            val dateEpochDay = DateUtils.parseIsoToEpochDay(dateStr)
                ?: return BackupParseResult.Error("Invalid date \"$dateStr\" on row ${rowIndex + 1}.")

            when (type) {
                "LOAN" -> {
                    if (personName.isBlank() || key.isBlank()) {
                        return BackupParseResult.Error("Missing borrower name or loan key on row ${rowIndex + 1}.")
                    }
                    val dueEpochDay = if (dueDateStr.isNotEmpty()) {
                        DateUtils.parseIsoToEpochDay(dueDateStr)
                            ?: return BackupParseResult.Error("Invalid due date \"$dueDateStr\" on row ${rowIndex + 1}.")
                    } else null
                    val direction = LoanDirection.parseBackupDirection(rawDirection)
                        ?: return BackupParseResult.Error(
                            "Invalid direction \"$rawDirection\" on row ${rowIndex + 1}. Expected Lent or Borrowed."
                        )
                    loansByKey[key] = BackupLoan(
                        personName = personName,
                        amountMinor = amountMinor,
                        lentDateEpochDay = dateEpochDay,
                        dueDateEpochDay = dueEpochDay,
                        note = note,
                        createdAtEpochMillis = createdAt,
                        direction = direction.storageValue
                    )
                }
                "REPAYMENT" -> {
                    if (key.isBlank()) {
                        return BackupParseResult.Error("Missing loan key on repayment row ${rowIndex + 1}.")
                    }
                    repaymentsByKey.getOrPut(key) { mutableListOf() }.add(
                        BackupRepayment(
                            amountMinor = amountMinor,
                            dateEpochDay = dateEpochDay,
                            note = note,
                            createdAtEpochMillis = createdAt
                        )
                    )
                }
            }
        }

        val combinedLoans = loansByKey.map { (key, loan) ->
            loan.copy(repayments = repaymentsByKey[key].orEmpty())
        }
        val effectiveVersion = if (hasDirectionColumn) CURRENT_SCHEMA_VERSION else 1
        return BackupParseResult.Success(
            payload = BackupPayload(
                version = effectiveVersion,
                schemaVersion = effectiveVersion,
                exportedAtEpochMillis = System.currentTimeMillis(),
                loans = combinedLoans
            ),
            format = BackupFormat.CSV,
            effectiveVersion = effectiveVersion,
            isLegacyBackup = !hasDirectionColumn
        )
    }

    fun toEntities(payload: BackupPayload): List<Pair<LoanEntity, List<RepaymentEntity>>> {
        val now = System.currentTimeMillis()
        return payload.loans.map { loan ->
            val normalizedDirection = LoanDirection.parseBackupDirection(loan.direction)
                ?: error("Invalid loan direction: ${loan.direction}")
            val entity = LoanEntity(
                id = 0L,
                personName = loan.personName.trim(),
                amountMinor = loan.amountMinor,
                lentDateEpochDay = loan.lentDateEpochDay,
                dueDateEpochDay = loan.dueDateEpochDay,
                note = loan.note.trim(),
                createdAtEpochMillis = if (loan.createdAtEpochMillis > 0L) loan.createdAtEpochMillis else now,
                direction = normalizedDirection.storageValue
            )
            val repaymentEntities = loan.repayments.map { repayment ->
                RepaymentEntity(
                    id = 0L,
                    loanId = 0L,
                    amountMinor = repayment.amountMinor,
                    dateEpochDay = repayment.dateEpochDay,
                    note = repayment.note.trim(),
                    createdAtEpochMillis = if (repayment.createdAtEpochMillis > 0L) repayment.createdAtEpochMillis else now
                )
            }
            entity to repaymentEntities
        }
    }

    private fun csvEscape(value: String): String {
        val sanitized = value.replace("\r\n", "\n").replace("\r", "\n")
        return if (sanitized.contains(',') || sanitized.contains('"') || sanitized.contains('\n')) {
            "\"${sanitized.replace("\"", "\"\"")}\""
        } else {
            sanitized
        }
    }

    private fun parseCsvRows(input: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val currentField = StringBuilder()
        var inQuotes = false
        var i = 0

        while (i < input.length) {
            val ch = input[i]
            when {
                inQuotes -> {
                    if (ch == '"') {
                        if (i + 1 < input.length && input[i + 1] == '"') {
                            currentField.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        currentField.append(ch)
                    }
                }
                ch == '"' -> inQuotes = true
                ch == ',' -> {
                    currentRow.add(currentField.toString())
                    currentField.clear()
                }
                ch == '\n' -> {
                    currentRow.add(currentField.toString())
                    currentField.clear()
                    rows.add(currentRow.toList())
                    currentRow.clear()
                }
                ch == '\r' -> {
                    // Handle CRLF cleanly
                    if (i + 1 < input.length && input[i + 1] == '\n') {
                        i++
                    }
                    currentRow.add(currentField.toString())
                    currentField.clear()
                    rows.add(currentRow.toList())
                    currentRow.clear()
                }
                else -> currentField.append(ch)
            }
            i++
        }

        if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentField.toString())
            rows.add(currentRow.toList())
        }
        return rows
    }
}
