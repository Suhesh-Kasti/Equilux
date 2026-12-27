package com.equilux.core.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.equilux.core.domain.data.TodayLayout
import com.equilux.core.domain.data.TodayLayoutRepository
import com.equilux.core.domain.data.TodayMetrics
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
            TodayLayout.sanitize(
                order = order,
                hidden = hidden,
                outerRing = prefs[Keys.OUTER_RING].orEmpty(),
                innerRing = prefs[Keys.INNER_RING].orEmpty(),
                stat1 = prefs[Keys.STAT1].orEmpty(),
                stat2 = prefs[Keys.STAT2].orEmpty(),
                stat3 = prefs[Keys.STAT3].orEmpty(),
            )
        }

    override suspend fun update(layout: TodayLayout) {
        val sanitized = TodayLayout.sanitize(
            order = layout.order,
            hidden = layout.hidden,
            outerRing = layout.outerRing,
            innerRing = layout.innerRing,
            stat1 = layout.stat1,
            stat2 = layout.stat2,
            stat3 = layout.stat3,
        )
        dataStore.edit { prefs ->
            prefs[Keys.ORDER] = sanitized.order.joinToString(",")
            prefs[Keys.HIDDEN] = sanitized.hidden.joinToString(",")
            prefs[Keys.OUTER_RING] = sanitized.outerRing
            prefs[Keys.INNER_RING] = sanitized.innerRing
            prefs[Keys.STAT1] = sanitized.stat1
            prefs[Keys.STAT2] = sanitized.stat2
            prefs[Keys.STAT3] = sanitized.stat3
        }
    }

    private object Keys {
        val ORDER = stringPreferencesKey("today_card_order")
        val HIDDEN = stringPreferencesKey("today_hidden_cards")
        val OUTER_RING = stringPreferencesKey("today_outer_ring")
        val INNER_RING = stringPreferencesKey("today_inner_ring")
        val STAT1 = stringPreferencesKey("today_stat_1")
        val STAT2 = stringPreferencesKey("today_stat_2")
        val STAT3 = stringPreferencesKey("today_stat_3")
    }
}
