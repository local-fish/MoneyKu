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

data class CategorySpending(
    val name: String,
    val amount: Long
)

data class InsightUiState(
    val month: YearMonth = YearMonth.now(),
    val isLoading: Boolean = true,
    val hasLoaded: Boolean = false,
    val error: String? = null,
    val totalSpending: Long = 0,
    val lastMonthSpending: Long = 0,
    val budgetLimit: Long = 0,
    val income: Long = 0,
    val cashLeft: Long = 0,
    val breakdown: List<CategorySpending> = emptyList(),
    val trend: List<Pair<YearMonth, Long>> = emptyList(),
    val topSpending: List<LedgerEntry> = emptyList(),
    val unreadNotifications: Int = 0
)

class InsightViewModel(
    private val finance: FinanceRepository,
    private val notifications: NotificationRepository
) : BaseViewModel() {
    private val _state = MutableStateFlow(InsightUiState())
    val state: StateFlow<InsightUiState> = _state.asStateFlow()
    private var loadJob: Job? = null

    fun refresh() {
        val month = YearMonth.now()
        loadJob?.cancel()
        _state.update { it.copy(isLoading = true, error = null) }
        loadJob = launchSafely(onError = { message ->
            _state.update { it.copy(isLoading = false, error = message) }
        }) {
            val firstMonth = month.minusMonths(5)
            val from = LedgerMath.monthStart(firstMonth)
            val to = LedgerMath.monthEnd(month)
            val transactions = async { finance.transactions(from, to) }
            val bills = async { finance.splitBills() }
            val account = async { finance.account() }
            val categories = async { finance.categories() }
            val unread = async { runCatching { notifications.unreadCount() }.getOrDefault(0) }

            val entries = transactions.await().map { it.toLedgerEntry() } +
                bills.await().filter { !it.dateTime.isBefore(from) && !it.dateTime.isAfter(to) }.map { it.toLedgerEntry() }
            val byMonth = entries.groupBy { YearMonth.from(it.dateTime) }
            val thisMonth = byMonth[month].orEmpty()
            val spending = LedgerMath.expense(thisMonth)
            val expenses = thisMonth.filterNot { it.isIncome }

            _state.update {
                it.copy(
                    month = month,
                    isLoading = false,
                    hasLoaded = true,
                    error = null,
                    totalSpending = spending,
                    lastMonthSpending = LedgerMath.expense(byMonth[month.minusMonths(1)].orEmpty()),
                    budgetLimit = LedgerMath.budgetLimit(spending, categories.await()),
                    income = LedgerMath.income(thisMonth),
                    cashLeft = account.await().totalBalance,
                    breakdown = expenses.groupBy { entry -> entry.categoryName }
                        .map { (name, items) -> CategorySpending(name, items.sumOf { entry -> entry.netAmount }) }
                        .filter { slice -> slice.amount > 0 }
                        .sortedByDescending { slice -> slice.amount },
                    trend = (0..5).map { offset ->
                        val target = firstMonth.plusMonths(offset.toLong())
                        target to LedgerMath.expense(byMonth[target].orEmpty())
                    },
                    topSpending = expenses.sortedByDescending { entry -> entry.amount }.take(3),
                    unreadNotifications = unread.await()
                )
            }
        }
    }
}
