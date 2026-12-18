package com.equilux.core.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.equilux.core.domain.data.TodayLayout
import com.equilux.core.domain.data.TodayLayoutRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

class DataStoreTodayLayoutRepository(
    private val dataStore: DataStore<Preferences>,
) : TodayLayoutRepository {
    override val layout: Flow<TodayLayout> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }.map { prefs ->
            val order = prefs[Keys.ORDER]?.split(",")?.filter { it.isNotBlank() }.orEmpty()
            val hidden = prefs[Keys.HIDDEN]
                ?.split(",")
                ?.filter { it.isNotBlank() }
                ?.toSet()
                .orEmpty()
            TodayLayout.sanitize(order, hidden)
        }

    override suspend fun update(layout: TodayLayout) {
        val sanitized = TodayLayout.sanitize(layout.order, layout.hidden)
        dataStore.edit { prefs ->
            prefs[Keys.ORDER] = sanitized.order.joinToString(",")
            prefs[Keys.HIDDEN] = sanitized.hidden.joinToString(",")
        }
    }

    private object Keys {
        val ORDER = stringPreferencesKey("today_card_order")
        val HIDDEN = stringPreferencesKey("today_hidden_cards")
    }
}
