package com.example.moneyku.ui.viewmodel

import android.graphics.Bitmap
import com.example.moneyku.data.model.PaymentMethods
import com.example.moneyku.data.model.SplitPrefill
import com.example.moneyku.data.model.SplitPrefillItem
import com.example.moneyku.data.model.TransactionDraft
import com.example.moneyku.data.model.TransactionKind
import com.example.moneyku.data.ocr.ParsedReceipt
import com.example.moneyku.data.repository.FinanceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

enum class ReceiptStep { CAMERA, VERIFY, EDIT }

data class ReceiptItemDraft(
    val id: Long,
    val name: String,
    val quantity: Int,
    val unitPrice: Long,
    val isUncertain: Boolean = false
) {
    val total: Long
        get() = unitPrice * quantity
}

data class ReceiptUiState(
    val step: ReceiptStep = ReceiptStep.CAMERA,
    val photo: Bitmap? = null,
    val isScanning: Boolean = false,
    val isScanned: Boolean = false,
    val scanMessage: String? = null,
    val merchant: String = "",
    val date: LocalDate = LocalDate.now(),
    val time: LocalTime = LocalTime.now().withSecond(0).withNano(0),
    val paymentMethod: String = PaymentMethods.first(),
    val category: String = "Shopping",
    val items: List<ReceiptItemDraft> = emptyList(),
    val tax: Long = 0,
    val service: Long = 0,
    val detectedTotal: Long? = null,
    val isSaving: Boolean = false,
    val error: String? = null
) {
    val subtotal: Long
        get() = items.sumOf { it.total }

    val total: Long
        get() = subtotal + tax + service

    val taxPercent: Int
        get() = if (subtotal > 0) Math.round(tax * 100.0 / subtotal).toInt() else 0

    val title: String
        get() = merchant.trim().ifBlank { "Receipt" }

    val dateTime: LocalDateTime
        get() = LocalDateTime.of(date, time)

    val canSubmit: Boolean
        get() = items.isNotEmpty() && total > 0 && !isSaving

    val uncertainCount: Int
        get() = items.count { it.isUncertain }
}

class ReceiptViewModel(
    private val finance: FinanceRepository,
    private val scanner: suspend (Bitmap) -> ParsedReceipt
) : BaseViewModel() {
    private val _state = MutableStateFlow(ReceiptUiState())
    val state: StateFlow<ReceiptUiState> = _state.asStateFlow()
    private var nextId = 1L

    fun goTo(step: ReceiptStep) {
        _state.update { it.copy(step = step) }
    }

    fun retake() {
        _state.update { it.copy(step = ReceiptStep.CAMERA, photo = null, isScanned = false, scanMessage = null) }
    }

    fun startManual() {
        _state.update {
            it.copy(
                step = ReceiptStep.EDIT,
                items = if (it.items.isEmpty()) listOf(ReceiptItemDraft(nextId++, "", 1, 0)) else it.items
            )
        }
    }

    fun scan(bitmap: Bitmap, onScanned: (Boolean) -> Unit) {
        _state.update { it.copy(photo = bitmap, isScanning = true, scanMessage = null) }
        launchSafely(onError = {
            _state.update { state ->
                state.copy(
                    isScanning = false,
                    isScanned = false,
                    step = ReceiptStep.EDIT,
                    scanMessage = "We couldn't read this receipt. Please enter the items manually.",
                    items = state.items.ifEmpty { listOf(ReceiptItemDraft(nextId++, "", 1, 0)) }
                )
            }
            onScanned(false)
        }) {
            val parsed = scanner(bitmap)
            val items = parsed.items.map { ReceiptItemDraft(nextId++, it.name, it.quantity, it.unitPrice, it.isUncertain) }
            val found = items.isNotEmpty()
            _state.update {
                it.copy(
                    isScanning = false,
                    isScanned = found,
                    step = if (found) ReceiptStep.VERIFY else ReceiptStep.EDIT,
                    scanMessage = if (found) null else "No items were detected. Please enter them manually.",
                    merchant = parsed.merchant ?: it.merchant,
                    date = parsed.date ?: it.date,
                    items = items.ifEmpty { listOf(ReceiptItemDraft(nextId++, "", 1, 0)) },
                    tax = parsed.tax,
                    service = parsed.service,
                    detectedTotal = parsed.total
                )
            }
            onScanned(found)
        }
    }

    fun consumeScanMessage() {
        _state.update { it.copy(scanMessage = null) }
    }

    fun setMerchant(value: String) = _state.update { it.copy(merchant = value.take(150)) }

    fun setCategory(value: String) = _state.update { it.copy(category = value) }

    fun setPaymentMethod(value: String) = _state.update { it.copy(paymentMethod = value) }

    fun setDate(value: LocalDate) = _state.update { it.copy(date = value) }

    fun setTime(value: LocalTime) = _state.update { it.copy(time = value) }

    fun setTax(value: Long) = _state.update { it.copy(tax = value.coerceAtLeast(0)) }

    fun setTaxPercent(percent: Int) = _state.update { it.copy(tax = it.subtotal * percent / 100) }

    fun setService(value: Long) = _state.update { it.copy(service = value.coerceAtLeast(0)) }

    fun addItem(name: String = "", quantity: Int = 1, unitPrice: Long = 0) {
        _state.update { it.copy(items = it.items + ReceiptItemDraft(nextId++, name.take(100), quantity.coerceIn(1, 99), unitPrice)) }
    }

    fun updateItem(id: Long, name: String? = null, quantity: Int? = null, unitPrice: Long? = null) {
        _state.update { state ->
            state.copy(items = state.items.map { item ->
                if (item.id != id) item else item.copy(
                    name = name?.take(100) ?: item.name,
                    quantity = quantity?.coerceIn(1, 99) ?: item.quantity,
                    unitPrice = unitPrice?.coerceAtLeast(0) ?: item.unitPrice,
                    isUncertain = false
                )
            })
        }
    }

    fun removeItem(id: Long) {
        _state.update { state -> state.copy(items = state.items.filterNot { it.id == id }) }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun cleanItems(): Boolean {
        val cleaned = _state.value.items.filter { it.name.isNotBlank() && it.unitPrice > 0 }
        _state.update { it.copy(items = cleaned) }
        if (cleaned.isEmpty()) {
            _state.update { it.copy(error = "Add at least one item with a name and price.") }
            return false
        }
        return true
    }

    fun saveExpense(onSaved: () -> Unit) {
        if (_state.value.isSaving || !cleanItems()) return
        val current = _state.value
        _state.update { it.copy(isSaving = true, error = null) }
        launchSafely(onError = { message -> _state.update { it.copy(isSaving = false, error = message) } }) {
            finance.saveTransaction(
                null,
                TransactionDraft(
                    kind = TransactionKind.EXPENSE,
                    amount = current.total,
                    categoryName = current.category,
                    title = current.title,
                    paymentMethod = current.paymentMethod,
                    dateTime = current.dateTime
                )
            )
            _state.update { it.copy(isSaving = false) }
            onSaved()
        }
    }

    fun splitPrefill(): SplitPrefill? {
        if (!cleanItems()) return null
        val current = _state.value
        return SplitPrefill(
            title = current.title,
            categoryName = current.category,
            subtotal = current.subtotal,
            items = current.items.map { SplitPrefillItem(it.name, it.unitPrice, it.quantity) },
            tax = current.tax,
            service = current.service,
            dateTime = current.dateTime
        )
    }
}
