package com.saidtudio.laporfasilitas.data.token

/**
 * Seals the API token before it is written to disk. An interface so the store's logic can be
 * tested on the JVM, where the Android Keystore does not exist.
 */
interface TokenCipher {
    /** Returns text that is safe to store. Throws if the token cannot be sealed. */
    fun encrypt(plain: String): String

    /** Returns null when the value cannot be opened: damaged, or sealed by a key this device no longer has. */
    fun decrypt(sealed: String): String?
}
