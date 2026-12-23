package com.lentlog.app.ui.detail

import com.lentlog.app.domain.DateUtils
import com.lentlog.app.domain.LoanSummary

data class LoanDetailUiState(
    val summary: LoanSummary? = null,
    val currencySymbol: String = "₹",
    val borrowerSuggestions: List<String> = emptyList(),
    val todayEpochDay: Long = DateUtils.todayEpochDay(),
    val isLoading: Boolean = true,
    val isDeleted: Boolean = false
)
