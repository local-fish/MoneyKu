package com.example.moneyku.ui.viewmodel

import com.example.moneyku.data.model.AppNotification
import com.example.moneyku.data.model.LedgerMath
import com.example.moneyku.data.model.Transaction
import com.example.moneyku.data.model.UserProfile
import com.example.moneyku.data.repository.AuthRepository
import com.example.moneyku.data.repository.FinanceRepository
import com.example.moneyku.data.repository.NotificationRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.YearMonth

data class NotificationsUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val items: List<AppNotification> = emptyList()
) {
    val unreadCount: Int
        get() = items.count { !it.isRead }
}

class NotificationsViewModel(private val repository: NotificationRepository) : BaseViewModel() {
    private val _state = MutableStateFlow(NotificationsUiState())
    val state: StateFlow<NotificationsUiState> = _state.asStateFlow()

    fun refresh() {
        _state.update { it.copy(isLoading = true, error = null) }
        launchSafely(onError = { message -> _state.update { it.copy(isLoading = false, error = message) } }) {
            val items = repository.notifications()
            _state.update { it.copy(isLoading = false, items = items) }
        }
    }

    fun markRead(id: String) {
        val target = _state.value.items.firstOrNull { it.id == id } ?: return
        if (target.isRead) return
        _state.update { state -> state.copy(items = state.items.map { if (it.id == id) it.copy(isRead = true) else it }) }
        launchSafely(onError = { message -> _state.update { it.copy(error = message) } }) {
            repository.markRead(id)
        }
    }

    fun markAllRead() {
        if (_state.value.unreadCount == 0) return
        _state.update { state -> state.copy(items = state.items.map { it.copy(isRead = true) }) }
        launchSafely(onError = { message -> _state.update { it.copy(error = message) } }) {
            repository.markAllRead()
        }
    }

    fun delete(id: String) {
        val previous = _state.value.items
        _state.update { state -> state.copy(items = state.items.filterNot { it.id == id }) }
        launchSafely(onError = { message -> _state.update { it.copy(items = previous, error = message) } }) {
            repository.delete(id)
        }
    }
}

data class ProfileUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val profile: UserProfile? = null,
    val cachedName: String = "",
    val cachedEmail: String = "",
    val transactionsThisMonth: Int = 0,
    val budgetCount: Int = 0,
    val activeSplitBills: Int = 0,
    val friendsCount: Int = 0,
    val monthTransactions: List<Transaction> = emptyList(),
    val isSaving: Boolean = false,
    val message: String? = null
)

class ProfileViewModel(
    private val auth: AuthRepository,
    private val finance: FinanceRepository
) : BaseViewModel() {
    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    fun refresh() {
        _state.update { it.copy(isLoading = true, error = null) }
        launchSafely(onError = { message -> _state.update { it.copy(isLoading = false, error = message) } }) {
            auth.cachedUser()?.let { user ->
                _state.update { it.copy(cachedName = user.username, cachedEmail = user.email) }
            }
            val month = YearMonth.now()
            val profile = async { auth.profile() }
            val transactions = async { finance.transactions(LedgerMath.monthStart(month), LedgerMath.monthEnd(month)) }
            val account = async { finance.account() }
            val bills = async { finance.splitBills() }
            val monthTransactions = transactions.await()
            val allBills = bills.await()
            _state.update {
                it.copy(
                    isLoading = false,
                    profile = profile.await(),
                    transactionsThisMonth = monthTransactions.size,
                    budgetCount = account.await().categoryCount,
                    activeSplitBills = allBills.count { bill -> !bill.isSettled },
                    friendsCount = allBills.flatMap { bill -> bill.friends.map { share -> share.name.trim().lowercase() } }.distinct().size,
                    monthTransactions = monthTransactions
                )
            }
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }

    fun updateProfile(username: String, phone: String, onDone: () -> Unit) {
        if (_state.value.isSaving) return
        val problem = when {
            !Regex("^[a-zA-Z0-9_.]{3,50}$").matches(username.trim()) -> "Username must be 3-50 characters: letters, numbers, dots, or underscores."
            phone.isNotBlank() && !Regex("^\\+?[0-9]{8,15}$").matches(phone.trim()) -> "Phone number must be 8-15 digits."
            else -> null
        }
        if (problem != null) {
            _state.update { it.copy(message = problem) }
            return
        }
        _state.update { it.copy(isSaving = true) }
        launchSafely(onError = { message -> _state.update { it.copy(isSaving = false, message = message) } }) {
            val profile = auth.updateProfile(username, phone)
            _state.update {
                it.copy(
                    isSaving = false,
                    profile = profile,
                    cachedName = profile.username,
                    cachedEmail = profile.email,
                    message = "Profile updated."
                )
            }
            onDone()
        }
    }

    fun logout(onDone: () -> Unit) {
        launchSafely(onError = { onDone() }) {
            auth.logout()
            onDone()
        }
    }
}
