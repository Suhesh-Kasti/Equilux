package com.equilux.core.data.security

import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.security.SecureRandom

class DatabasePassphraseProvider(
    private val dataStore: DataStore<Preferences>,
    private val aead: KeystoreAead,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    suspend fun getOrCreatePassphrase(): ByteArray =
        withContext(ioDispatcher) {
            val prefs = dataStore.data.first()
            val iv = prefs[Keys.IV]?.let { Base64.decode(it, Base64.NO_WRAP) }
            val ciphertext = prefs[Keys.CIPHERTEXT]?.let { Base64.decode(it, Base64.NO_WRAP) }
            if (iv != null && ciphertext != null) {
                aead.decrypt(SealedBytes(iv = iv, ciphertext = ciphertext), AAD)
            } else {
                createPassphrase()
            }
        }

    private suspend fun createPassphrase(): ByteArray {
        val passphrase = ByteArray(PASSPHRASE_BYTES).also { SecureRandom().nextBytes(it) }
        val sealed = aead.encrypt(passphrase, AAD)
        dataStore.edit { prefs ->
            prefs[Keys.IV] = Base64.encodeToString(sealed.iv, Base64.NO_WRAP)
            prefs[Keys.CIPHERTEXT] = Base64.encodeToString(sealed.ciphertext, Base64.NO_WRAP)
        }
        return passphrase
    }

    suspend fun clear() {
        withContext(ioDispatcher) {
            dataStore.edit { prefs ->
                prefs.remove(Keys.IV)
                prefs.remove(Keys.CIPHERTEXT)
            }
        }
        aead.deleteKey()
    }

    private object Keys {
        val IV = stringPreferencesKey("db_key_iv")
        val CIPHERTEXT = stringPreferencesKey("db_key_ciphertext")
    }

    private companion object {
        const val PASSPHRASE_BYTES = 32
        val AAD = "equilux.db.passphrase".toByteArray(Charsets.UTF_8)
    }
}
