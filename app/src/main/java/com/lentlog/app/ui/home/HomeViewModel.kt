package com.lentlog.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lentlog.app.data.preferences.SettingsStore
import com.lentlog.app.data.repository.LoanRepository
import com.lentlog.app.domain.DateUtils
import com.lentlog.app.domain.LoanCalculations
import com.lentlog.app.domain.LoanDirection
import com.lentlog.app.domain.LoanStatus
import com.lentlog.app.domain.PersonDirectionFilter
import com.lentlog.app.domain.RepaymentAllocation
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val repository: LoanRepository,
    settingsStore: SettingsStore
) : ViewModel() {

    private val todayFlow = MutableStateFlow(DateUtils.todayEpochDay())
    private val selectedFilter = MutableStateFlow(LoanStatus.PENDING)
    private val selectedDirectionFilter = MutableStateFlow(PersonDirectionFilter.ALL)
    private val searchQuery = MutableStateFlow("")

    private val summariesFlow = todayFlow.flatMapLatest { today ->
        repository.observeLoanSummaries(today)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        summariesFlow,
        settingsStore.settings,
        selectedFilter,
        selectedDirectionFilter,
        searchQuery
    ) { summaries, settings, filter, directionFilter, query ->
        val totals = LoanCalculations.calculateDashboardTotals(summaries)
        val people = LoanCalculations.groupByPerson(summaries)
        val peopleCounts = LoanCalculations.calculatePeopleFilterCounts(people, directionFilter)
        val (filteredPeople, matchHints) = LoanCalculations.filterAndSortPeopleWithHints(
            people = people,
            filter = filter,
            searchQuery = query,
            directionFilter = directionFilter,
            currencySymbol = settings.currencySymbol,
            formatMode = settings.numberFormatMode
        )
        val suggestions = LoanCalculations.deduplicateBorrowerSuggestions(summaries)
        HomeUiState(
            selectedFilter = filter,
            selectedDirectionFilter = directionFilter,
            searchQuery = query,
            currencySymbol = settings.currencySymbol,
            totals = totals,
            peopleCounts = peopleCounts,
            filteredPeople = filteredPeople,
            searchMatchHints = matchHints,
            borrowerSuggestions = suggestions,
            todayEpochDay = todayFlow.value,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun refreshToday() {
        todayFlow.value = DateUtils.todayEpochDay()
    }

    fun selectFilter(filter: LoanStatus) {
        selectedFilter.value = filter
    }

    fun selectDirectionFilter(filter: PersonDirectionFilter) {
        selectedDirectionFilter.value = filter
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun saveLoan(
        id: Long?,
        personName: String,
        amountMinor: Long,
        lentDateEpochDay: Long,
        dueDateEpochDay: Long?,
        note: String,
        direction: LoanDirection = LoanDirection.LENT
    ) {
        viewModelScope.launch {
            repository.saveLoan(
                id = id,
                personName = personName,
                amountMinor = amountMinor,
                lentDateEpochDay = lentDateEpochDay,
                dueDateEpochDay = dueDateEpochDay,
                note = note,
                direction = direction
            )
        }
    }

    fun recordRepayment(
        loanId: Long,
        amountMinor: Long,
        dateEpochDay: Long,
        note: String
    ) {
        viewModelScope.launch {
            repository.saveRepayment(
                id = null,
                loanId = loanId,
                amountMinor = amountMinor,
                dateEpochDay = dateEpochDay,
                note = note
            )
        }
    }

    fun recordSplitRepayments(
        allocations: List<RepaymentAllocation>,
        dateEpochDay: Long,
        note: String
    ) {
        viewModelScope.launch {
            repository.saveSplitRepayments(
                allocations = allocations,
                dateEpochDay = dateEpochDay,
                note = note
            )
        }
    }

    class Factory(
        private val repository: LoanRepository,
        private val settingsStore: SettingsStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(repository, settingsStore) as T
        }
    }
}
