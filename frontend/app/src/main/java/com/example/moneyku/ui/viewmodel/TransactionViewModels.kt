package com.example.moneyku.ui.viewmodel

import com.example.moneyku.data.model.Category
import com.example.moneyku.data.model.Transaction
import com.example.moneyku.data.model.TransactionDraft
import com.example.moneyku.data.repository.FinanceRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class TrackUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val error: String? = null,
    val categories: List<Category> = emptyList(),
    val editing: Transaction? = null
)

class TrackViewModel(
    private val finance: FinanceRepository,
    private val editingId: String?
) : BaseViewModel() {
    private val _state = MutableStateFlow(TrackUiState(isLoading = editingId != null))
    val state: StateFlow<TrackUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        _state.update { it.copy(isLoading = editingId != null, error = null) }
        launchSafely(onError = { message -> _state.update { it.copy(isLoading = false, error = message) } }) {
            val categories = async { runCatching { finance.categories() }.getOrDefault(emptyList()) }
            val editing = editingId?.let { id -> finance.transaction(id) }
            _state.update { it.copy(isLoading = false, categories = categories.await(), editing = editing) }
        }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun save(draft: TransactionDraft, onSaved: () -> Unit) {
        if (_state.value.isSaving) return
        if (draft.amount <= 0) {
            _state.update { it.copy(error = "Amount must be more than 0.") }
            return
        }
        _state.update { it.copy(isSaving = true, error = null) }
        launchSafely(onError = { message -> _state.update { it.copy(isSaving = false, error = message) } }) {
            finance.saveTransaction(editingId, draft)
            _state.update { it.copy(isSaving = false) }
            onSaved()
        }
    }
}

data class TransactionDetailUiState(
    val isLoading: Boolean = true,
    val isDeleting: Boolean = false,
    val error: String? = null,
    val transaction: Transaction? = null
)

class TransactionDetailViewModel(
    private val finance: FinanceRepository,
    private val transactionId: String
) : BaseViewModel() {
    private val _state = MutableStateFlow(TransactionDetailUiState())
    val state: StateFlow<TransactionDetailUiState> = _state.asStateFlow()

    fun refresh() {
        _state.update { it.copy(isLoading = true, error = null) }
        launchSafely(onError = { message -> _state.update { it.copy(isLoading = false, error = message) } }) {
            val transaction = finance.transaction(transactionId)
            _state.update { it.copy(isLoading = false, transaction = transaction) }
        }
    }

    fun delete(onDeleted: () -> Unit) {
        if (_state.value.isDeleting) return
        _state.update { it.copy(isDeleting = true, error = null) }
        launchSafely(onError = { message -> _state.update { it.copy(isDeleting = false, error = message) } }) {
            finance.deleteTransaction(transactionId)
            _state.update { it.copy(isDeleting = false) }
            onDeleted()
        }
    }
}
