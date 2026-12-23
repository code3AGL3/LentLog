package com.lentlog.app.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lentlog.app.data.preferences.SettingsStore
import com.lentlog.app.data.repository.LoanRepository
import com.lentlog.app.domain.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LoanDetailViewModel(
    private val loanId: Long,
    private val repository: LoanRepository,
    settingsStore: SettingsStore
) : ViewModel() {

    private val isDeleted = MutableStateFlow(false)
    private val todayEpochDay = DateUtils.todayEpochDay()

    val uiState: StateFlow<LoanDetailUiState> = combine(
        repository.observeLoanSummary(loanId, todayEpochDay),
        repository.observeBorrowerNames(),
        settingsStore.settings,
        isDeleted
    ) { summary, borrowerNames, settings, deleted ->
        LoanDetailUiState(
            summary = summary,
            currencySymbol = settings.currencySymbol,
            borrowerSuggestions = borrowerNames,
            todayEpochDay = todayEpochDay,
            isLoading = false,
            isDeleted = deleted
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LoanDetailUiState()
    )

    fun updateLoan(
        personName: String,
        amountMinor: Long,
        lentDateEpochDay: Long,
        dueDateEpochDay: Long?,
        note: String
    ) {
        viewModelScope.launch {
            repository.saveLoan(
                id = loanId,
                personName = personName,
                amountMinor = amountMinor,
                lentDateEpochDay = lentDateEpochDay,
                dueDateEpochDay = dueDateEpochDay,
                note = note
            )
        }
    }

    fun deleteLoan() {
        viewModelScope.launch {
            isDeleted.value = true
            repository.deleteLoanById(loanId)
        }
    }

    fun saveRepayment(
        repaymentId: Long?,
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

    fun deleteRepayment(repaymentId: Long) {
        viewModelScope.launch {
            repository.deleteRepaymentById(repaymentId)
        }
    }

    class Factory(
        private val loanId: Long,
        private val repository: LoanRepository,
        private val settingsStore: SettingsStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LoanDetailViewModel(loanId, repository, settingsStore) as T
        }
    }
}
