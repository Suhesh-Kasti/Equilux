package com.equilux.core.data.security

import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.equilux.core.domain.security.SecretStore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class KeystoreSecretStore(
    private val dataStore: DataStore<Preferences>,
    private val aead: KeystoreAead,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : SecretStore {
    override suspend fun put(
        name: String,
        value: ByteArray,
    ) {
        require(name.isNotBlank()) { "Secret name must not be blank" }
        withContext(ioDispatcher) {
            val sealed = aead.encrypt(value, name.toByteArray(Charsets.UTF_8))
            val combined = sealed.iv + sealed.ciphertext
            val encoded = Base64.encodeToString(combined, Base64.NO_WRAP)
            dataStore.edit { prefs -> prefs[keyFor(name)] = encoded }
        }
    }

    override suspend fun get(name: String): ByteArray? =
        withContext(ioDispatcher) {
            val encoded = dataStore.data.first()[keyFor(name)] ?: return@withContext null
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size <= KeystoreAead.IV_BYTES) throw SecurityException("Stored secret is malformed")
            val iv = combined.copyOfRange(0, KeystoreAead.IV_BYTES)
            val ciphertext = combined.copyOfRange(KeystoreAead.IV_BYTES, combined.size)
            aead.decrypt(SealedBytes(iv = iv, ciphertext = ciphertext), name.toByteArray(Charsets.UTF_8))
        }

    override suspend fun delete(name: String) {
        withContext(ioDispatcher) {
            dataStore.edit { prefs -> prefs.remove(keyFor(name)) }
        }
    }

    suspend fun clearAll() {
        withContext(ioDispatcher) {
            dataStore.edit { prefs -> prefs.clear() }
        }
        aead.deleteKey()
    }

    private fun keyFor(name: String): Preferences.Key<String> = stringPreferencesKey("secret_$name")
}
