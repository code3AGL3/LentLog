package com.lentlog.app.ui.detail

import com.lentlog.app.domain.DateUtils
import com.lentlog.app.domain.PersonSummary

data class PersonLedgerUiState(
    val person: PersonSummary? = null,
    val currencySymbol: String = "₹",
    val borrowerSuggestions: List<String> = emptyList(),
    val todayEpochDay: Long = DateUtils.todayEpochDay(),
    val isLoading: Boolean = true,
    val shouldNavigateBack: Boolean = false
)
