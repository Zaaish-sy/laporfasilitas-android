package com.saidtudio.laporfasilitas.data.token

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** What reaches the disk and what comes back, with a stand-in for the Keystore. */
class TokenStoreTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val sealedKey = stringPreferencesKey(TokenStore.KEY_NAME)
    private val legacyKey = stringPreferencesKey(TokenStore.LEGACY_KEY_NAME)

    private lateinit var scope: CoroutineScope
    private lateinit var dataStore: DataStore<Preferences>
    private val cipher = FakeCipher()
    private lateinit var store: TokenStore

    /** Sealing is reversible but never leaves the token readable. A key that is gone cannot open anything. */
    private class FakeCipher : TokenCipher {
        var keyAvailable = true

        override fun encrypt(plain: String) = "sealed:" + plain.reversed()

        override fun decrypt(sealed: String): String? =
            if (keyAvailable && sealed.startsWith("sealed:")) sealed.removePrefix("sealed:").reversed() else null
    }

    @Before
    fun setUp() {
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        dataStore = PreferenceDataStoreFactory.create(scope = scope) { File(folder.root, "auth.preferences_pb") }
        store = TokenStore(dataStore, cipher)
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    private suspend fun disk(): Preferences = dataStore.data.first()

    @Test
    fun `no token before anyone signs in`() = runBlocking<Unit> {
        assertNull(store.current())
        assertNull(store.token.first())
    }

    @Test
    fun `a saved token is read back`() = runBlocking<Unit> {
        store.save("abc|123")

        assertEquals("abc|123", store.current())
        assertEquals("abc|123", store.token.first())
    }

    @Test
    fun `the token is never on disk in readable form`() = runBlocking<Unit> {
        store.save("abc|123")

        val stored = disk()[sealedKey]
        assertEquals("sealed:" + "abc|123".reversed(), stored)
        assertFalse(stored!!.contains("abc|123"))
        assertNull(disk()[legacyKey])
    }

    @Test
    fun `a plain token from an older version is sealed and the plain copy is removed`() = runBlocking<Unit> {
        dataStore.edit { it[legacyKey] = "old-token" }

        assertEquals("old-token", store.current())

        assertNull(disk()[legacyKey])
        assertEquals("sealed:" + "old-token".reversed(), disk()[sealedKey])
    }

    @Test
    fun `a sealed token wins over a leftover plain one`() = runBlocking<Unit> {
        store.save("new-token")
        dataStore.edit { it[legacyKey] = "old-token" }
        val fresh = TokenStore(dataStore, cipher)

        assertEquals("new-token", fresh.current())
        assertNull(disk()[legacyKey])
    }

    @Test
    fun `a value that cannot be opened counts as signed out, and signing in again works`() = runBlocking<Unit> {
        store.save("abc|123")
        cipher.keyAvailable = false
        val restored = TokenStore(dataStore, cipher)

        assertNull(restored.current())

        cipher.keyAvailable = true
        restored.save("fresh")
        assertEquals("fresh", TokenStore(dataStore, cipher).current())
    }

    @Test
    fun `clearing removes the sealed and the plain token`() = runBlocking<Unit> {
        store.save("abc|123")
        dataStore.edit { it[legacyKey] = "stray" }

        store.clear()

        assertNull(store.current())
        assertTrue(disk().asMap().isEmpty())
    }

    @Test
    fun `saving a new token replaces the old one`() = runBlocking<Unit> {
        store.save("first")
        store.save("second")

        assertEquals("second", store.current())
    }
}
