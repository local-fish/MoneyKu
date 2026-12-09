package com.example.moneyku.data.remote

import com.google.gson.JsonParser
import retrofit2.HttpException
import java.io.IOException

class ApiException(message: String, val code: Int? = null) : Exception(message)

private const val NetworkErrorMessage = "Can't reach the MoneyKu server. Check your internet connection and make sure the backend is running."
private const val GenericErrorMessage = "Something went wrong. Please try again."

private val KnownMessages = listOf(
    "Email atau password salah" to "Incorrect email or password.",
    "Email sudah terdaftar" to "This email is already registered.",
    "Username sudah dipakai" to "This username is already taken.",
    "username hanya boleh" to "Username can only contain letters, numbers, dots, and underscores.",
    "phoneNumber tidak valid" to "Phone number is not valid.",
    "Saldo main account tidak cukup" to "Your unallocated balance is not enough.",
    "Saldo kategori tidak cukup" to "This budget doesn't have enough balance.",
    "Kategori masih dipakai" to "This budget is still used by transactions. Move or delete them first.",
    "Kategori tidak ditemukan" to "Budget category not found.",
    "Transaksi tidak ditemukan" to "Transaction not found.",
    "Group transaction tidak ditemukan" to "Split bill not found.",
    "Split transaction tidak ditemukan" to "Split member not found.",
    "Notifikasi tidak ditemukan" to "Notification not found.",
    "User tidak ditemukan" to "Account not found.",
    "Main account tidak ditemukan" to "Main balance not found."
)

private fun translate(message: String): String =
    KnownMessages.firstOrNull { message.contains(it.first, ignoreCase = true) }?.second ?: message

private fun parseServerMessage(body: String?): String? {
    if (body.isNullOrBlank()) return null
    return try {
        val element = JsonParser.parseString(body).asJsonObject.get("message") ?: return null
        when {
            element.isJsonArray -> element.asJsonArray.mapNotNull { item ->
                if (item.isJsonPrimitive) translate(item.asString) else null
            }.distinct().joinToString("\n").ifBlank { null }
            element.isJsonPrimitive -> translate(element.asString)
            else -> null
        }
    } catch (e: Exception) {
        null
    }
}

fun Throwable.toApiException(): ApiException = when (this) {
    is ApiException -> this
    is HttpException -> {
        val body = try {
            response()?.errorBody()?.string()
        } catch (e: IOException) {
            null
        }
        val serverMessage = parseServerMessage(body)
        val fallback = when (code()) {
            401 -> "Your session has ended. Please log in again."
            403 -> "You don't have access to this data."
            404 -> "Data not found."
            in 500..599 -> "The server is having a problem. Please try again later."
            else -> GenericErrorMessage
        }
        ApiException(serverMessage ?: fallback, code())
    }
    is com.google.gson.JsonParseException -> ApiException("The server sent an unexpected response.")
    is IOException -> ApiException(NetworkErrorMessage)
    else -> ApiException(message?.takeIf { it.isNotBlank() } ?: GenericErrorMessage)
}

suspend fun <T> apiCall(block: suspend () -> T): T = try {
    block()
} catch (e: kotlinx.coroutines.CancellationException) {
    throw e
} catch (e: Throwable) {
    throw e.toApiException()
}

suspend fun apiCallNoContent(block: suspend () -> retrofit2.Response<Unit>) {
    val response = apiCall(block)
    if (!response.isSuccessful) throw HttpException(response).toApiException()
}
