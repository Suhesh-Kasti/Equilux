package com.equilux.core.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.equilux.core.domain.account.OnboardingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

class DataStoreOnboardingRepository(
    private val dataStore: DataStore<Preferences>,
) : OnboardingRepository {
    private val safeData = dataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    override val welcomeDismissed: Flow<Boolean> = safeData.map { prefs ->
        prefs[Keys.WELCOME_DISMISSED] ?: false
    }

    override val onboardingDone: Flow<Boolean> = safeData.map { prefs ->
        prefs[Keys.ONBOARDING_DONE] ?: false
    }

    override suspend fun setWelcomeDismissed(dismissed: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.WELCOME_DISMISSED] = dismissed }
    }

    override suspend fun setOnboardingDone(done: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.ONBOARDING_DONE] = done }
    }

    private object Keys {
        val WELCOME_DISMISSED = booleanPreferencesKey("welcome_dismissed")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
    }
}
