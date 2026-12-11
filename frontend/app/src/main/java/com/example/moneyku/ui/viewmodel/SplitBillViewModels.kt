package com.example.moneyku.ui.viewmodel

import com.example.moneyku.data.model.Category
import com.example.moneyku.data.model.SplitBill
import com.example.moneyku.data.model.SplitBillDraft
import com.example.moneyku.data.repository.FinanceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class SplitBillListUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val bills: List<SplitBill> = emptyList()
) {
    val pendingFromFriends: Long
        get() = bills.sumOf { it.pendingFromFriends }
}

class SplitBillListViewModel(private val finance: FinanceRepository) : BaseViewModel() {
    private val _state = MutableStateFlow(SplitBillListUiState())
    val state: StateFlow<SplitBillListUiState> = _state.asStateFlow()

    fun refresh() {
        _state.update { it.copy(isLoading = true, error = null) }
        launchSafely(onError = { message -> _state.update { it.copy(isLoading = false, error = message) } }) {
            val bills = finance.splitBills()
            _state.update { it.copy(isLoading = false, bills = bills) }
        }
    }
}

data class SplitBillDetailUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val bill: SplitBill? = null,
    val updatingShareId: String? = null,
    val isDeleting: Boolean = false,
    val message: String? = null
)

class SplitBillDetailViewModel(
    private val finance: FinanceRepository,
    private val billId: String
) : BaseViewModel() {
    private val _state = MutableStateFlow(SplitBillDetailUiState())
    val state: StateFlow<SplitBillDetailUiState> = _state.asStateFlow()

    fun refresh() {
        _state.update { it.copy(isLoading = true, error = null) }
        launchSafely(onError = { message -> _state.update { it.copy(isLoading = false, error = message) } }) {
            val bill = finance.splitBill(billId)
            _state.update { it.copy(isLoading = false, bill = bill) }
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }

    fun setPaid(shareId: String, isPaid: Boolean) {
        if (_state.value.updatingShareId != null) return
        _state.update { it.copy(updatingShareId = shareId) }
        launchSafely(onError = { message -> _state.update { it.copy(updatingShareId = null, message = message) } }) {
            finance.setSplitPaid(billId, shareId, isPaid)
            val bill = finance.splitBill(billId)
            _state.update { it.copy(updatingShareId = null, bill = bill) }
        }
    }

    fun delete(onDeleted: () -> Unit) {
        if (_state.value.isDeleting) return
        _state.update { it.copy(isDeleting = true) }
        launchSafely(onError = { message -> _state.update { it.copy(isDeleting = false, message = message) } }) {
            finance.deleteSplitBill(billId)
            _state.update { it.copy(isDeleting = false) }
            onDeleted()
        }
    }
}

data class SplitBillCreateUiState(
    val isSaving: Boolean = false,
    val error: String? = null,
    val categories: List<Category> = emptyList()
)

class SplitBillCreateViewModel(private val finance: FinanceRepository) : BaseViewModel() {
    private val _state = MutableStateFlow(SplitBillCreateUiState())
    val state: StateFlow<SplitBillCreateUiState> = _state.asStateFlow()

    init {
        launchSafely(onError = {}) {
            val categories = finance.categories()
            _state.update { it.copy(categories = categories) }
        }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun showError(message: String) {
        _state.update { it.copy(error = message) }
    }

    fun save(draft: SplitBillDraft, onSaved: (String) -> Unit) {
        if (_state.value.isSaving) return
        _state.update { it.copy(isSaving = true, error = null) }
        launchSafely(onError = { message -> _state.update { it.copy(isSaving = false, error = message) } }) {
            val bill = finance.createSplitBill(draft)
            _state.update { it.copy(isSaving = false) }
            onSaved(bill.id)
        }
    }
}
