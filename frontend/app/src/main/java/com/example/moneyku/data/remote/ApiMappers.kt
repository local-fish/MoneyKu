package com.example.moneyku.data.remote

import com.example.moneyku.data.model.AccountSummary
import com.example.moneyku.data.model.AppNotification
import com.example.moneyku.data.model.Category
import com.example.moneyku.data.model.NotificationKind
import com.example.moneyku.data.model.SplitBill
import com.example.moneyku.data.model.SplitShare
import com.example.moneyku.data.model.Transaction
import com.example.moneyku.data.model.TransactionKind
import com.example.moneyku.data.model.UserProfile
import com.example.moneyku.data.remote.dto.AccountDto
import com.example.moneyku.data.remote.dto.CategoryDto
import com.example.moneyku.data.remote.dto.GroupTransactionDto
import com.example.moneyku.data.remote.dto.NotificationDto
import com.example.moneyku.data.remote.dto.TransactionDto
import com.example.moneyku.data.remote.dto.UserDto
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit

object ApiTime {
    fun parse(value: String?): LocalDateTime = try {
        if (value.isNullOrBlank()) {
            LocalDateTime.now()
        } else {
            LocalDateTime.ofInstant(Instant.parse(value), ZoneId.systemDefault())
        }
    } catch (e: DateTimeParseException) {
        LocalDateTime.now()
    }

    fun format(value: LocalDateTime): String =
        value.atZone(ZoneId.systemDefault()).toInstant().truncatedTo(ChronoUnit.SECONDS).toString()
}

fun Double?.toRupiah(): Long = Math.round(this ?: 0.0)

fun UserDto.toProfile(): UserProfile = UserProfile(
    id = userId.orEmpty(),
    username = username.orEmpty(),
    email = email.orEmpty(),
    phoneNumber = phoneNumber
)

fun AccountDto.toSummary(): AccountSummary = AccountSummary(
    unallocated = balance.toRupiah(),
    totalBudget = totalBudget.toRupiah(),
    totalBalance = totalBalance.toRupiah(),
    categoryCount = categoryCount ?: 0
)

fun CategoryDto.toCategory(): Category = Category(
    id = categoryId.orEmpty(),
    name = name.orEmpty(),
    balance = balance.toRupiah()
)

fun TransactionDto.toTransaction(): Transaction = Transaction(
    id = transactionId.orEmpty(),
    categoryId = categoryId.orEmpty(),
    categoryName = category?.name ?: "Others",
    kind = if (type == "Income") TransactionKind.INCOME else TransactionKind.EXPENSE,
    amount = amount.toRupiah(),
    title = title.orEmpty(),
    note = note.orEmpty(),
    dateTime = ApiTime.parse(transactionDate)
)

fun GroupTransactionDto.toSplitBill(titles: Map<String, String>): SplitBill {
    val id = groupTransactionId.orEmpty()
    val categoryName = category?.name ?: "Others"
    val shares = splits.orEmpty().map { split ->
        SplitShare(
            id = split.splitTransactionId.orEmpty(),
            name = split.name.orEmpty(),
            amount = split.amount.toRupiah(),
            isPaid = split.status == "Completed"
        )
    }.sortedWith(compareBy<SplitShare>({ !it.isOwner }, { it.name.lowercase() }))
    return SplitBill(
        id = id,
        title = titles[id] ?: "$categoryName split bill",
        categoryId = categoryId.orEmpty(),
        categoryName = categoryName,
        total = totalAmount.toRupiah(),
        tax = tax.toRupiah(),
        service = service.toRupiah(),
        dateTime = ApiTime.parse(groupTransactionDate),
        shares = shares
    )
}

private val NotificationTranslations: List<Pair<Regex, (MatchResult) -> String>> = listOf(
    Regex("^Pengeluaran \"(.*)\" sebesar (.+) berhasil dicatat\\.$") to { m -> "Expense \"${m.groupValues[1]}\" of ${m.groupValues[2]} was recorded." },
    Regex("^Pemasukan \"(.*)\" sebesar (.+) berhasil dicatat\\.$") to { m -> "Income \"${m.groupValues[1]}\" of ${m.groupValues[2]} was recorded." },
    Regex("^Tagihan (.+) dibagi ke (\\d+) orang\\.$") to { m -> "A bill of ${m.groupValues[1]} was split between ${m.groupValues[2]} people." },
    Regex("^(.+) sudah membayar (.+)\\.$") to { m -> "${m.groupValues[1]} has paid ${m.groupValues[2]}." },
    Regex("^Pembayaran (.+) \\((.+)\\) dikembalikan ke status Pending\\.$") to { m -> "Payment from ${m.groupValues[1]} (${m.groupValues[2]}) was moved back to pending." },
    Regex("^Saldo kategori \"(.*)\" sekarang (.+)\\.$") to { m -> "The \"${m.groupValues[1]}\" budget is now ${m.groupValues[2]}." }
)

private fun translateNotification(message: String): String {
    NotificationTranslations.forEach { (regex, build) ->
        val match = regex.find(message)
        if (match != null) return build(match)
    }
    return message
}

fun NotificationDto.toNotification(): AppNotification {
    val kind = when (type) {
        "Transaction" -> NotificationKind.TRANSACTION
        "GroupTransaction" -> NotificationKind.SPLIT_BILL
        "SplitPayment" -> NotificationKind.SPLIT_PAYMENT
        "LowBalance" -> NotificationKind.LOW_BALANCE
        else -> NotificationKind.OTHER
    }
    val englishTitle = when (kind) {
        NotificationKind.TRANSACTION -> if (title?.startsWith("Pemasukan") == true) "Income recorded" else "Expense recorded"
        NotificationKind.SPLIT_BILL -> "Split bill created"
        NotificationKind.SPLIT_PAYMENT -> "Split bill updated"
        NotificationKind.LOW_BALANCE -> "Budget is below zero"
        NotificationKind.OTHER -> title.orEmpty()
    }
    return AppNotification(
        id = notificationId.orEmpty(),
        kind = kind,
        title = englishTitle,
        message = translateNotification(message.orEmpty()),
        isRead = isRead == true,
        createdAt = ApiTime.parse(createdAt)
    )
}
