package com.lentlog.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lentlog.app.data.preferences.SettingsStore
import com.lentlog.app.data.repository.LoanRepository
import com.lentlog.app.domain.DateUtils
import com.lentlog.app.domain.LoanCalculations
import com.lentlog.app.domain.LoanStatus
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
    private val searchQuery = MutableStateFlow("")

    private val summariesFlow = todayFlow.flatMapLatest { today ->
        repository.observeLoanSummaries(today)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        summariesFlow,
        repository.observeBorrowerNames(),
        settingsStore.settings,
        selectedFilter,
        searchQuery
    ) { summaries, borrowerNames, settings, filter, query ->
        val totals = LoanCalculations.calculateDashboardTotals(summaries)
        val filtered = LoanCalculations.filterAndSortLoans(
            summaries = summaries,
            filter = filter,
            searchQuery = query
        )
        HomeUiState(
            selectedFilter = filter,
            searchQuery = query,
            currencySymbol = settings.currencySymbol,
            totals = totals,
            filteredLoans = filtered,
            borrowerSuggestions = borrowerNames,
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

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun saveLoan(
        id: Long?,
        personName: String,
        amountMinor: Long,
        lentDateEpochDay: Long,
        dueDateEpochDay: Long?,
        note: String
    ) {
        viewModelScope.launch {
            repository.saveLoan(
                id = id,
                personName = personName,
                amountMinor = amountMinor,
                lentDateEpochDay = lentDateEpochDay,
                dueDateEpochDay = dueDateEpochDay,
                note = note
            )
        }
    }

    fun deleteLoan(loanId: Long) {
        viewModelScope.launch {
            repository.deleteLoanById(loanId)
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
