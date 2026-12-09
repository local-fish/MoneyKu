package com.example.moneyku.data.model

import java.time.LocalDateTime

const val SplitOwnerName = "You"

val DefaultExpenseCategories = listOf(
    "Food & Drinks",
    "Transport",
    "Shopping",
    "Bills",
    "Entertainment",
    "Health",
    "Education",
    "Others"
)

val DefaultIncomeCategories = listOf(
    "Salary",
    "Freelance",
    "Gift",
    "Investment",
    "Others"
)

val PaymentMethods = listOf("Cash", "Debit BCA", "Debit Mandiri", "GoPay", "OVO", "QRIS")

enum class TransactionKind { INCOME, EXPENSE }

data class UserProfile(
    val id: String,
    val username: String,
    val email: String,
    val phoneNumber: String?
)

data class AccountSummary(
    val unallocated: Long,
    val totalBudget: Long,
    val totalBalance: Long,
    val categoryCount: Int
)

data class Category(
    val id: String,
    val name: String,
    val balance: Long
)

data class Transaction(
    val id: String,
    val categoryId: String,
    val categoryName: String,
    val kind: TransactionKind,
    val amount: Long,
    val title: String,
    val note: String,
    val dateTime: LocalDateTime
) {
    val isIncome: Boolean
        get() = kind == TransactionKind.INCOME
}

data class TransactionDraft(
    val kind: TransactionKind,
    val amount: Long,
    val categoryName: String,
    val title: String,
    val paymentMethod: String,
    val dateTime: LocalDateTime
)

data class SplitShare(
    val id: String,
    val name: String,
    val amount: Long,
    val isPaid: Boolean
) {
    val isOwner: Boolean
        get() = name == SplitOwnerName
}

data class SplitBill(
    val id: String,
    val title: String,
    val categoryId: String,
    val categoryName: String,
    val total: Long,
    val tax: Long,
    val service: Long,
    val dateTime: LocalDateTime,
    val shares: List<SplitShare>
) {
    val friends: List<SplitShare>
        get() = shares.filterNot { it.isOwner }

    val ownerShare: Long
        get() = shares.filter { it.isOwner }.sumOf { it.amount }

    val paidByFriends: Long
        get() = friends.filter { it.isPaid }.sumOf { it.amount }

    val pendingFromFriends: Long
        get() = friends.filterNot { it.isPaid }.sumOf { it.amount }

    val friendsTotal: Long
        get() = friends.sumOf { it.amount }

    val isSettled: Boolean
        get() = pendingFromFriends == 0L

    val netCost: Long
        get() = total - paidByFriends
}

data class SplitParticipantDraft(
    val name: String,
    val subtotal: Long
)

data class SplitBillDraft(
    val title: String,
    val categoryName: String,
    val tax: Long,
    val service: Long,
    val participants: List<SplitParticipantDraft>,
    val dateTime: LocalDateTime
)

enum class EntryKind { TRANSACTION, SPLIT_BILL }

data class LedgerEntry(
    val id: String,
    val kind: EntryKind,
    val title: String,
    val categoryName: String,
    val detail: String,
    val dateTime: LocalDateTime,
    val amount: Long,
    val netAmount: Long,
    val isIncome: Boolean,
    val isPending: Boolean
)

fun Transaction.toLedgerEntry(): LedgerEntry = LedgerEntry(
    id = id,
    kind = EntryKind.TRANSACTION,
    title = title,
    categoryName = categoryName,
    detail = note,
    dateTime = dateTime,
    amount = amount,
    netAmount = amount,
    isIncome = isIncome,
    isPending = false
)

fun SplitBill.toLedgerEntry(): LedgerEntry = LedgerEntry(
    id = id,
    kind = EntryKind.SPLIT_BILL,
    title = title,
    categoryName = categoryName,
    detail = if (isSettled) "Split bill settled" else "Waiting from friends",
    dateTime = dateTime,
    amount = total,
    netAmount = netCost,
    isIncome = false,
    isPending = !isSettled
)

enum class NotificationKind { TRANSACTION, SPLIT_BILL, SPLIT_PAYMENT, LOW_BALANCE, OTHER }

data class AppNotification(
    val id: String,
    val kind: NotificationKind,
    val title: String,
    val message: String,
    val isRead: Boolean,
    val createdAt: LocalDateTime
)

object SplitMath {
    fun distribute(subtotals: List<Long>, tax: Long, service: Long): List<Long> {
        if (subtotals.isEmpty()) return emptyList()
        val subtotal = subtotals.sum()
        val extra = tax + service
        var distributed = 0L
        return subtotals.mapIndexed { index, amount ->
            val share = when {
                index == subtotals.lastIndex -> extra - distributed
                subtotal == 0L -> 0L
                else -> Math.round(extra.toDouble() * amount / subtotal)
            }
            distributed += share
            amount + share
        }
    }

    fun equalParts(total: Long, people: Int): List<Long> {
        if (people <= 0) return emptyList()
        val base = total / people
        val remainder = total - base * people
        return List(people) { index -> if (index == people - 1) base + remainder else base }
    }
}

data class SplitPrefillItem(
    val name: String,
    val price: Long,
    val quantity: Int
)

data class SplitPrefill(
    val title: String,
    val categoryName: String,
    val subtotal: Long,
    val items: List<SplitPrefillItem> = emptyList(),
    val tax: Long = 0,
    val service: Long = 0,
    val dateTime: LocalDateTime? = null
)
