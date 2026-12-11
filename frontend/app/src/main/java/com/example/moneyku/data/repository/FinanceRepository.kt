package com.example.moneyku.data.repository

import com.example.moneyku.data.local.SessionStore
import com.example.moneyku.data.model.AccountSummary
import com.example.moneyku.data.model.Category
import com.example.moneyku.data.model.LedgerEntry
import com.example.moneyku.data.model.SplitBill
import com.example.moneyku.data.model.SplitBillDraft
import com.example.moneyku.data.model.Transaction
import com.example.moneyku.data.model.TransactionDraft
import com.example.moneyku.data.model.TransactionKind
import com.example.moneyku.data.model.toLedgerEntry
import com.example.moneyku.data.remote.ApiException
import com.example.moneyku.data.remote.ApiTime
import com.example.moneyku.data.remote.MoneyKuApi
import com.example.moneyku.data.remote.apiCall
import com.example.moneyku.data.remote.apiCallNoContent
import com.example.moneyku.data.remote.dto.AmountRequest
import com.example.moneyku.data.remote.dto.CategoryRequest
import com.example.moneyku.data.remote.dto.GroupTransactionRequest
import com.example.moneyku.data.remote.dto.SplitRequest
import com.example.moneyku.data.remote.dto.SplitStatusRequest
import com.example.moneyku.data.remote.dto.TransactionRequest
import com.example.moneyku.data.remote.toCategory
import com.example.moneyku.data.remote.toSplitBill
import com.example.moneyku.data.remote.toSummary
import com.example.moneyku.data.remote.toTransaction
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.time.LocalDateTime

data class Ledger(
    val transactions: List<Transaction>,
    val splitBills: List<SplitBill>
) {
    val entries: List<LedgerEntry>
        get() = (transactions.map { it.toLedgerEntry() } + splitBills.map { it.toLedgerEntry() })
            .sortedByDescending { it.dateTime }
}

class FinanceRepository(
    private val api: MoneyKuApi,
    private val sessionStore: SessionStore
) {
    suspend fun account(): AccountSummary = apiCall { api.account() }.toSummary()

    suspend fun deposit(amount: Long) {
        apiCall { api.deposit(AmountRequest(amount)) }
    }

    suspend fun categories(): List<Category> = apiCall { api.categories() }.map { it.toCategory() }

    suspend fun createCategory(name: String): Category =
        apiCall { api.createCategory(CategoryRequest(name.trim())) }.toCategory()

    suspend fun deleteCategory(id: String) {
        apiCallNoContent { api.deleteCategory(id) }
    }

    suspend fun allocate(categoryId: String, amount: Long): Category =
        apiCall { api.allocate(categoryId, AmountRequest(amount)) }.toCategory()

    suspend fun release(categoryId: String, amount: Long): Category =
        apiCall { api.release(categoryId, AmountRequest(amount)) }.toCategory()

    suspend fun ensureCategory(name: String): Category {
        val wanted = name.trim()
        return categories().firstOrNull { it.name.equals(wanted, ignoreCase = true) }
            ?: createCategory(wanted)
    }

    suspend fun transactions(from: LocalDateTime, to: LocalDateTime): List<Transaction> {
        val start = ApiTime.format(from)
        val end = ApiTime.format(to)
        val result = mutableListOf<Transaction>()
        var page = 1
        while (true) {
            val response = apiCall { api.transactions(start, end, page, PageSize) }
            result += response.data.orEmpty().map { it.toTransaction() }
            val totalPages = response.meta?.totalPages ?: 1
            if (page >= totalPages || page >= MaxPages) break
            page++
        }
        return result
    }

    suspend fun transaction(id: String): Transaction = apiCall { api.transaction(id) }.toTransaction()

    suspend fun saveTransaction(editingId: String?, draft: TransactionDraft): Transaction {
        if (draft.amount <= 0) throw ApiException("Amount must be more than 0.")
        val category = ensureCategory(draft.categoryName)
        val request = TransactionRequest(
            categoryId = category.id,
            type = if (draft.kind == TransactionKind.INCOME) "Income" else "Expense",
            amount = draft.amount,
            title = draft.title.trim().ifBlank { draft.categoryName }.take(150),
            note = draft.paymentMethod.ifBlank { null },
            transactionDate = ApiTime.format(draft.dateTime)
        )
        val saved = if (editingId == null) {
            apiCall { api.createTransaction(request) }
        } else {
            apiCall { api.updateTransaction(editingId, request) }
        }
        return saved.toTransaction().copy(categoryName = category.name)
    }

    suspend fun deleteTransaction(id: String) {
        apiCallNoContent { api.deleteTransaction(id) }
    }

    suspend fun splitBills(): List<SplitBill> {
        val titles = sessionStore.splitTitles()
        return apiCall { api.groupTransactions() }
            .map { it.toSplitBill(titles) }
            .sortedByDescending { it.dateTime }
    }

    suspend fun splitBill(id: String): SplitBill {
        val titles = sessionStore.splitTitles()
        return apiCall { api.groupTransaction(id) }.toSplitBill(titles)
    }

    suspend fun createSplitBill(draft: SplitBillDraft): SplitBill {
        val participants = draft.participants.filter { it.subtotal > 0 }
        if (participants.isEmpty()) throw ApiException("Add at least one person with an amount.")
        val category = ensureCategory(draft.categoryName)
        val request = GroupTransactionRequest(
            categoryId = category.id,
            tax = draft.tax.coerceAtLeast(0),
            service = draft.service.coerceAtLeast(0),
            groupTransactionDate = ApiTime.format(draft.dateTime),
            splits = participants.map { SplitRequest(name = it.name.trim().take(100), amount = it.subtotal) }
        )
        val created = apiCall { api.createGroupTransaction(request) }
        val id = created.groupTransactionId.orEmpty()
        val title = draft.title.trim().ifBlank { "${category.name} split bill" }
        if (id.isNotEmpty()) sessionStore.saveSplitTitle(id, title)
        return created.toSplitBill(mapOf(id to title))
    }

    suspend fun setSplitPaid(billId: String, shareId: String, isPaid: Boolean) {
        apiCall {
            api.updateSplitStatus(billId, shareId, SplitStatusRequest(if (isPaid) "Completed" else "Pending"))
        }
    }

    suspend fun deleteSplitBill(id: String) {
        apiCallNoContent { api.deleteGroupTransaction(id) }
        sessionStore.removeSplitTitle(id)
    }

    suspend fun ledger(from: LocalDateTime, to: LocalDateTime): Ledger = coroutineScope {
        val transactions = async { transactions(from, to) }
        val bills = async { splitBills() }
        Ledger(
            transactions = transactions.await(),
            splitBills = bills.await().filter { !it.dateTime.isBefore(from) && !it.dateTime.isAfter(to) }
        )
    }

    private companion object {
        const val PageSize = 100
        const val MaxPages = 20
    }
}
