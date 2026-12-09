package com.example.moneyku.data.repository

import com.example.moneyku.data.local.SessionManager
import com.example.moneyku.data.local.SessionStore
import com.example.moneyku.data.local.StoredUser
import com.example.moneyku.data.model.UserProfile
import com.example.moneyku.data.remote.ApiException
import com.example.moneyku.data.remote.MoneyKuApi
import com.example.moneyku.data.remote.apiCall
import com.example.moneyku.data.remote.dto.AuthResponse
import com.example.moneyku.data.remote.dto.LoginRequest
import com.example.moneyku.data.remote.dto.RegisterRequest
import com.example.moneyku.data.remote.dto.UpdateUserRequest
import com.example.moneyku.data.remote.toProfile

class AuthRepository(
    private val api: MoneyKuApi,
    private val sessionManager: SessionManager,
    private val sessionStore: SessionStore
) {
    suspend fun login(email: String, password: String): UserProfile {
        val response = apiCall { api.login(LoginRequest(email = email.trim(), password = password)) }
        return startSession(response)
    }

    suspend fun register(username: String, email: String, password: String, phoneNumber: String?): UserProfile {
        val response = apiCall {
            api.register(
                RegisterRequest(
                    username = username.trim(),
                    email = email.trim(),
                    password = password,
                    phoneNumber = phoneNumber?.trim()?.ifBlank { null }
                )
            )
        }
        return startSession(response)
    }

    suspend fun cachedUser(): StoredUser? = sessionStore.readUser()

    suspend fun profile(): UserProfile {
        val profile = apiCall { api.me() }.toProfile()
        sessionStore.saveUser(profile.username, profile.email)
        return profile
    }

    suspend fun updateProfile(username: String, phoneNumber: String?): UserProfile {
        val profile = apiCall {
            api.updateMe(
                UpdateUserRequest(
                    username = username.trim(),
                    phoneNumber = phoneNumber?.trim()?.ifBlank { null }
                )
            )
        }.toProfile()
        sessionStore.saveUser(profile.username, profile.email)
        return profile
    }

    suspend fun logout() {
        sessionManager.end()
    }

    private suspend fun startSession(response: AuthResponse): UserProfile {
        val token = response.accessToken ?: throw ApiException("The server did not return a login token.")
        val profile = response.user?.toProfile() ?: throw ApiException("The server did not return account data.")
        sessionManager.start(token, profile.username, profile.email)
        return profile
    }
}
