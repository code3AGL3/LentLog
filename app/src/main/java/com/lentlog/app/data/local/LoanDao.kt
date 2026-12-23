package com.lentlog.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LoanDao {

    @Transaction
    @Query("SELECT * FROM loans ORDER BY created_at_epoch_millis DESC")
    fun observeAllLoansWithRepayments(): Flow<List<LoanWithRepayments>>

    @Transaction
    @Query("SELECT * FROM loans ORDER BY created_at_epoch_millis DESC")
    suspend fun getAllLoansWithRepaymentsOnce(): List<LoanWithRepayments>

    @Transaction
    @Query("SELECT * FROM loans WHERE id = :loanId")
    fun observeLoanWithRepayments(loanId: Long): Flow<LoanWithRepayments?>

    @Transaction
    @Query("SELECT * FROM loans WHERE id = :loanId")
    suspend fun getLoanWithRepaymentsOnce(loanId: Long): LoanWithRepayments?

    @Query("SELECT DISTINCT person_name FROM loans ORDER BY person_name COLLATE NOCASE ASC")
    fun observeDistinctBorrowerNames(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLoan(loan: LoanEntity): Long

    @Update
    suspend fun updateLoan(loan: LoanEntity)

    @Delete
    suspend fun deleteLoan(loan: LoanEntity)

    @Query("DELETE FROM loans WHERE id = :loanId")
    suspend fun deleteLoanById(loanId: Long)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRepayment(repayment: RepaymentEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRepayments(repayments: List<RepaymentEntity>)

    @Update
    suspend fun updateRepayment(repayment: RepaymentEntity)

    @Query("DELETE FROM repayments WHERE id = :repaymentId")
    suspend fun deleteRepaymentById(repaymentId: Long)

    @Query("DELETE FROM repayments")
    suspend fun deleteAllRepayments()

    @Query("DELETE FROM loans")
    suspend fun deleteAllLoans()

    @Transaction
    suspend fun importLoansAndRepayments(
        entries: List<Pair<LoanEntity, List<RepaymentEntity>>>,
        replaceExisting: Boolean
    ) {
        if (replaceExisting) {
            deleteAllRepayments()
            deleteAllLoans()
        }
        for ((loan, repayments) in entries) {
            val newLoanId = insertLoan(loan.copy(id = 0L))
            for (repayment in repayments) {
                insertRepayment(repayment.copy(id = 0L, loanId = newLoanId))
            }
        }
    }
}
