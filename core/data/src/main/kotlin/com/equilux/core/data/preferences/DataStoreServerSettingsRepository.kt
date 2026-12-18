package com.equilux.core.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.equilux.core.domain.account.ServerSettingsRepository
import com.equilux.core.domain.account.normalizeServerUrl
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

class DataStoreServerSettingsRepository(
    private val dataStore: DataStore<Preferences>,
) : ServerSettingsRepository {
    private val safeData = dataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    override val serverUrl: Flow<String?> = safeData.map { it[Keys.SERVER_URL]?.takeIf(String::isNotBlank) }

    override val lastUserEmail: Flow<String?> = safeData.map { it[Keys.LAST_USER_EMAIL]?.takeIf(String::isNotBlank) }

    override suspend fun setServerUrl(url: String): String {
        val normalized = normalizeServerUrl(url)
            ?: throw IllegalArgumentException("Enter an https server URL.")
        dataStore.edit { prefs -> prefs[Keys.SERVER_URL] = normalized }
        return normalized
    }

    override suspend fun setLastUserEmail(email: String) {
        dataStore.edit { prefs -> prefs[Keys.LAST_USER_EMAIL] = email.trim().lowercase() }
    }

    private object Keys {
        val SERVER_URL = stringPreferencesKey("server_url")
        val LAST_USER_EMAIL = stringPreferencesKey("last_user_email")
    }
}
