package com.lentlog.app.data.repository

import androidx.room.withTransaction
import com.lentlog.app.data.backup.BackupPayload
import com.lentlog.app.data.backup.BackupSerializer
import com.lentlog.app.data.local.LentLogDatabase
import com.lentlog.app.data.local.LoanDao
import com.lentlog.app.data.local.LoanEntity
import com.lentlog.app.data.local.LoanWithRepayments
import com.lentlog.app.data.local.RepaymentEntity
import com.lentlog.app.domain.DateUtils
import com.lentlog.app.domain.LoanCalculations
import com.lentlog.app.domain.LoanDirection
import com.lentlog.app.domain.LoanSummary
import com.lentlog.app.domain.RepaymentAllocation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface LoanRepository {
    fun observeLoanSummaries(todayEpochDay: Long = DateUtils.todayEpochDay()): Flow<List<LoanSummary>>
    fun observeLoanSummary(loanId: Long, todayEpochDay: Long = DateUtils.todayEpochDay()): Flow<LoanSummary?>
    fun observeBorrowerNames(): Flow<List<String>>

    /** Optional in-memory cache of the most recent loan summaries for instant frame-0 screen transitions. */
    fun getCachedLoanSummaries(todayEpochDay: Long = DateUtils.todayEpochDay()): List<LoanSummary>? = null

    suspend fun getAllLoansWithRepayments(): List<LoanWithRepayments>
    suspend fun saveLoan(
        id: Long?,
        personName: String,
        amountMinor: Long,
        lentDateEpochDay: Long,
        dueDateEpochDay: Long?,
        note: String,
        direction: LoanDirection = LoanDirection.LENT
    ): Long

    suspend fun deleteLoanById(loanId: Long)

    suspend fun saveRepayment(
        id: Long?,
        loanId: Long,
        amountMinor: Long,
        dateEpochDay: Long,
        note: String
    )

    suspend fun saveSplitRepayments(
        allocations: List<RepaymentAllocation>,
        dateEpochDay: Long,
        note: String
    )

    suspend fun deleteRepaymentById(repaymentId: Long)

    suspend fun importBackup(payload: BackupPayload, replaceExisting: Boolean)
}

class RoomLoanRepository(
    private val loanDao: LoanDao,
    private val database: LentLogDatabase? = null
) : LoanRepository {

    @Volatile
    private var cachedSummaries: Pair<Long, List<LoanSummary>>? = null

    override fun observeLoanSummaries(todayEpochDay: Long): Flow<List<LoanSummary>> {
        return loanDao.observeAllLoansWithRepayments().map { list ->
            val mapped = list.map { it.toSummary(todayEpochDay) }
            cachedSummaries = todayEpochDay to mapped
            mapped
        }
    }

    override fun getCachedLoanSummaries(todayEpochDay: Long): List<LoanSummary>? {
        val snapshot = cachedSummaries ?: return null
        return if (snapshot.first == todayEpochDay) snapshot.second else null
    }

    override fun observeLoanSummary(loanId: Long, todayEpochDay: Long): Flow<LoanSummary?> {
        return loanDao.observeLoanWithRepayments(loanId).map { it?.toSummary(todayEpochDay) }
    }

    override fun observeBorrowerNames(): Flow<List<String>> {
        return loanDao.observeDistinctBorrowerNames()
    }

    override suspend fun getAllLoansWithRepayments(): List<LoanWithRepayments> {
        return loanDao.getAllLoansWithRepaymentsOnce()
    }

    override suspend fun saveLoan(
        id: Long?,
        personName: String,
        amountMinor: Long,
        lentDateEpochDay: Long,
        dueDateEpochDay: Long?,
        note: String,
        direction: LoanDirection
    ): Long {
        val cleanedName = LoanCalculations.normalizeDisplayName(personName)
        val cleanedNote = note.trim()
        return if (id == null || id <= 0L) {
            loanDao.insertLoan(
                LoanEntity(
                    personName = cleanedName,
                    amountMinor = amountMinor,
                    lentDateEpochDay = lentDateEpochDay,
                    dueDateEpochDay = dueDateEpochDay,
                    note = cleanedNote,
                    createdAtEpochMillis = System.currentTimeMillis(),
                    direction = direction.storageValue
                )
            )
        } else {
            val existing = loanDao.getLoanWithRepaymentsOnce(id)
            // Keep direction locked once repayments exist so repayment math always stays consistent.
            val effectiveDirection = if (existing != null && existing.repayments.isNotEmpty()) {
                existing.loan.direction
            } else {
                direction.storageValue
            }
            loanDao.updateLoan(
                LoanEntity(
                    id = id,
                    personName = cleanedName,
                    amountMinor = amountMinor,
                    lentDateEpochDay = lentDateEpochDay,
                    dueDateEpochDay = dueDateEpochDay,
                    note = cleanedNote,
                    createdAtEpochMillis = existing?.loan?.createdAtEpochMillis ?: System.currentTimeMillis(),
                    direction = effectiveDirection
                )
            )
            id
        }
    }

    override suspend fun deleteLoanById(loanId: Long) {
        loanDao.deleteLoanById(loanId)
    }

    override suspend fun saveRepayment(
        id: Long?,
        loanId: Long,
        amountMinor: Long,
        dateEpochDay: Long,
        note: String
    ) {
        val cleanedNote = note.trim()
        if (id == null || id <= 0L) {
            loanDao.insertRepayment(
                RepaymentEntity(
                    loanId = loanId,
                    amountMinor = amountMinor,
                    dateEpochDay = dateEpochDay,
                    note = cleanedNote,
                    createdAtEpochMillis = System.currentTimeMillis()
                )
            )
        } else {
            val existingRepayment = loanDao.getLoanWithRepaymentsOnce(loanId)
                ?.repayments
                ?.firstOrNull { it.id == id }
            loanDao.updateRepayment(
                RepaymentEntity(
                    id = id,
                    loanId = loanId,
                    amountMinor = amountMinor,
                    dateEpochDay = dateEpochDay,
                    note = cleanedNote,
                    createdAtEpochMillis = existingRepayment?.createdAtEpochMillis ?: System.currentTimeMillis()
                )
            )
        }
    }

    override suspend fun saveSplitRepayments(
        allocations: List<RepaymentAllocation>,
        dateEpochDay: Long,
        note: String
    ) {
        val validAllocations = allocations.filter { it.amountMinor > 0L }
        if (validAllocations.isEmpty()) return
        val cleanedNote = note.trim()
        val baseMillis = System.currentTimeMillis()
        val entities = validAllocations.mapIndexed { index, allocation ->
            RepaymentEntity(
                loanId = allocation.loanId,
                amountMinor = allocation.amountMinor,
                dateEpochDay = dateEpochDay,
                note = cleanedNote,
                // Increment by index so chronological tie-breaking stays deterministic.
                createdAtEpochMillis = baseMillis + index
            )
        }
        loanDao.insertRepayments(entities)
    }

    override suspend fun deleteRepaymentById(repaymentId: Long) {
        loanDao.deleteRepaymentById(repaymentId)
    }

    override suspend fun importBackup(payload: BackupPayload, replaceExisting: Boolean) {
        // Validate and convert everything before touching the database.
        val entities = BackupSerializer.toEntities(payload)
        val db = database
        if (db != null) {
            db.withTransaction {
                loanDao.importLoansAndRepayments(entities, replaceExisting)
            }
        } else {
            loanDao.importLoansAndRepayments(entities, replaceExisting)
        }
    }
}
