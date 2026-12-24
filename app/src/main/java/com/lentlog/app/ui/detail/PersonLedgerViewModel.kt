package com.lentlog.app.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lentlog.app.data.preferences.SettingsStore
import com.lentlog.app.data.repository.LoanRepository
import com.lentlog.app.domain.DateUtils
import com.lentlog.app.domain.LoanCalculations
import com.lentlog.app.domain.RepaymentAllocation
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class PersonLedgerViewModel(
    private val personKey: String,
    private val repository: LoanRepository,
    settingsStore: SettingsStore,
    initialCurrencySymbol: String = "₹"
) : ViewModel() {

    private val initialToday = DateUtils.todayEpochDay()
    private val todayFlow = MutableStateFlow(initialToday)
    private val shouldNavigateBack = MutableStateFlow(false)

    private val summariesFlow = todayFlow.flatMapLatest { today ->
        repository.observeLoanSummaries(today)
    }

    private val initialState: PersonLedgerUiState = run {
        val cachedSummaries = repository.getCachedLoanSummaries(initialToday)
        if (cachedSummaries != null) {
            val people = LoanCalculations.groupByPerson(cachedSummaries)
            val person = people.firstOrNull { it.personKey == personKey }
            if (person != null) {
                PersonLedgerUiState(
                    person = person,
                    currencySymbol = initialCurrencySymbol,
                    borrowerSuggestions = LoanCalculations.deduplicateBorrowerSuggestions(cachedSummaries),
                    todayEpochDay = initialToday,
                    isLoading = false,
                    shouldNavigateBack = false
                )
            } else {
                PersonLedgerUiState(currencySymbol = initialCurrencySymbol, todayEpochDay = initialToday)
            }
        } else {
            PersonLedgerUiState(currencySymbol = initialCurrencySymbol, todayEpochDay = initialToday)
        }
    }

    val uiState: StateFlow<PersonLedgerUiState> = combine(
        summariesFlow,
        settingsStore.settings,
        shouldNavigateBack
    ) { summaries, settings, navigateBack ->
        val people = LoanCalculations.groupByPerson(summaries)
        val person = people.firstOrNull { it.personKey == personKey }
        val suggestions = LoanCalculations.deduplicateBorrowerSuggestions(summaries)
        PersonLedgerUiState(
            person = person,
            currencySymbol = settings.currencySymbol,
            borrowerSuggestions = suggestions,
            todayEpochDay = todayFlow.value,
            isLoading = false,
            shouldNavigateBack = navigateBack || person == null
        )
    }.distinctUntilChanged().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = initialState
    )

    fun refreshToday() {
        todayFlow.value = DateUtils.todayEpochDay()
    }

    fun saveLoan(
        id: Long?,
        personName: String,
        amountMinor: Long,
        lentDateEpochDay: Long,
        dueDateEpochDay: Long?,
        note: String,
        direction: com.lentlog.app.domain.LoanDirection = com.lentlog.app.domain.LoanDirection.LENT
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

    fun deleteLoan(loanId: Long) {
        viewModelScope.launch {
            val currentCount = uiState.value.person?.entryCount ?: 0
            if (currentCount <= 1) {
                shouldNavigateBack.value = true
            }
            repository.deleteLoanById(loanId)
        }
    }

    fun saveRepayment(
        repaymentId: Long?,
        loanId: Long,
        amountMinor: Long,
        dateEpochDay: Long,
        note: String
    ) {
        viewModelScope.launch {
            repository.saveRepayment(
                id = repaymentId,
                loanId = loanId,
                amountMinor = amountMinor,
                dateEpochDay = dateEpochDay,
                note = note
            )
        }
    }

    fun saveSplitRepayments(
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

    fun deleteRepayment(repaymentId: Long) {
        viewModelScope.launch {
            repository.deleteRepaymentById(repaymentId)
        }
    }

    class Factory(
        private val personKey: String,
        private val repository: LoanRepository,
        private val settingsStore: SettingsStore,
        private val initialCurrencySymbol: String = "₹"
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PersonLedgerViewModel(personKey, repository, settingsStore, initialCurrencySymbol) as T
        }
    }
}
