package com.example.moneyku.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import java.io.IOException

private val Context.moneyKuDataStore: DataStore<Preferences> by preferencesDataStore(name = "moneyku_session")

data class StoredUser(
    val username: String,
    val email: String
)

class SessionStore(context: Context) {
    private val dataStore = context.applicationContext.moneyKuDataStore

    private val tokenKey = stringPreferencesKey("access_token")
    private val usernameKey = stringPreferencesKey("username")
    private val emailKey = stringPreferencesKey("email")
    private val splitTitlePrefix = "split_title_"

    private val safeData: Flow<Preferences> = dataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    suspend fun readToken(): String? = safeData.first()[tokenKey]

    suspend fun readUser(): StoredUser? {
        val prefs = safeData.first()
        val username = prefs[usernameKey] ?: return null
        return StoredUser(username = username, email = prefs[emailKey].orEmpty())
    }

    suspend fun saveSession(token: String, username: String, email: String) {
        dataStore.edit { prefs ->
            prefs[tokenKey] = token
            prefs[usernameKey] = username
            prefs[emailKey] = email
        }
    }

    suspend fun saveUser(username: String, email: String) {
        dataStore.edit { prefs ->
            prefs[usernameKey] = username
            prefs[emailKey] = email
        }
    }

    suspend fun clearSession() {
        dataStore.edit { prefs ->
            prefs.remove(tokenKey)
            prefs.remove(usernameKey)
            prefs.remove(emailKey)
        }
    }

    suspend fun splitTitles(): Map<String, String> =
        safeData.first().asMap().mapNotNull { (key, value) ->
            if (key.name.startsWith(splitTitlePrefix) && value is String) {
                key.name.removePrefix(splitTitlePrefix) to value
            } else {
                null
            }
        }.toMap()

    suspend fun saveSplitTitle(id: String, title: String) {
        dataStore.edit { prefs -> prefs[stringPreferencesKey(splitTitlePrefix + id)] = title }
    }

    suspend fun removeSplitTitle(id: String) {
        dataStore.edit { prefs -> prefs.remove(stringPreferencesKey(splitTitlePrefix + id)) }
    }
}

class SessionManager(private val store: SessionStore) {
    @Volatile
    var token: String? = null
        private set

    private val _expired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val expired: SharedFlow<Unit> = _expired.asSharedFlow()

    suspend fun restore(): Boolean {
        token = store.readToken()
        return token != null
    }

    suspend fun start(token: String, username: String, email: String) {
        this.token = token
        store.saveSession(token, username, email)
    }

    suspend fun end() {
        token = null
        store.clearSession()
    }

    fun onUnauthorized() {
        if (token != null) {
            token = null
            _expired.tryEmit(Unit)
        }
    }
}
