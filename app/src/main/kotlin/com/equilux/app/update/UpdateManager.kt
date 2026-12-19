package com.equilux.app.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.equilux.app.BuildConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import javax.inject.Inject

data class UpdateManifest(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val sha256: String,
    val sizeBytes: Long,
    val changelog: List<String>,
)

data class UpdateUiState(
    val checking: Boolean = false,
    val downloading: Boolean = false,
    val manifest: UpdateManifest? = null,
    val showDialog: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class UpdateViewModel
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : ViewModel() {
        private val prefs = context.getSharedPreferences("equilux_updates", Context.MODE_PRIVATE)
        private val _uiState = MutableStateFlow(UpdateUiState())
        val uiState: StateFlow<UpdateUiState> = _uiState.asStateFlow()
        private var lastCheckElapsed = 0L

        init {
            checkForUpdates(manual = false)
        }

        fun checkOnForeground() {
            if (SystemClock.elapsedRealtime() - lastCheckElapsed < FOREGROUND_CHECK_INTERVAL_MS) return
            checkForUpdates(manual = false)
        }

        fun checkForUpdates(manual: Boolean) {
            if (_uiState.value.checking) return
            lastCheckElapsed = SystemClock.elapsedRealtime()
            _uiState.value = _uiState.value.copy(checking = true, message = null)
            viewModelScope.launch {
                val manifest = runCatching { fetchManifest() }.getOrNull()
                if (manifest == null) {
                    _uiState.value =
                        _uiState.value.copy(checking = false, message = "Could not check for updates. Try again later.")
                    return@launch
                }
                val newer = isNewerThanInstalled(manifest)
                val reminded = prefs.getString("remind_version", "") == manifest.versionName
                val show = newer && (manual || !reminded)
                _uiState.value = _uiState.value.copy(
                    checking = false,
                    manifest = if (newer) manifest else null,
                    showDialog = show,
                    message = if (manual && !newer) "You're up to date (v${BuildConfig.VERSION_NAME})." else null,
                )
            }
        }

        fun remindLater() {
            _uiState.value.manifest?.let { prefs.edit { putString("remind_version", it.versionName) } }
            _uiState.value = _uiState.value.copy(showDialog = false)
        }

        fun dismissDialog() {
            _uiState.value = _uiState.value.copy(showDialog = false)
        }

        fun updateNow() {
            val manifest = _uiState.value.manifest ?: return
            if (_uiState.value.downloading) return
            _uiState.value = _uiState.value.copy(downloading = true, message = "Downloading update...")
            viewModelScope.launch {
                val result = runCatching { downloadAndVerify(manifest) }
                result
                    .onSuccess { file ->
                        _uiState.value =
                            _uiState.value.copy(
                                downloading = false,
                                showDialog = false,
                                message = "Update downloaded. Opening installer...",
                            )
                        installApk(file)
                    }.onFailure { error ->
                        _uiState.value =
                            _uiState.value.copy(downloading = false, message = "Update failed: ${error.message}")
                    }
            }
        }

        private suspend fun fetchManifest(): UpdateManifest =
            withContext(Dispatchers.IO) {
                val connection = (URL(MANIFEST_URL).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10000
                    readTimeout = 10000
                    setRequestProperty("Accept", "application/json")
                }
                try {
                    if (connection.responseCode !in 200..299) error("Manifest unavailable")
                    val text = connection.inputStream.bufferedReader().use { it.readText() }
                    val obj = Json.parseToJsonElement(text).jsonObject
                    val apkUrl = obj.str("apk_url")
                    if (!apkUrl.startsWith("https://")) error("Insecure update URL")
                    UpdateManifest(
                        versionCode = obj["version_code"]?.jsonPrimitive?.intOrNull ?: error("Missing version_code"),
                        versionName = obj.str("version_name").ifBlank { error("Missing version_name") },
                        apkUrl = apkUrl,
                        sha256 = obj.str("sha256").lowercase().ifBlank { error("Missing sha256") },
                        sizeBytes = obj["size_bytes"]?.jsonPrimitive?.longOrNull ?: 0L,
                        changelog = obj["changelog"]
                            ?.jsonArray
                            ?.mapNotNull {
                                it.jsonPrimitive.contentOrNull
                            }.orEmpty(),
                    )
                } finally {
                    connection.disconnect()
                }
            }

        private suspend fun downloadAndVerify(manifest: UpdateManifest): File =
            withContext(Dispatchers.IO) {
                val dir = File(context.filesDir, "updates").apply { mkdirs() }
                dir.listFiles()?.filter { it.extension.equals("apk", true) }?.forEach { it.delete() }
                val file = File(dir, "equilux-${manifest.versionName}.apk")
                val connection = (URL(manifest.apkUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15000
                    readTimeout = 60000
                }
                try {
                    if (connection.responseCode !in 200..299) error("Download unavailable")
                    connection.inputStream.use { input -> file.outputStream().use { output -> input.copyTo(output) } }
                } finally {
                    connection.disconnect()
                }
                if (manifest.sizeBytes > 0 && file.length() != manifest.sizeBytes) error("Size mismatch")
                val digest = MessageDigest
                    .getInstance("SHA-256")
                    .digest(file.readBytes())
                    .joinToString("") { "%02x".format(it) }
                if (!digest.equals(manifest.sha256, ignoreCase = true)) {
                    file.delete()
                    error("Checksum mismatch")
                }
                val info = context.packageManager.getPackageArchiveInfo(file.absolutePath, 0)
                    ?: run {
                        file.delete()
                        error("Downloaded file is not a valid APK")
                    }
                val code = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode.toInt() else info.versionCode
                if (code != manifest.versionCode || info.versionName != manifest.versionName) {
                    file.delete()
                    error(
                        "Downloaded APK is v${info.versionName} ($code), " +
                            "expected v${manifest.versionName} (${manifest.versionCode})",
                    )
                }
                file
            }

        private fun installApk(file: File) {
            if (!context.packageManager.canRequestPackageInstalls()) {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
                            .setData("package:${context.packageName}".toUri())
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
                _uiState.value = _uiState.value.copy(message = "Allow installs from Equilux, then tap Update again.")
                return
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", file)
            val intent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
        }

        private fun isNewerThanInstalled(manifest: UpdateManifest): Boolean {
            if (manifest.versionCode != BuildConfig.VERSION_CODE) {
                return manifest.versionCode > BuildConfig.VERSION_CODE
            }
            return compareVersions(manifest.versionName, BuildConfig.VERSION_NAME) > 0
        }

        private fun compareVersions(
            candidate: String,
            installed: String,
        ): Int {
            val left = candidate.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
            val right = installed.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
            val size = maxOf(left.size, right.size)
            for (index in 0 until size) {
                val diff = (left.getOrNull(index) ?: 0) - (right.getOrNull(index) ?: 0)
                if (diff != 0) return diff
            }
            return 0
        }

        private fun JsonObject.str(key: String): String = this[key]?.jsonPrimitive?.contentOrNull.orEmpty()

        companion object {
            const val MANIFEST_URL = "https://equilux.suhesh.com.np/api/equilux/update"
            private const val FOREGROUND_CHECK_INTERVAL_MS = 20_000L
        }
    }
