@file:Suppress("ReturnCount")

package com.equilux.app.feature.fuel

import android.content.Context
import androidx.core.content.edit
import com.equilux.core.domain.wellness.LlmValidator
import dagger.hilt.android.EntryPointAccessors
import java.time.LocalDate

object AiKeyStore {
    private const val LEGACY_KEY = "ai_api_key"
    private const val KEY_PREFIX = "ai_api_key_"
    private const val MAX_KEYS = 12
    private const val PREFS = "equilux_ai_keys"

    suspend fun listKeys(context: Context): List<String> {
        val store = EntryPointAccessors
            .fromApplication(context.applicationContext, AiEntryPoint::class.java)
            .secretStore()
        val keys = linkedSetOf<String>()

        fun add(bytes: ByteArray?) {
            bytes
                ?.decodeToString()
                ?.trim()
                ?.takeIf { it.isNotBlank() }
                ?.let { keys += it }
        }
        add(store.get(LEGACY_KEY))
        for (index in 1..MAX_KEYS) add(store.get("$KEY_PREFIX$index"))
        return keys.take(MAX_KEYS)
    }

    suspend fun addKey(
        context: Context,
        rawKey: String,
    ): Boolean {
        val key = rawKey.trim()
        if (key.isBlank() || key.length > 512) return false
        val existing = listKeys(context)
        if (key in existing) return true
        if (existing.size >= MAX_KEYS) return false
        writeKeys(context, existing + key)
        clearExhausted(context, key)
        return true
    }

    suspend fun removeKey(
        context: Context,
        index: Int,
    ) {
        val keys = listKeys(context).toMutableList()
        if (index !in keys.indices) return
        val removed = keys.removeAt(index)
        writeKeys(context, keys)
        clearExhausted(context, removed)
    }

    suspend fun hasKeys(context: Context): Boolean = listKeys(context).isNotEmpty()

    fun masked(key: String): String = if (key.length <= 4) "••••" else "••••" + key.takeLast(4)

    suspend fun availableKeys(
        context: Context,
        baseUrl: String,
        overrideKey: String? = null,
    ): List<String> {
        val override = overrideKey?.trim()?.takeIf { it.isNotBlank() }
        if (override != null) return listOf(override)
        val now = System.currentTimeMillis()
        val fresh = listKeys(context).filterNot { isExhausted(context, it) || isCoolingDown(context, it, now) }
        if (fresh.isNotEmpty()) return fresh
        return if (LlmValidator.isLocalEndpoint(baseUrl)) listOf("") else emptyList()
    }

    suspend fun savedKeyCount(context: Context): Int = listKeys(context).size

    fun isExhausted(
        context: Context,
        key: String,
    ): Boolean = prefs(context).getString(hash(key), null) == LocalDate.now().toString()

    fun markExhausted(
        context: Context,
        key: String,
    ) {
        if (key.isBlank()) return
        prefs(context).edit { putString(hash(key), LocalDate.now().toString()) }
    }

    fun markCooldown(
        context: Context,
        key: String,
        millis: Long = 65_000L,
    ) {
        if (key.isBlank()) return
        prefs(context).edit { putLong("cooldown_${key.hashCode()}", System.currentTimeMillis() + millis) }
    }

    private fun isCoolingDown(
        context: Context,
        key: String,
        now: Long,
    ): Boolean = prefs(context).getLong("cooldown_${key.hashCode()}", 0L) > now

    private fun clearExhausted(
        context: Context,
        key: String,
    ) {
        prefs(context).edit {
            remove(hash(key))
            remove("cooldown_${key.hashCode()}")
        }
    }

    private suspend fun writeKeys(
        context: Context,
        keys: List<String>,
    ) {
        val store = EntryPointAccessors
            .fromApplication(context.applicationContext, AiEntryPoint::class.java)
            .secretStore()
        for (index in 1..MAX_KEYS) {
            val key = keys.getOrNull(index - 1)?.trim().orEmpty()
            if (key.isBlank()) {
                store.delete("$KEY_PREFIX$index")
            } else {
                store.put("$KEY_PREFIX$index", key.toByteArray(Charsets.UTF_8))
            }
        }
        store.delete(LEGACY_KEY)
    }

    private fun hash(key: String): String = "exhausted_${key.hashCode()}"

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
