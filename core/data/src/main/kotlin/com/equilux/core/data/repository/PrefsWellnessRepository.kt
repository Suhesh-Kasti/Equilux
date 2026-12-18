package com.equilux.core.data.repository

import com.equilux.core.domain.data.UserPrefs
import com.equilux.core.domain.data.UserPrefsRepository
import com.equilux.core.domain.wellness.WellnessRepository
import com.equilux.core.domain.wellness.WellnessSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject

class PrefsWellnessRepository(
    private val userPrefsRepository: UserPrefsRepository,
) : WellnessRepository {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override val snapshot: Flow<WellnessSnapshot> = userPrefsRepository.observePrefs().map { prefs ->
        decode(prefs?.prefsJson)
    }

    override suspend fun update(transform: (WellnessSnapshot) -> WellnessSnapshot) {
        val existing = userPrefsRepository.getPrefs()
        val current = decode(existing?.prefsJson)
        val next = transform(current)
        val root = parseRoot(existing?.prefsJson)
        val merged = JsonObject(root + ("wellness" to json.encodeToJsonElement(next)))
        val base = existing ?: UserPrefs(id = PREF_ID, prefsJson = "{}")
        userPrefsRepository.savePrefs(base.copy(prefsJson = merged.toString(), dirty = true))
    }

    private fun decode(raw: String?): WellnessSnapshot {
        val wellness = parseRoot(raw)["wellness"] ?: return WellnessSnapshot()
        return runCatching { json.decodeFromJsonElement(WellnessSnapshot.serializer(), wellness) }
            .getOrDefault(WellnessSnapshot())
    }

    private fun parseRoot(raw: String?): JsonObject {
        if (raw.isNullOrBlank()) return JsonObject(emptyMap())
        return runCatching { Json.parseToJsonElement(raw).jsonObject }.getOrDefault(JsonObject(emptyMap()))
    }

    private companion object {
        const val PREF_ID = "equilux_wellness"
    }
}
