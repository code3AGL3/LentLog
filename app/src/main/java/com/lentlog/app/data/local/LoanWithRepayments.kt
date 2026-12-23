package com.lentlog.app.data.local

import androidx.room.Embedded
import androidx.room.Relation
import com.lentlog.app.domain.LoanCalculations
import com.lentlog.app.domain.LoanSummary

data class LoanWithRepayments(
    @Embedded
    val loan: LoanEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "loan_id"
    )
    val repayments: List<RepaymentEntity>
) {
    fun toSummary(todayEpochDay: Long): LoanSummary = LoanCalculations.calculateLoanSummary(
        loan = loan.toDomain(),
        repayments = repayments.map { it.toDomain() },
        todayEpochDay = todayEpochDay
    )
}
