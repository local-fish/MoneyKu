package com.example.moneyku.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.moneyku.data.remote.toApiException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

abstract class BaseViewModel : ViewModel() {
    protected fun launchSafely(
        onError: (String) -> Unit,
        block: suspend CoroutineScope.() -> Unit
    ): Job = viewModelScope.launch {
        try {
            coroutineScope { block() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onError(e.toApiException().message ?: "Something went wrong.")
        }
    }
}
