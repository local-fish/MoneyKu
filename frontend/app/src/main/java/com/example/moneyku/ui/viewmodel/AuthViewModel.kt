package com.example.moneyku.ui.viewmodel

import android.util.Patterns
import com.example.moneyku.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AuthUiState(
    val isLoading: Boolean = false,
    val error: String? = null
)

private val UsernamePattern = Regex("^[a-zA-Z0-9_.]{3,50}$")
private val PhonePattern = Regex("^\\+?[0-9]{8,15}$")

object AuthValidator {
    fun login(email: String, password: String): String? = when {
        email.isBlank() || password.isBlank() -> "Please enter your email and password."
        !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> "Please enter a valid email address."
        else -> null
    }

    fun register(
        username: String,
        email: String,
        phone: String,
        password: String,
        confirmPassword: String,
        acceptedTerms: Boolean
    ): String? = when {
        username.isBlank() || email.isBlank() || password.isBlank() -> "Please fill in username, email, and password."
        !UsernamePattern.matches(username.trim()) -> "Username must be 3-50 characters: letters, numbers, dots, or underscores."
        !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> "Please enter a valid email address."
        phone.isNotBlank() && !PhonePattern.matches(phone.trim()) -> "Phone number must be 8-15 digits, for example +6281234567890."
        password.length < 8 -> "Password must be at least 8 characters."
        password != confirmPassword -> "Passwords don't match."
        !acceptedTerms -> "Please accept the Terms & Conditions."
        else -> null
    }
}

class AuthViewModel(private val repository: AuthRepository) : BaseViewModel() {
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun login(email: String, password: String, onSuccess: () -> Unit) {
        if (_state.value.isLoading) return
        val problem = AuthValidator.login(email, password)
        if (problem != null) {
            _state.update { it.copy(error = problem) }
            return
        }
        _state.update { AuthUiState(isLoading = true) }
        launchSafely(onError = { message -> _state.update { AuthUiState(error = message) } }) {
            repository.login(email, password)
            _state.update { AuthUiState() }
            onSuccess()
        }
    }

    fun register(
        username: String,
        email: String,
        phone: String,
        password: String,
        confirmPassword: String,
        acceptedTerms: Boolean,
        onSuccess: () -> Unit
    ) {
        if (_state.value.isLoading) return
        val problem = AuthValidator.register(username, email, phone, password, confirmPassword, acceptedTerms)
        if (problem != null) {
            _state.update { it.copy(error = problem) }
            return
        }
        _state.update { AuthUiState(isLoading = true) }
        launchSafely(onError = { message -> _state.update { AuthUiState(error = message) } }) {
            repository.register(username, email, password, phone)
            _state.update { AuthUiState() }
            onSuccess()
        }
    }
}
