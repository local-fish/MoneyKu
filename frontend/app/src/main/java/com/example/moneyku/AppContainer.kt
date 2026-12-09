package com.example.moneyku

import android.content.Context
import com.example.moneyku.data.local.SessionManager
import com.example.moneyku.data.local.SessionStore
import com.example.moneyku.data.remote.ApiClient
import com.example.moneyku.data.remote.MoneyKuApi
import com.example.moneyku.data.repository.AuthRepository
import com.example.moneyku.data.repository.FinanceRepository
import com.example.moneyku.data.repository.NotificationRepository

class AppContainer(context: Context) {
    val sessionStore = SessionStore(context)
    val sessionManager = SessionManager(sessionStore)
    private val api: MoneyKuApi = ApiClient.create(BuildConfig.API_BASE_URL, sessionManager)
    val authRepository = AuthRepository(api, sessionManager, sessionStore)
    val financeRepository = FinanceRepository(api, sessionStore)
    val notificationRepository = NotificationRepository(api)
}
