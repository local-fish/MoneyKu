package com.example.moneyku.data.repository

import com.example.moneyku.data.model.AppNotification
import com.example.moneyku.data.remote.MoneyKuApi
import com.example.moneyku.data.remote.apiCall
import com.example.moneyku.data.remote.apiCallNoContent
import com.example.moneyku.data.remote.toNotification

class NotificationRepository(private val api: MoneyKuApi) {
    suspend fun notifications(): List<AppNotification> =
        apiCall { api.notifications() }.map { it.toNotification() }

    suspend fun unreadCount(): Int = notifications().count { !it.isRead }

    suspend fun markRead(id: String) {
        apiCall { api.markNotificationRead(id) }
    }

    suspend fun markAllRead() {
        apiCall { api.markAllNotificationsRead() }
    }

    suspend fun delete(id: String) {
        apiCallNoContent { api.deleteNotification(id) }
    }
}
