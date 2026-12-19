package com.equilux.app.profile

import android.content.Context
import android.net.Uri
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

object ProfilePhotoStore {
    const val PREFS = "equilux_profile_photo"
    private const val KEY_PATH = "photo_path"
    private const val KEY_GOOGLE_URL = "google_photo_url"

    fun photoPath(context: Context): String? = prefs(context).getString(KEY_PATH, null)?.takeIf { File(it).exists() }

    fun googlePhotoUrl(context: Context): String? =
        prefs(context).getString(KEY_GOOGLE_URL, null)?.takeIf { it.startsWith("https://") }

    fun saveGooglePhotoUrl(
        context: Context,
        url: String,
    ) {
        prefs(context).edit { putString(KEY_GOOGLE_URL, url) }
    }

    suspend fun downloadGooglePhoto(
        context: Context,
        url: String,
    ): Boolean =
        withContext(Dispatchers.IO) {
            val uri = runCatching { URI(url) }.getOrNull() ?: return@withContext false
            val host = uri.host?.lowercase().orEmpty()
            val trustedHost = host == "googleusercontent.com" || host.endsWith(".googleusercontent.com") ||
                host == "google.com" || host.endsWith(".google.com")
            if (uri.scheme?.lowercase() != "https" || !trustedHost) return@withContext false
            runCatching {
                val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    instanceFollowRedirects = true
                }
                try {
                    if (connection.responseCode !in 200..299) return@runCatching false
                    val bytes = connection.inputStream.use { it.readBytes() }
                    if (bytes.isEmpty() || bytes.size > MAX_PHOTO_BYTES) return@runCatching false
                    val file = photoFile(context)
                    file.writeBytes(bytes)
                    prefs(context).edit { putString(KEY_PATH, file.absolutePath) }
                    true
                } finally {
                    connection.disconnect()
                }
            }.getOrDefault(false)
        }

    suspend fun copyFromUri(
        context: Context,
        uri: Uri,
    ): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: return@runCatching false
                if (bytes.isEmpty() || bytes.size > MAX_PHOTO_BYTES) return@runCatching false
                val file = photoFile(context)
                file.writeBytes(bytes)
                prefs(context).edit { putString(KEY_PATH, file.absolutePath) }
                true
            }.getOrDefault(false)
        }

    fun remove(context: Context) {
        runCatching { photoFile(context).delete() }
        prefs(context).edit { remove(KEY_PATH) }
    }

    private fun photoFile(context: Context): File = File(context.applicationContext.filesDir, "profile_photo.img")

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private const val MAX_PHOTO_BYTES = 8_000_000
}
