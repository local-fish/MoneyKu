package com.example.moneyku.ui.viewmodel

import com.example.moneyku.data.model.AccountSummary
import com.example.moneyku.data.model.Category
import com.example.moneyku.data.model.LedgerMath
import com.example.moneyku.data.model.SplitBill
import com.example.moneyku.data.repository.FinanceRepository
import com.example.moneyku.data.repository.NotificationRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class FriendDebt(
    val name: String,
    val amount: Long,
    val billCount: Int
)

data class WalletUiState(
    val isLoading: Boolean = true,
    val hasLoaded: Boolean = false,
    val error: String? = null,
    val account: AccountSummary = AccountSummary(0, 0, 0, 0),
    val categories: List<Category> = emptyList(),
    val pendingFromFriends: Long = 0,
    val friendDebts: List<FriendDebt> = emptyList(),
    val isSaving: Boolean = false,
    val message: String? = null,
    val unreadNotifications: Int = 0
)

class WalletViewModel(
    private val finance: FinanceRepository,
    private val notifications: NotificationRepository
) : BaseViewModel() {
    private val _state = MutableStateFlow(WalletUiState())
    val state: StateFlow<WalletUiState> = _state.asStateFlow()
    private var loadJob: Job? = null

    fun refresh() {
        loadJob?.cancel()
        _state.update { it.copy(isLoading = true, error = null) }
        loadJob = launchSafely(onError = { message ->
            _state.update { it.copy(isLoading = false, error = message) }
        }) {
            val account = async { finance.account() }
            val categories = async { finance.categories() }
            val bills = async { finance.splitBills() }
            val unread = async { runCatching { notifications.unreadCount() }.getOrDefault(0) }
            val allBills = bills.await()
            _state.update {
                it.copy(
                    isLoading = false,
                    hasLoaded = true,
                    error = null,
                    account = account.await(),
                    categories = categories.await().sortedByDescending { category -> category.balance },
                    pendingFromFriends = LedgerMath.pendingFromFriends(allBills),
                    friendDebts = friendDebts(allBills),
                    unreadNotifications = unread.await()
                )
            }
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }

    fun deposit(amount: Long, onDone: () -> Unit) = mutate("Money added to your balance.", onDone) {
        finance.deposit(amount)
    }

    fun createBudget(name: String, initialAmount: Long, onDone: () -> Unit) = mutate("Budget created.", onDone) {
        val category = finance.ensureCategory(name)
        if (initialAmount > 0) finance.allocate(category.id, initialAmount)
    }

    fun allocate(categoryId: String, amount: Long, onDone: () -> Unit) = mutate("Budget topped up.", onDone) {
        finance.allocate(categoryId, amount)
    }

    fun release(categoryId: String, amount: Long, onDone: () -> Unit) = mutate("Money moved back to your balance.", onDone) {
        finance.release(categoryId, amount)
    }

    fun deleteBudget(categoryId: String, onDone: () -> Unit) = mutate("Budget deleted.", onDone) {
        finance.deleteCategory(categoryId)
    }

    private fun mutate(successMessage: String, onDone: () -> Unit, action: suspend () -> Unit) {
        if (_state.value.isSaving) return
        _state.update { it.copy(isSaving = true) }
        launchSafely(onError = { message -> _state.update { it.copy(isSaving = false, message = message) } }) {
            action()
            _state.update { it.copy(isSaving = false, message = successMessage) }
            onDone()
            refresh()
        }
    }

    private fun friendDebts(bills: List<SplitBill>): List<FriendDebt> =
        bills.flatMap { bill -> bill.friends.filterNot { it.isPaid }.map { share -> bill.id to share } }
            .groupBy { (_, share) -> share.name.trim().lowercase() }
            .map { (_, items) ->
                FriendDebt(
                    name = items.first().second.name.trim(),
                    amount = items.sumOf { (_, share) -> share.amount },
                    billCount = items.map { (billId, _) -> billId }.distinct().size
                )
            }
            .sortedByDescending { it.amount }
}
