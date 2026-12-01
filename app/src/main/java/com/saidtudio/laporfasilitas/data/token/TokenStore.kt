package com.saidtudio.laporfasilitas.data.token

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.saidtudio.laporfasilitas.data.api.SessionTokens
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

// Must be declared once, at the top level of the file.
private val Context.authDataStore: DataStore<Preferences> by preferencesDataStore(name = "auth")

/**
 * Keeps the API token in app-private storage. For stronger protection, encrypt the value with a
 * key from the Android Keystore before saving it.
 */
class TokenStore(context: Context) : SessionTokens {

    private val dataStore = context.applicationContext.authDataStore

    val token: Flow<String?> = dataStore.data.map { it[KEY_TOKEN] }

    override suspend fun current(): String? = token.first()

    suspend fun save(token: String) {
        dataStore.edit { it[KEY_TOKEN] = token }
    }

    override suspend fun clear() {
        dataStore.edit { it.remove(KEY_TOKEN) }
    }

    private companion object {
        val KEY_TOKEN = stringPreferencesKey("auth_token")
    }
}
