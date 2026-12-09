package com.example.moneyku.data.model

import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth

object LedgerMath {
    private val IncomeOnlyCategories = setOf("salary", "freelance", "gift", "investment")

    fun income(entries: List<LedgerEntry>): Long = entries.filter { it.isIncome }.sumOf { it.netAmount }

    fun expense(entries: List<LedgerEntry>): Long = entries.filterNot { it.isIncome }.sumOf { it.netAmount }

    fun remainingBudget(categories: List<Category>): Long =
        categories.filterNot { it.name.trim().lowercase() in IncomeOnlyCategories }
            .sumOf { it.balance.coerceAtLeast(0) }

    fun budgetLimit(monthExpense: Long, categories: List<Category>): Long =
        monthExpense + remainingBudget(categories)

    fun pendingFromFriends(bills: List<SplitBill>): Long = bills.sumOf { it.pendingFromFriends }

    fun monthStart(month: YearMonth): LocalDateTime = month.atDay(1).atStartOfDay()

    fun monthEnd(month: YearMonth): LocalDateTime = month.atEndOfMonth().atTime(LocalTime.of(23, 59, 59))

    fun inMonth(dateTime: LocalDateTime, month: YearMonth): Boolean = YearMonth.from(dateTime) == month
}
