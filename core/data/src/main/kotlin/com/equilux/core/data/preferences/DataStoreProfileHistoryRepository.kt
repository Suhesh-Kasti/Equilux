package com.equilux.core.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.equilux.core.domain.data.ProfileHistoryRepository
import com.equilux.core.domain.data.TargetSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

class DataStoreProfileHistoryRepository(
    private val dataStore: DataStore<Preferences>,
) : ProfileHistoryRepository {
    override val history: Flow<List<TargetSnapshot>> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }.map { prefs -> decode(prefs[Keys.HISTORY]) }

    override suspend fun record(snapshot: TargetSnapshot) {
        dataStore.edit { prefs ->
            val existing = decode(prefs[Keys.HISTORY])
            val next = (listOf(snapshot) + existing).take(MAX_ENTRIES)
            prefs[Keys.HISTORY] = next.joinToString("\n") { encode(it) }
        }
    }

    private fun encode(snapshot: TargetSnapshot): String =
        listOf(
            snapshot.recordedAt,
            snapshot.kcal,
            snapshot.proteinG,
            snapshot.carbsG,
            snapshot.fatG,
            snapshot.waterMl,
            snapshot.stepGoal,
            snapshot.goal,
            snapshot.weightKg,
        ).joinToString("|")

    private fun decode(raw: String?): List<TargetSnapshot> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw
            .lineSequence()
            .mapNotNull { line ->
                val parts = line.split("|")
                if (parts.size != 9) return@mapNotNull null
                val numbers = parts.take(7).mapNotNull { it.toIntOrNull() }
                val weight = parts[8].toDoubleOrNull()
                if (numbers.size != 7 || weight == null) return@mapNotNull null
                TargetSnapshot(
                    recordedAt = parts[0].toLongOrNull() ?: return@mapNotNull null,
                    kcal = numbers[1],
                    proteinG = numbers[2],
                    carbsG = numbers[3],
                    fatG = numbers[4],
                    waterMl = numbers[5],
                    stepGoal = numbers[6],
                    goal = parts[7],
                    weightKg = weight,
                )
            }.toList()
    }

    private object Keys {
        val HISTORY = stringPreferencesKey("profile_target_history")
    }

    private companion object {
        const val MAX_ENTRIES = 12
    }
}
