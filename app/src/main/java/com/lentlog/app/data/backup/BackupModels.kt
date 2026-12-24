package com.lentlog.app.data.backup

import kotlinx.serialization.Serializable

@Serializable
data class BackupPayload(
    val version: Int = 1,
    val schemaVersion: Int? = null,
    val exportedAtEpochMillis: Long,
    val loans: List<BackupLoan>
)

@Serializable
data class BackupLoan(
    val personName: String,
    val amountMinor: Long,
    val lentDateEpochDay: Long,
    val dueDateEpochDay: Long? = null,
    val note: String = "",
    val createdAtEpochMillis: Long = 0L,
    val direction: String = "LENT",
    val repayments: List<BackupRepayment> = emptyList()
)

@Serializable
data class BackupRepayment(
    val amountMinor: Long,
    val dateEpochDay: Long,
    val note: String = "",
    val createdAtEpochMillis: Long = 0L
)
