package com.lentlog.app.data.backup

import com.lentlog.app.data.local.LoanEntity
import com.lentlog.app.data.local.LoanWithRepayments
import com.lentlog.app.data.local.RepaymentEntity
import com.lentlog.app.domain.DateUtils
import com.lentlog.app.domain.MoneyUtils
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

sealed class BackupParseResult {
    data class Success(val payload: BackupPayload) : BackupParseResult() {
        val loanCount: Int get() = payload.loans.size
        val repaymentCount: Int get() = payload.loans.sumOf { it.repayments.size }
    }

    data class Error(val message: String) : BackupParseResult()
}

object BackupSerializer {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private const val CSV_HEADER =
        "record_type,loan_key,person_name,amount,lent_date,due_date,note,created_at_millis"

    fun exportToJson(
        items: List<LoanWithRepayments>,
        exportedAtEpochMillis: Long = System.currentTimeMillis()
    ): String {
        val payload = BackupPayload(
            version = 1,
            exportedAtEpochMillis = exportedAtEpochMillis,
            loans = items.map { item ->
                BackupLoan(
                    personName = item.loan.personName,
                    amountMinor = item.loan.amountMinor,
                    lentDateEpochDay = item.loan.lentDateEpochDay,
                    dueDateEpochDay = item.loan.dueDateEpochDay,
                    note = item.loan.note,
                    createdAtEpochMillis = item.loan.createdAtEpochMillis,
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
            sb.appendLine(
                listOf(
                    "LOAN",
                    key,
                    csvEscape(item.loan.personName),
                    MoneyUtils.minorToPlainInput(item.loan.amountMinor),
                    DateUtils.toIsoString(item.loan.lentDateEpochDay),
                    item.loan.dueDateEpochDay?.let { DateUtils.toIsoString(it) } ?: "",
                    csvEscape(item.loan.note),
                    item.loan.createdAtEpochMillis.toString()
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
                            repayment.createdAtEpochMillis.toString()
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
            val invalidLoan = payload.loans.any { it.personName.isBlank() || it.amountMinor <= 0L }
            val invalidRepayment = payload.loans.any { loan ->
                loan.repayments.any { it.amountMinor <= 0L }
            }
            if (invalidLoan || invalidRepayment) {
                BackupParseResult.Error("Backup contains invalid loan or repayment amounts.")
            } else {
                BackupParseResult.Success(payload)
            }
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
                    loansByKey[key] = BackupLoan(
                        personName = personName,
                        amountMinor = amountMinor,
                        lentDateEpochDay = dateEpochDay,
                        dueDateEpochDay = dueEpochDay,
                        note = note,
                        createdAtEpochMillis = createdAt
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
        return BackupParseResult.Success(
            BackupPayload(
                version = 1,
                exportedAtEpochMillis = System.currentTimeMillis(),
                loans = combinedLoans
            )
        )
    }

    fun toEntities(payload: BackupPayload): List<Pair<LoanEntity, List<RepaymentEntity>>> {
        val now = System.currentTimeMillis()
        return payload.loans.map { loan ->
            val entity = LoanEntity(
                id = 0L,
                personName = loan.personName.trim(),
                amountMinor = loan.amountMinor,
                lentDateEpochDay = loan.lentDateEpochDay,
                dueDateEpochDay = loan.dueDateEpochDay,
                note = loan.note.trim(),
                createdAtEpochMillis = if (loan.createdAtEpochMillis > 0L) loan.createdAtEpochMillis else now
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
