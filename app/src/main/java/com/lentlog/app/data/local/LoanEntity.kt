package com.lentlog.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.lentlog.app.domain.LoanDirection
import com.lentlog.app.domain.LoanRecord

@Entity(
    tableName = "loans",
    indices = [
        Index(value = ["person_name"]),
        Index(value = ["due_date_epoch_day"])
    ]
)
data class LoanEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "person_name")
    val personName: String,
    @ColumnInfo(name = "amount_minor")
    val amountMinor: Long,
    @ColumnInfo(name = "lent_date_epoch_day")
    val lentDateEpochDay: Long,
    @ColumnInfo(name = "due_date_epoch_day")
    val dueDateEpochDay: Long?,
    @ColumnInfo(name = "note")
    val note: String,
    @ColumnInfo(name = "created_at_epoch_millis")
    val createdAtEpochMillis: Long,
    @ColumnInfo(name = "direction", defaultValue = "LENT")
    val direction: String = LoanDirection.LENT.storageValue
) {
    fun toDomain(): LoanRecord = LoanRecord(
        id = id,
        personName = personName,
        amountMinor = amountMinor,
        lentDateEpochDay = lentDateEpochDay,
        dueDateEpochDay = dueDateEpochDay,
        note = note,
        createdAtEpochMillis = createdAtEpochMillis,
        direction = LoanDirection.fromStorage(direction)
    )
}
