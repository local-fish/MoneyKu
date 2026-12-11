package com.example.moneyku.ui.viewmodel

import com.example.moneyku.data.model.LedgerEntry
import com.example.moneyku.data.model.LedgerMath
import com.example.moneyku.data.model.toLedgerEntry
import com.example.moneyku.data.repository.FinanceRepository
import com.example.moneyku.data.repository.NotificationRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.YearMonth

data class LedgerUiState(
    val month: YearMonth = YearMonth.now(),
    val isLoading: Boolean = true,
    val hasLoaded: Boolean = false,
    val error: String? = null,
    val entries: List<LedgerEntry> = emptyList(),
    val totalBalance: Long = 0,
    val pendingFromFriends: Long = 0,
    val monthIncome: Long = 0,
    val monthExpense: Long = 0,
    val budgetLimit: Long = 0,
    val unreadNotifications: Int = 0
)

class LedgerViewModel(
    private val finance: FinanceRepository,
    private val notifications: NotificationRepository
) : BaseViewModel() {
    private val _state = MutableStateFlow(LedgerUiState())
    val state: StateFlow<LedgerUiState> = _state.asStateFlow()
    private var loadJob: Job? = null

    fun refresh() {
        load(_state.value.month)
    }

    fun showMonth(month: YearMonth) {
        if (month == _state.value.month && _state.value.hasLoaded) return
        _state.update { it.copy(month = month, entries = emptyList()) }
        load(month)
    }

    fun previousMonth() = showMonth(_state.value.month.minusMonths(1))

    fun nextMonth() = showMonth(_state.value.month.plusMonths(1))

    private fun load(month: YearMonth) {
        loadJob?.cancel()
        _state.update { it.copy(isLoading = true, error = null) }
        loadJob = launchSafely(onError = { message ->
            _state.update { it.copy(isLoading = false, error = message) }
        }) {
            val from = LedgerMath.monthStart(month)
            val to = LedgerMath.monthEnd(month)
            val transactions = async { finance.transactions(from, to) }
            val bills = async { finance.splitBills() }
            val account = async { finance.account() }
            val categories = async { finance.categories() }
            val unread = async { runCatching { notifications.unreadCount() }.getOrDefault(0) }

            val allBills = bills.await()
            val entries = (transactions.await().map { it.toLedgerEntry() } +
                allBills.filter { LedgerMath.inMonth(it.dateTime, month) }.map { it.toLedgerEntry() })
                .sortedByDescending { it.dateTime }
            val expense = LedgerMath.expense(entries)

            _state.update {
                it.copy(
                    month = month,
                    isLoading = false,
                    hasLoaded = true,
                    error = null,
                    entries = entries,
                    totalBalance = account.await().totalBalance,
                    pendingFromFriends = LedgerMath.pendingFromFriends(allBills),
                    monthIncome = LedgerMath.income(entries),
                    monthExpense = expense,
                    budgetLimit = LedgerMath.budgetLimit(expense, categories.await()),
                    unreadNotifications = unread.await()
                )
            }
        }
    }
}
