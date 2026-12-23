package com.lentlog.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.lentlog.app.domain.RepaymentRecord

@Entity(
    tableName = "repayments",
    foreignKeys = [
        ForeignKey(
            entity = LoanEntity::class,
            parentColumns = ["id"],
            childColumns = ["loan_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["loan_id"]),
        Index(value = ["date_epoch_day"])
    ]
)
data class RepaymentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "loan_id")
    val loanId: Long,
    @ColumnInfo(name = "amount_minor")
    val amountMinor: Long,
    @ColumnInfo(name = "date_epoch_day")
    val dateEpochDay: Long,
    @ColumnInfo(name = "note")
    val note: String,
    @ColumnInfo(name = "created_at_epoch_millis")
    val createdAtEpochMillis: Long
) {
    fun toDomain(): RepaymentRecord = RepaymentRecord(
        id = id,
        loanId = loanId,
        amountMinor = amountMinor,
        dateEpochDay = dateEpochDay,
        note = note,
        createdAtEpochMillis = createdAtEpochMillis
    )
}
