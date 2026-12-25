package com.lentlog.app.ui.home

import com.lentlog.app.domain.DashboardTotals
import com.lentlog.app.domain.DateUtils
import com.lentlog.app.domain.LoanStatus
import com.lentlog.app.domain.PeopleFilterCounts
import com.lentlog.app.domain.PersonDirectionFilter
import com.lentlog.app.domain.PersonSummary

data class HomeUiState(
    val selectedFilter: LoanStatus = LoanStatus.PENDING,
    val selectedDirectionFilter: PersonDirectionFilter = PersonDirectionFilter.ALL,
    val searchQuery: String = "",
    val currencySymbol: String = "₹",
    val totals: DashboardTotals = DashboardTotals(
        totalPendingMinor = 0L,
        totalReturnedMinor = 0L,
        overdueCount = 0,
        pendingCount = 0,
        settledCount = 0
    ),
    val peopleCounts: PeopleFilterCounts = PeopleFilterCounts(
        pendingPeopleCount = 0,
        overduePeopleCount = 0,
        settledPeopleCount = 0
    ),
    val filteredPeople: List<PersonSummary> = emptyList(),
    val searchMatchHints: Map<String, String> = emptyMap(),
    val borrowerSuggestions: List<String> = emptyList(),
    val todayEpochDay: Long = DateUtils.todayEpochDay(),
    val isLoading: Boolean = true
) {
    val hasAnyLoans: Boolean
        get() = totals.pendingCount + totals.overdueCount + totals.settledCount > 0
}
