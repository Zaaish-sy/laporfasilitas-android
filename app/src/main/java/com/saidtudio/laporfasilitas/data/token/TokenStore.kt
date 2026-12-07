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
import kotlinx.coroutines.flow.onStart

// Must be declared once, at the top level of the file.
private val Context.authDataStore: DataStore<Preferences> by preferencesDataStore(name = "auth")

/**
 * Keeps the API token in app-private storage, sealed by [cipher] so the file never holds the
 * token in readable form. The file is also left out of backups (see the backup rules).
 *
 * Older versions stored the token in plain text under another key. That token is sealed the first
 * time the store is read, and the plain copy is removed, so nobody has to sign in again.
 */
class TokenStore(
    private val dataStore: DataStore<Preferences>,
    private val cipher: TokenCipher,
) : SessionTokens {

    constructor(context: Context) : this(context.applicationContext.authDataStore, KeystoreTokenCipher())

    @Volatile
    private var legacyChecked = false

    /** The value last opened, so the Keystore is not asked again for every request. */
    @Volatile
    private var opened: Pair<String, String?>? = null

    val token: Flow<String?> = dataStore.data
        .onStart { sealLegacyToken() }
        .map { preferences -> open(preferences[KEY_TOKEN]) }

    override suspend fun current(): String? = token.first()

    suspend fun save(token: String) {
        dataStore.edit {
            it[KEY_TOKEN] = cipher.encrypt(token)
            it.remove(KEY_LEGACY_TOKEN)
        }
    }

    override suspend fun clear() {
        dataStore.edit {
            it.remove(KEY_TOKEN)
            it.remove(KEY_LEGACY_TOKEN)
        }
    }

    /** A value that cannot be opened counts as no token: the person signs in again. */
    private fun open(sealed: String?): String? {
        if (sealed == null) return null
        opened?.let { if (it.first == sealed) return it.second }
        return cipher.decrypt(sealed).also { opened = sealed to it }
    }

    private suspend fun sealLegacyToken() {
        if (legacyChecked) return
        dataStore.edit { preferences ->
            val legacy = preferences[KEY_LEGACY_TOKEN] ?: return@edit
            // A token sealed already is newer than the plain one, so the plain one is only dropped.
            if (preferences[KEY_TOKEN] == null) preferences[KEY_TOKEN] = cipher.encrypt(legacy)
            preferences.remove(KEY_LEGACY_TOKEN)
        }
        legacyChecked = true
    }

    internal companion object {
        const val KEY_NAME = "auth_token_sealed"
        const val LEGACY_KEY_NAME = "auth_token"

        private val KEY_TOKEN = stringPreferencesKey(KEY_NAME)
        private val KEY_LEGACY_TOKEN = stringPreferencesKey(LEGACY_KEY_NAME)
    }
}
