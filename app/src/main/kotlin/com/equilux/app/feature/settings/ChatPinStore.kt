@file:Suppress("ReturnCount")

package com.equilux.app.feature.settings

import android.content.Context
import android.util.Base64
import androidx.core.content.edit
import java.security.MessageDigest
import java.security.SecureRandom

object ChatPinStore {
    private const val PREFS = "equilux_chat_pin"
    private const val KEY_SALT = "salt"
    private const val KEY_HASH = "hash"
    private const val KEY_LEN = "length"

    fun hasPin(context: Context): Boolean = !prefs(context).getString(KEY_HASH, null).isNullOrBlank()

    fun pinLength(context: Context): Int = prefs(context).getInt(KEY_LEN, 4).coerceIn(4, 6)

    fun setPin(
        context: Context,
        digits: List<Int>,
    ): Boolean {
        if (digits.size !in listOf(4, 6) || digits.any { it !in 1..28 }) return false
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltText = Base64.encodeToString(salt, Base64.NO_WRAP)
        val pin = digits.joinToString(",")
        prefs(context).edit {
            putString(KEY_SALT, saltText)
            putString(KEY_HASH, hash(saltText, pin))
            putInt(KEY_LEN, digits.size)
        }
        return true
    }

    fun verify(
        context: Context,
        digits: List<Int>,
    ): Boolean {
        val p = prefs(context)
        val salt = p.getString(KEY_SALT, null) ?: return false
        val expected = p.getString(KEY_HASH, null) ?: return false
        if (digits.size != pinLength(context)) return false
        return MessageDigest.isEqual(
            hash(salt, digits.joinToString(",")).toByteArray(),
            expected.toByteArray(),
        )
    }

    fun clear(context: Context) {
        prefs(context).edit { clear() }
    }

    private fun hash(
        salt: String,
        pin: String,
    ): String =
        MessageDigest
            .getInstance("SHA-256")
            .digest((salt + ":" + pin).toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
