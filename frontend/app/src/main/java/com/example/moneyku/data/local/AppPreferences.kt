package com.example.moneyku.data.local

import android.content.Context

object AppPreferences {
    private const val PrefsName = "moneyku_settings"
    private const val ReceiptCountKey = "receipts_scanned"
    private const val BudgetRemindersKey = "budget_reminders"

    fun receiptsScanned(context: Context): Int =
        context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE).getInt(ReceiptCountKey, 0)

    fun addScannedReceipt(context: Context) {
        val prefs = context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
        prefs.edit().putInt(ReceiptCountKey, prefs.getInt(ReceiptCountKey, 0) + 1).apply()
    }

    fun budgetReminders(context: Context): Boolean =
        context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE).getBoolean(BudgetRemindersKey, true)

    fun setBudgetReminders(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE).edit().putBoolean(BudgetRemindersKey, enabled).apply()
    }
}
