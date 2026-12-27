@file:Suppress(
    "LongMethod",
    "TooGenericExceptionCaught",
    "CyclomaticComplexMethod",
    "TooManyFunctions",
    "MagicNumber",
    "ReturnCount",
)

package com.equilux.app.feature.settings

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.view.ViewGroup
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.equilux.app.R
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.surface.eqGlassSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.KeyStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal data class ChatMessage(
    val id: String,
    val text: String,
    val ts: Long,
    val mine: Boolean = true,
    val deletedForBoth: Boolean = false,
    val editedAt: Long = 0L,
    val scheduledAt: Long = 0L,
    val sticker: Boolean = false,
    val peer: String = "",
    val remoteId: String = "",
    val mediaType: String = "",
    val mediaBase64: String = "",
    val mime: String = "",
    val durationMs: Long = 0L,
    val delivered: Boolean = false,
)

internal object ChatVault {
    private const val ALIAS = "equilux_private_chat_key"
    private const val PREFS = "equilux_private_chat"
    private const val KEY_DATA = "vault"

    fun load(context: Context): List<ChatMessage> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_DATA, null) ?: return emptyList()
        return runCatching {
            val list = JSONArray(decrypt(raw))
            val out = mutableListOf<ChatMessage>()
            for (i in 0 until list.length()) {
                val o = list.getJSONObject(i)
                out += ChatMessage(
                    id = o.getString("id"),
                    text = o.optString("text"),
                    ts = o.optLong("ts"),
                    mine = o.optBoolean("mine", true),
                    deletedForBoth = o.optBoolean("deletedForBoth", false),
                    editedAt = o.optLong("editedAt", 0L),
                    scheduledAt = o.optLong("scheduledAt", 0L),
                    sticker = o.optBoolean("sticker", false),
                    peer = o.optString("peer", ""),
                    remoteId = o.optString("remoteId", ""),
                    mediaType = o.optString("mediaType", ""),
                    mediaBase64 = o.optString("mediaBase64", ""),
                    mime = o.optString("mime", ""),
                    durationMs = o.optLong("durationMs", 0L),
                    delivered = o.optBoolean("delivered", false),
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    fun save(
        context: Context,
        messages: List<ChatMessage>,
    ) {
        val array = JSONArray()
        messages.forEach { m ->
            array.put(
                JSONObject()
                    .put("id", m.id)
                    .put("text", m.text)
                    .put("ts", m.ts)
                    .put("mine", m.mine)
                    .put("deletedForBoth", m.deletedForBoth)
                    .put("editedAt", m.editedAt)
                    .put("scheduledAt", m.scheduledAt)
                    .put("sticker", m.sticker)
                    .put("peer", m.peer)
                    .put("remoteId", m.remoteId)
                    .put("mediaType", m.mediaType)
                    .put("mediaBase64", m.mediaBase64)
                    .put("mime", m.mime)
                    .put("durationMs", m.durationMs)
                    .put("delivered", m.delivered),
            )
        }
        runCatching {
            context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit {
                putString(KEY_DATA, encrypt(array.toString()))
            }
        }
    }

    fun clear(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { clear() }
    }

    private fun key(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec
                .Builder(
                    ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build(),
        )
        return generator.generateKey()
    }

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String {
        val bytes = Base64.decode(encoded, Base64.NO_WRAP)
        val iv = bytes.copyOfRange(0, 12)
        val payload = bytes.copyOfRange(12, bytes.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(payload), Charsets.UTF_8)
    }
}

private object ChatMedia {
    fun encodeImage(
        context: Context,
        uri: Uri,
    ): String? {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        val scale = minOf(1f, 1024f / maxOf(bitmap.width, bitmap.height))
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true,
            )
        } else {
            bitmap
        }
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
        if (scaled !== bitmap) scaled.recycle()
        bitmap.recycle()
        val data = out.toByteArray()
        return if (data.size > 850_000) null else Base64.encodeToString(data, Base64.NO_WRAP)
    }

    fun encodeVideo(
        context: Context,
        uri: Uri,
        maxBytes: Int = 3_000_000,
    ): String? {
        val bytes = context.contentResolver.openInputStream(uri)?.use {
            val all = it.readBytes()
            if (all.size > maxBytes) return null
            all
        } ?: return null
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun newRecording(context: Context): Pair<MediaRecorder, File>? =
        runCatching {
            val file = File(context.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
            val recorder = MediaRecorder(context)
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioEncodingBitRate(48_000)
            recorder.setAudioSamplingRate(22_050)
            recorder.setOutputFile(file.absolutePath)
            recorder.prepare()
            recorder.start()
            recorder to file
        }.getOrNull()
}

private fun chatIcon(
    name: String,
    pathData: String,
): ImageVector =
    ImageVector
        .Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .apply {
            addPath(
                pathData = PathParser().parsePathString(pathData).toNodes(),
                fill = SolidColor(Color.Black),
            )
        }.build()

@Suppress("MaxLineLength")
private object ChatIcons {
    val Send: ImageVector by lazy { chatIcon("Send", "M2.01 21L23 12 2.01 3 2 10l15 2-15 2z") }
    val Photo: ImageVector by lazy {
        chatIcon(
            "Photo",
            "M21 19V5c0-1.1-.9-2-2-2H5c-1.1 0-2 .9-2 2v14c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2zM8.5 13.5l2.5 3.01L14.5 12l4.5 6H5l3.5-4.5z",
        )
    }
    val Video: ImageVector by lazy {
        chatIcon(
            "Video",
            "M17 10.5V7c0-.55-.45-1-1-1H4c-.55 0-1 .45-1 1v10c0 .55.45 1 1 1h12c.55 0 1-.45 1-1v-3.5l4 4v-11l-4 4z",
        )
    }
    val Mic: ImageVector by lazy {
        chatIcon(
            "Mic",
            "M12 14c1.66 0 2.99-1.34 2.99-3L15 5c0-1.66-1.34-3-3-3S9 3.34 9 5v6c0 1.66 1.34 3 3 3zm5.3-3c0 3-2.54 5.1-5.3 5.1S6.7 14 6.7 11H5c0 3.41 2.72 6.23 6 6.72V21h2v-3.28c3.28-.49 6-3.31 6-6.72h-1.7z",
        )
    }
    val Smile: ImageVector by lazy {
        chatIcon(
            "Smile",
            "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 18c-4.41 0-8-3.59-8-8s3.59-8 8-8 8 3.59 8 8-3.59 8-8 8zm3.5-9c.83 0 1.5-.67 1.5-1.5S16.33 8 15.5 8 14 8.67 14 9.5s.67 1.5 1.5 1.5zm-7 0c.83 0 1.5-.67 1.5-1.5S9.33 8 8.5 8 7 8.67 7 9.5 7.67 11 8.5 11zm3.5 6.5c2.33 0 4.31-1.46 5.11-3.5H6.89c.8 2.04 2.78 3.5 5.11 3.5z",
        )
    }
    val Play: ImageVector by lazy { chatIcon("Play", "M8 5v14l11-7z") }
    val Pause: ImageVector by lazy { chatIcon("Pause", "M6 19h4V5H6v14zm8-14v14h4V5h-4z") }
    val Stop: ImageVector by lazy { chatIcon("Stop", "M6 6h12v12H6z") }
    val Check: ImageVector by lazy { chatIcon("Check", "M9 16.17L4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z") }
    val DoubleCheck: ImageVector by lazy {
        chatIcon(
            "DoubleCheck",
            "M18 7l-1.41-1.41-6.34 6.34 1.41 1.41L18 7zm4.24-1.41L11.66 16.17 7.48 12l-1.41 1.41L11.66 19l12-12-1.42-1.41zM.41 13.41L6 19l1.41-1.41L1.83 12 .41 13.41z",
        )
    }
    val Attach: ImageVector by lazy {
        chatIcon(
            "Attach",
            "M16.5 6v11.5c0 2.21-1.79 4-4 4s-4-1.79-4-4V5c0-1.38 1.12-2.5 2.5-2.5s2.5 1.12 2.5 2.5v10.5c0 .55-.45 1-1 1s-1-.45-1-1V6H10v9.5c0 1.38 1.12 2.5 2.5 2.5s2.5-1.12 2.5-2.5V5c0-2.21-1.79-4-4-4S7 2.79 7 5v12.5c0 3.04 2.46 5.5 5.5 5.5s5.5-2.46 5.5-5.5V6h-1.5z",
        )
    }
}

private val emojiStickers = listOf(
    intArrayOf(0x1F600),
    intArrayOf(0x1F602),
    intArrayOf(0x1F970),
    intArrayOf(0x1F60E),
    intArrayOf(0x1F914),
    intArrayOf(0x1F634),
    intArrayOf(0x2764, 0xFE0F),
    intArrayOf(0x1F525),
    intArrayOf(0x2728),
    intArrayOf(0x1F44D),
    intArrayOf(0x1F389),
    intArrayOf(0x1F319),
    intArrayOf(0x2615),
    intArrayOf(0x1F340),
    intArrayOf(0x1F3CB, 0xFE0F),
    intArrayOf(0x1F680),
).map { cps -> cps.joinToString("") { String(Character.toChars(it)) } }

@Composable
fun PrivateChatDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = LocalEqColors.current
    val listState = rememberLazyListState()
    var messages by remember { mutableStateOf<List<ChatMessage>>(ChatVault.load(context)) }
    var input by rememberSaveable { mutableStateOf("") }
    var selectedId by rememberSaveable { mutableStateOf("") }
    var editId by rememberSaveable { mutableStateOf("") }
    var editText by rememberSaveable { mutableStateOf("") }
    var scheduleText by rememberSaveable { mutableStateOf("") }
    var scheduleOpen by rememberSaveable { mutableStateOf(false) }
    var emojiOpen by rememberSaveable { mutableStateOf(false) }
    var emojiTab by rememberSaveable { mutableStateOf("Emoji") }
    var attachOpen by rememberSaveable { mutableStateOf(false) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var notice by rememberSaveable { mutableStateOf("") }
    var peer by rememberSaveable { mutableStateOf(ChatLockStore.peerEmail(context)) }
    var alias by rememberSaveable { mutableStateOf(ChatLockStore.aliasFor(context, ChatLockStore.peerEmail(context))) }
    var requestState by rememberSaveable {
        mutableStateOf(ChatLockStore.requestState(context, ChatLockStore.peerEmail(context)))
    }
    var incomingRequests by remember { mutableStateOf(ChatLockStore.incomingRequests(context)) }
    var showContact by rememberSaveable {
        mutableStateOf(
            ChatLockStore.peerEmail(context).isBlank() ||
                ChatLockStore.aliasFor(context, ChatLockStore.peerEmail(context)).isBlank(),
        )
    }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recFile by remember { mutableStateOf<File?>(null) }
    var recStarted by remember { mutableStateOf(0L) }
    var recording by remember { mutableStateOf(false) }

    fun updateRemoteId(
        localId: String,
        remoteId: String,
    ) {
        val current = ChatVault.load(context).map { if (it.id == localId) it.copy(remoteId = remoteId) else it }
        ChatVault.save(context, current)
        messages = current
    }

    fun persistLocal(next: List<ChatMessage>) {
        messages = next
        ChatVault.save(context, next)
    }

    fun refreshRequests() {
        requestState = ChatLockStore.requestState(context, peer)
        incomingRequests = ChatLockStore.incomingRequests(context)
    }

    fun sendChatRequest() {
        if (!peer.contains("@")) {
            notice = "Enter a valid account email."
            return
        }
        scope.launch {
            val ok = ChatSync.sendRequest(context, peer)
            refreshRequests()
            notice = if (ok) {
                "Chat request sent. Waiting for acceptance."
            } else {
                "Request failed. Check connection or sign in again."
            }
        }
    }

    fun respondToRequest(
        email: String,
        accept: Boolean,
    ) {
        scope.launch {
            val ok = ChatSync.respondRequest(context, email, accept)
            if (ok) {
                if (accept) {
                    ChatLockStore.setPeerEmail(context, email)
                    peer = email
                    alias = ChatLockStore.aliasFor(context, email)
                    notice = "Chat request accepted."
                } else {
                    notice = "Chat request rejected."
                }
            } else {
                notice = "Could not update request. Try again."
            }
            refreshRequests()
        }
    }

    fun sendMedia(
        msg: ChatMessage,
        data: String,
        mime: String,
    ) {
        if (peer.isBlank()) {
            notice = "Saved locally. Add a contact email to send encrypted."
            return
        }
        if (ChatLockStore.requestState(context, peer) != "accepted") {
            notice = "Chat request must be accepted before sending."
            showContact = true
            return
        }
        scope.launch {
            val remoteId = ChatSync.sendMessage(
                context = context,
                peerEmail = msg.peer,
                text = msg.text,
                sticker = false,
                scheduledAt = 0L,
                mediaType = msg.mediaType,
                mediaBase64 = data,
                mime = mime,
                durationMs = msg.durationMs,
            )
            if (remoteId != null) {
                updateRemoteId(msg.id, remoteId)
                notice = "Encrypted and sent."
            } else {
                notice = "Saved locally. Send failed. Check connection or sign in again."
            }
        }
    }

    fun finishVoice() {
        val activeRecorder = recorder
        val file = recFile
        val started = recStarted
        recorder = null
        recFile = null
        recording = false
        if (activeRecorder == null || file == null) return
        runCatching { activeRecorder.stop() }
        runCatching { activeRecorder.release() }
        val data = runCatching { Base64.encodeToString(file.readBytes(), Base64.NO_WRAP) }.getOrNull()
        runCatching { file.delete() }
        if (data.isNullOrBlank()) {
            notice = "Could not save voice note."
            return
        }
        val duration = (System.currentTimeMillis() - started).coerceIn(300L, 60_000L)
        val msg = ChatMessage(
            id = java.util.UUID
                .randomUUID()
                .toString(),
            text = "",
            ts = System.currentTimeMillis(),
            peer = peer,
            mediaType = "voice",
            mediaBase64 = data,
            mime = "audio/mp4",
            durationMs = duration,
        )
        val next = ChatVault.load(context) + msg
        messages = next
        ChatVault.save(context, next)
        ChatLockStore.touch(context)
        sendMedia(msg, data, "audio/mp4")
    }

    fun startVoice() {
        val created = ChatMedia.newRecording(context)
        if (created == null) {
            notice = "Could not start recording."
            return
        }
        recorder = created.first
        recFile = created.second
        recStarted = System.currentTimeMillis()
        recording = true
        ChatLockStore.touch(context)
        notice = "Recording voice note (max 60s)."
    }

    fun toggleVoice() {
        if (recording) {
            finishVoice()
        } else if (
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            startVoice()
        } else {
            notice = "Microphone permission is needed for voice notes."
        }
    }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startVoice() else notice = "Microphone permission is required for voice notes."
    }

    fun requestVoice() {
        if (recording) {
            finishVoice()
        } else if (
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            startVoice()
        } else {
            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val imageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val data = withContext(Dispatchers.IO) { ChatMedia.encodeImage(context, uri) }
                if (data == null) {
                    notice = "Could not prepare image."
                    return@launch
                }
                val msg = ChatMessage(
                    id = java.util.UUID
                        .randomUUID()
                        .toString(),
                    text = "",
                    ts = System.currentTimeMillis(),
                    peer = peer,
                    mediaType = "image",
                    mediaBase64 = data,
                    mime = "image/jpeg",
                )
                val next = ChatVault.load(context) + msg
                messages = next
                ChatVault.save(context, next)
                ChatLockStore.touch(context)
                sendMedia(msg, data, "image/jpeg")
            }
        }
    }
    val videoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val data = withContext(Dispatchers.IO) { ChatMedia.encodeVideo(context, uri) }
                if (data == null) {
                    notice = "Video is larger than 3 MB; choose a shorter clip."
                    return@launch
                }
                val msg = ChatMessage(
                    id = java.util.UUID
                        .randomUUID()
                        .toString(),
                    text = "",
                    ts = System.currentTimeMillis(),
                    peer = peer,
                    mediaType = "video",
                    mediaBase64 = data,
                    mime = "video/mp4",
                )
                val next = ChatVault.load(context) + msg
                messages = next
                ChatVault.save(context, next)
                ChatLockStore.touch(context)
                sendMedia(msg, data, "video/mp4")
            }
        }
    }

    fun sendSticker(sticker: String) {
        val msg = ChatMessage(
            id = java.util.UUID
                .randomUUID()
                .toString(),
            text = sticker,
            ts = System.currentTimeMillis(),
            sticker = true,
            peer = peer,
        )
        persistLocal(messages + msg)
        ChatLockStore.touch(context)
        notice = if (peer.isBlank()) "Saved locally. Add a contact email to send encrypted." else ""
        if (peer.isNotBlank() && ChatLockStore.requestState(context, peer) != "accepted") {
            notice = "Chat request must be accepted before sending."
            showContact = true
        } else if (peer.isNotBlank()) {
            scope.launch {
                val remoteId = ChatSync.sendMessage(context, peer, sticker, true, 0L)
                if (remoteId != null) {
                    updateRemoteId(msg.id, remoteId)
                } else {
                    notice = "Saved locally. Send failed. Check connection or sign in again."
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        ChatSyncWorker.syncNow(context)
        runCatching { ChatSync.syncRequests(context) }
        refreshRequests()
        if (ChatSync.lastError.isNotBlank()) notice = "Could not sync. Open chat again to retry."
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            val stored = ChatVault.load(context)
            if (stored != messages) messages = stored
            if (!ChatLockStore.isUnlocked(context)) {
                onDismiss()
                break
            }
        }
    }
    LaunchedEffect(recording) {
        if (recording) {
            while (recording && System.currentTimeMillis() - recStarted < 60_000L) delay(250)
            if (recording) finishVoice()
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            runCatching { recorder?.stop() }
            runCatching { recorder?.release() }
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            val now = System.currentTimeMillis()
            val loaded = ChatVault.load(context)
            var changed = false
            val updated = loaded.map { m ->
                if (m.scheduledAt > 0 && m.scheduledAt <= now) {
                    changed = true
                    if (m.peer.isNotBlank() && m.remoteId.isBlank()) {
                        scope.launch {
                            val remoteId = ChatSync.sendMessage(
                                context = context,
                                peerEmail = m.peer,
                                text = m.text,
                                sticker = m.sticker,
                                scheduledAt = 0L,
                                mediaType = m.mediaType,
                                mediaBase64 = m.mediaBase64,
                                mime = m.mime,
                                durationMs = m.durationMs,
                            )
                            if (remoteId != null) updateRemoteId(m.id, remoteId)
                        }
                    }
                    m.copy(ts = m.scheduledAt, scheduledAt = 0L)
                } else {
                    m
                }
            }
            if (changed) {
                messages = updated
                ChatVault.save(context, updated)
            }
            delay(1000)
        }
    }
    val visible = messages.filter {
        it.scheduledAt == 0L && (query.isBlank() || it.text.contains(query, ignoreCase = true))
    }
    LaunchedEffect(visible.size) {
        if (visible.isNotEmpty()) runCatching { listState.animateScrollToItem(visible.lastIndex + 3) }
    }

    val focusManager = LocalFocusManager.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
            Box(modifier = Modifier.fillMaxSize().background(colors.background)) {
                ChatWallpaper(Modifier.matchParentSize())
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .imePadding(),
                ) {
                    ChatHeader(
                        displayName = alias.ifBlank { if (peer.isBlank()) "New chat" else "Chat" },
                        connected = peer.isNotBlank(),
                        searchOpen = searchOpen,
                        onBack = onDismiss,
                        onSearch = {
                            searchOpen = !searchOpen
                            if (!searchOpen) query = ""
                            showContact = false
                        },
                        onEdit = {
                            showContact = !showContact
                            searchOpen = false
                        },
                    )
                    if (searchOpen) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it.take(100) },
                            placeholder = { Text("Search") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .testTag("chat_search"),
                            singleLine = true,
                            shape = RoundedCornerShape(24.dp),
                        )
                    }
                    if (showContact || peer.isBlank()) {
                        ContactPanel(
                            peer = peer,
                            alias = alias,
                            requestState = requestState,
                            onPeer = { value ->
                                peer = value.trim().lowercase().take(320)
                                alias = ChatLockStore.aliasFor(context, peer)
                                requestState = ChatLockStore.requestState(context, peer)
                            },
                            onAlias = { alias = it.take(40) },
                            onSave = {
                                if (!peer.contains("@")) {
                                    notice = "Enter a valid account email."
                                } else {
                                    ChatLockStore.setPeerEmail(context, peer)
                                    ChatLockStore.setAlias(context, peer, alias)
                                    refreshRequests()
                                    showContact = requestState != "accepted"
                                    notice =
                                        if (requestState ==
                                            "accepted"
                                        ) {
                                            "Contact saved on this device."
                                        } else {
                                            "Contact saved. Send a chat request to start."
                                        }
                                }
                            },
                            onSendRequest = { sendChatRequest() },
                            onAccept = { respondToRequest(peer, true) },
                            onReject = { respondToRequest(peer, false) },
                        )
                    }
                    if (notice.isNotBlank()) {
                        Text(
                            text = notice,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.ink.copy(alpha = 0.78f),
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 2.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.chip.copy(alpha = 0.86f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("chat_notice"),
                        )
                    }
                    if (incomingRequests.isNotEmpty()) {
                        IncomingRequestsCard(
                            requests = incomingRequests,
                            onAccept = { email -> respondToRequest(email, true) },
                            onReject = { email -> respondToRequest(email, false) },
                        )
                    }
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f).fillMaxWidth().testTag("chat_screen"),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        var lastDate = ""
                        visible.forEachIndexed { index, message ->
                            val dateLabel = SimpleDateFormat(
                                "MMMM d, yyyy",
                                Locale.getDefault(),
                            ).format(Date(message.ts))
                            if (dateLabel != lastDate) {
                                lastDate = dateLabel
                                item(key = "date_${message.ts}_$index") { DatePill(dateLabel) }
                            }
                            item(key = message.id) {
                                MessageRow(
                                    message = message,
                                    selected = selectedId == message.id,
                                    onSelect = { selectedId = if (selectedId == message.id) "" else message.id },
                                    onEdit = {
                                        if (System.currentTimeMillis() - message.ts > 15 * 60 * 1000L) {
                                            notice = "Edit window closed (15 minutes)."
                                        } else {
                                            editId = message.id
                                            editText = message.text
                                            notice = ""
                                        }
                                    },
                                    onDeleteMe = {
                                        persistLocal(messages.filterNot { it.id == message.id })
                                        selectedId = ""
                                    },
                                    onDeleteBoth = {
                                        if (message.remoteId.isNotBlank()) {
                                            scope.launch { ChatSync.deleteRemote(context, message.remoteId) }
                                        }
                                        persistLocal(
                                            messages.map {
                                                if (it.id == message.id) {
                                                    it.copy(deletedForBoth = true, text = "", editedAt = 0L)
                                                } else {
                                                    it
                                                }
                                            },
                                        )
                                        selectedId = ""
                                    },
                                )
                            }
                        }
                    }
                    if (editId.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = editText,
                                onValueChange = { editText = it.take(500) },
                                modifier = Modifier.weight(1f).testTag("chat_edit_field"),
                                singleLine = true,
                                shape = RoundedCornerShape(18.dp),
                            )
                            PillChip(
                                text = stringResource(R.string.chat_save_edit),
                                selected = true,
                                onClick = {
                                    val editedText = editText.trim()
                                    val target = messages.firstOrNull { it.id == editId }
                                    persistLocal(
                                        messages.map {
                                            if (it.id == editId) {
                                                it.copy(text = editedText, editedAt = System.currentTimeMillis())
                                            } else {
                                                it
                                            }
                                        },
                                    )
                                    if (target != null && target.remoteId.isNotBlank()) {
                                        scope.launch {
                                            ChatSync.updateRemoteMessage(
                                                context,
                                                target.remoteId,
                                                editedText,
                                                target.sticker,
                                            )
                                        }
                                    }
                                    editId = ""
                                    editText = ""
                                },
                                modifier = Modifier.testTag("chat_save_edit"),
                            )
                        }
                    }
                    if (scheduleOpen) {
                        OutlinedTextField(
                            value = scheduleText,
                            onValueChange = { scheduleText = it.filter(Char::isDigit).take(3) },
                            placeholder = { Text(stringResource(R.string.chat_schedule_min)) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                .testTag("chat_schedule_minutes"),
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                        )
                    }
                    if (attachOpen) {
                        AttachMenu(
                            onPhoto = {
                                attachOpen = false
                                imageLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            onVideo = {
                                attachOpen = false
                                videoLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
                                )
                            },
                            onVoice = {
                                attachOpen = false
                                focusManager.clearFocus()
                                requestVoice()
                            },
                            onSchedule = {
                                attachOpen = false
                                scheduleOpen = !scheduleOpen
                            },
                        )
                    }
                    TelegramComposer(
                        input = input,
                        emojiOpen = emojiOpen,
                        recording = recording,
                        onInput = { input = it.take(2000) },
                        onPhoto = {
                            focusManager.clearFocus()
                            imageLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        onSmile = {
                            emojiOpen = !emojiOpen
                            attachOpen = false
                            if (emojiOpen) focusManager.clearFocus()
                        },
                        onAttach = {
                            attachOpen = !attachOpen
                            if (attachOpen) focusManager.clearFocus()
                        },
                        onMic = {
                            focusManager.clearFocus()
                            ChatLockStore.touch(context)
                            requestVoice()
                        },
                        onSend = {
                            if (peer.isNotBlank() && ChatLockStore.requestState(context, peer) != "accepted") {
                                notice = "Send a chat request first; chat unlocks after it is accepted."
                                showContact = true
                            } else {
                                val minutes = if (scheduleOpen) scheduleText.toIntOrNull()?.coerceIn(1, 1440) else null
                                val now = System.currentTimeMillis()
                                val textToSend = input.trim()
                                val message = ChatMessage(
                                    id = java.util.UUID
                                        .randomUUID()
                                        .toString(),
                                    text = textToSend,
                                    ts = if (minutes != null) 0L else now,
                                    scheduledAt = if (minutes != null) now + minutes * 60_000L else 0L,
                                    peer = peer,
                                )
                                persistLocal(messages + message)
                                input = ""
                                scheduleText = ""
                                scheduleOpen = false
                                emojiOpen = false
                                ChatLockStore.touch(context)
                                notice = if (minutes != null) "Message scheduled in $minutes min." else ""
                                if (peer.isNotBlank() && minutes == null) {
                                    scope.launch {
                                        val remoteId = ChatSync.sendMessage(context, peer, textToSend, false, 0L)
                                        if (remoteId != null) {
                                            updateRemoteId(message.id, remoteId)
                                            notice = "Encrypted and sent."
                                        } else {
                                            notice = "Saved locally. Send failed. Check connection or sign in again."
                                        }
                                    }
                                }
                            }
                        },
                    )
                    if (emojiOpen) {
                        EmojiPanel(
                            tab = emojiTab,
                            onTab = { emojiTab = it },
                            onEmoji = { sticker -> sendSticker(sticker) },
                            onPhoto = {
                                focusManager.clearFocus()
                                imageLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            onVideo = {
                                focusManager.clearFocus()
                                videoLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
                                )
                            },
                            onClose = { emojiOpen = false },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatHeader(
    displayName: String,
    connected: Boolean,
    searchOpen: Boolean,
    onBack: () -> Unit,
    onSearch: () -> Unit,
    onEdit: () -> Unit,
) {
    val colors = LocalEqColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp).testTag("chat_top_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .eqGlassSurface(shape = CircleShape, elevated = true)
                .clip(CircleShape)
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                EqIcons.ArrowBack,
                contentDescription = stringResource(R.string.chat_back),
                tint = colors.ink,
                modifier = Modifier.size(22.dp),
            )
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .eqGlassSurface(shape = RoundedCornerShape(28.dp), elevated = true)
                .clip(RoundedCornerShape(28.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier.size(38.dp).clip(CircleShape).background(colors.accentContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    displayName.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.ink,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("chat_title"),
                )
                Text(
                    text = if (connected) "end-to-end encrypted" else "add a contact email",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(
            modifier = Modifier
                .eqGlassSurface(shape = RoundedCornerShape(28.dp), elevated = true)
                .clip(RoundedCornerShape(28.dp))
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onSearch, modifier = Modifier.testTag("chat_search_toggle")) {
                Icon(
                    EqIcons.Search,
                    contentDescription = "Search",
                    tint = if (searchOpen) colors.accent else colors.ink,
                    modifier = Modifier.size(21.dp),
                )
            }
            IconButton(onClick = onEdit, modifier = Modifier.testTag("chat_contact_toggle")) {
                Icon(
                    EqIcons.Edit,
                    contentDescription = "Edit contact",
                    tint = colors.ink,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
    }
}

@Composable
private fun ChatWallpaper(modifier: Modifier = Modifier) {
    val colors = LocalEqColors.current
    Canvas(modifier = modifier) {
        val stroke = colors.ink.copy(alpha = if (colors.isDark) 0.055f else 0.04f)
        val w = size.width
        val h = size.height
        val step = w / 6.5f
        var row = 0
        var y = step * 0.35f
        while (y < h) {
            var col = 0
            var x = step * 0.35f
            while (x < w) {
                val kind = (row * 7 + col * 3) % 6
                when (kind) {
                    0 -> {
                        drawCircle(stroke, radius = step * 0.16f, center = Offset(x, y), style = Stroke(2.2f))
                    }

                    1 -> {
                        drawLine(stroke, Offset(x - step * 0.16f, y), Offset(x + step * 0.16f, y), 2.2f)
                        drawLine(stroke, Offset(x, y - step * 0.16f), Offset(x, y + step * 0.16f), 2.2f)
                    }

                    2 -> {
                        drawLine(
                            stroke,
                            Offset(x - step * 0.16f, y + step * 0.1f),
                            Offset(
                                x + step * 0.16f,
                                y - step * 0.1f,
                            ),
                            2.2f,
                        )
                        drawLine(
                            stroke,
                            Offset(x + step * 0.16f, y + step * 0.1f),
                            Offset(
                                x - step * 0.16f,
                                y - step * 0.1f,
                            ),
                            2.2f,
                        )
                    }

                    3 -> {
                        drawArc(
                            stroke,
                            190f,
                            160f,
                            false,
                            Offset(x - step * 0.2f, y - step * 0.14f),
                            Size(
                                step * 0.4f,
                                step * 0.32f,
                            ),
                            style = Stroke(2.2f),
                        )
                    }

                    4 -> {
                        drawRoundRect(
                            stroke,
                            Offset(x - step * 0.18f, y - step * 0.12f),
                            Size(
                                step * 0.36f,
                                step * 0.24f,
                            ),
                            CornerRadius(step * 0.06f),
                            style = Stroke(2.2f),
                        )
                    }

                    else -> {
                        drawLine(
                            stroke,
                            Offset(x - step * 0.18f, y - step * 0.1f),
                            Offset(
                                x + step * 0.18f,
                                y - step * 0.1f,
                            ),
                            2.2f,
                        )
                        drawLine(
                            stroke,
                            Offset(x - step * 0.18f, y + step * 0.02f),
                            Offset(
                                x + step * 0.08f,
                                y + step * 0.02f,
                            ),
                            2.2f,
                        )
                        drawLine(
                            stroke,
                            Offset(x - step * 0.18f, y + step * 0.14f),
                            Offset(
                                x + step * 0.14f,
                                y + step * 0.14f,
                            ),
                            2.2f,
                        )
                    }
                }
                x += step
                col++
            }
            y += step * 0.82f
            row++
        }
    }
}

@Composable
private fun DatePill(label: String) {
    val colors = LocalEqColors.current
    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.ink.copy(alpha = 0.9f),
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(colors.chip.copy(alpha = 0.86f))
                .padding(horizontal = 12.dp, vertical = 5.dp)
                .testTag("chat_date_pill"),
        )
    }
}

@Composable
private fun TelegramComposer(
    input: String,
    emojiOpen: Boolean,
    recording: Boolean,
    onInput: (String) -> Unit,
    onPhoto: () -> Unit,
    onSmile: () -> Unit,
    onAttach: () -> Unit,
    onMic: () -> Unit,
    onSend: () -> Unit,
) {
    val colors = LocalEqColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .eqGlassSurface(shape = RoundedCornerShape(28.dp), elevated = true)
            .clip(RoundedCornerShape(28.dp))
            .padding(horizontal = 4.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        IconButton(onClick = onSmile, modifier = Modifier.size(42.dp).testTag("chat_stickers_toggle")) {
            Icon(
                ChatIcons.Smile,
                contentDescription = "Emoji and stickers",
                tint = if (emojiOpen) colors.accent else colors.secondaryText,
                modifier = Modifier.size(24.dp),
            )
        }
        IconButton(onClick = onPhoto, modifier = Modifier.size(40.dp).testTag("chat_attach_photo")) {
            Icon(
                ChatIcons.Photo,
                contentDescription = "Photo gallery",
                tint = colors.secondaryText,
                modifier = Modifier.size(22.dp),
            )
        }
        BasicTextField(
            value = input,
            onValueChange = onInput,
            textStyle = TextStyle(color = colors.ink, fontSize = 16.sp),
            cursorBrush = SolidColor(colors.accent),
            modifier = Modifier.weight(1f).padding(horizontal = 4.dp).testTag("chat_input"),
            maxLines = 4,
            decorationBox = { inner ->
                Box(modifier = Modifier.padding(vertical = 8.dp)) {
                    if (input.isEmpty()) {
                        Text(
                            text = "Message",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.secondaryText,
                        )
                    }
                    inner()
                }
            },
        )
        if (input.isBlank() && !recording) {
            IconButton(onClick = onAttach, modifier = Modifier.size(42.dp).testTag("chat_attach_toggle")) {
                Icon(
                    ChatIcons.Attach,
                    contentDescription = "Attach",
                    tint = colors.secondaryText,
                    modifier = Modifier.size(22.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colors.accent)
                    .clickable(onClick = onMic)
                    .testTag("chat_voice_toggle"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    ChatIcons.Mic,
                    contentDescription = "Voice note",
                    tint = colors.onAccent,
                    modifier = Modifier.size(22.dp),
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colors.accent)
                    .clickable(onClick = if (recording) onMic else onSend)
                    .testTag(if (recording) "chat_voice_toggle" else "chat_send"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (recording) ChatIcons.Stop else ChatIcons.Send,
                    contentDescription = if (recording) "Stop voice note" else stringResource(R.string.chat_send),
                    tint = colors.onAccent,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun AttachMenu(
    onPhoto: () -> Unit,
    onVideo: () -> Unit,
    onVoice: () -> Unit,
    onSchedule: () -> Unit,
) {
    val colors = LocalEqColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 2.dp)
            .eqGlassSurface(shape = RoundedCornerShape(22.dp), elevated = true)
            .clip(RoundedCornerShape(22.dp))
            .padding(vertical = 4.dp)
            .testTag("chat_attach_menu"),
    ) {
        AttachRow(ChatIcons.Photo, "Photo", onPhoto)
        AttachRow(ChatIcons.Video, "Video", onVideo)
        AttachRow(ChatIcons.Mic, "Voice note", onVoice)
        AttachRow(EqIcons.Schedule, "Schedule message", onSchedule)
    }
}

@Composable
private fun AttachRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val colors = LocalEqColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("chat_attach_${label.lowercase().replace(" ", "_")}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = label, tint = colors.accent, modifier = Modifier.size(22.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = colors.ink)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmojiPanel(
    tab: String,
    onTab: (String) -> Unit,
    onEmoji: (String) -> Unit,
    onPhoto: () -> Unit,
    onVideo: () -> Unit,
    onClose: () -> Unit,
) {
    val colors = LocalEqColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(250.dp)
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(colors.chip.copy(alpha = 0.94f))
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("chat_emoji_panel"),
    ) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            if (tab == "Emoji") {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    emojiStickers.forEach { emoji ->
                        Text(
                            emoji,
                            fontSize = 32.sp,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onEmoji(emoji) }
                                .padding(6.dp)
                                .testTag("chat_sticker_emoji"),
                        )
                    }
                }
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("heart", "star", "sparkle", "fire").forEach { sticker ->
                        PillChip(
                            text = sticker,
                            onClick = { onEmoji(sticker) },
                            modifier = Modifier.testTag("chat_sticker_$sticker"),
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf("Emoji", "Stickers").forEach { item ->
                PillChip(
                    text = item,
                    selected = tab == item,
                    onClick = { onTab(item) },
                    modifier = Modifier.padding(horizontal = 3.dp),
                )
            }
            PillChip(
                text = "Photos",
                onClick = onPhoto,
                modifier = Modifier.padding(horizontal = 3.dp).testTag("chat_pick_photo"),
            )
            PillChip(
                text = "Videos",
                onClick = onVideo,
                modifier = Modifier.padding(horizontal = 3.dp).testTag("chat_pick_video"),
            )
            PillChip(text = "Close", onClick = onClose, modifier = Modifier.padding(horizontal = 3.dp))
        }
    }
}

@Composable
private fun ContactPanel(
    peer: String,
    alias: String,
    requestState: String,
    onPeer: (String) -> Unit,
    onAlias: (String) -> Unit,
    onSave: () -> Unit,
    onSendRequest: () -> Unit,
    onAccept: () -> Unit,
    onReject: () -> Unit,
) {
    val colors = LocalEqColors.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        OutlinedTextField(
            value = peer,
            onValueChange = onPeer,
            label = { Text("Account email") },
            modifier = Modifier.fillMaxWidth().testTag("chat_peer_email"),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = alias,
                onValueChange = onAlias,
                label = { Text("Name you set (e.g. cat)") },
                modifier = Modifier.weight(1f).testTag("chat_peer_alias"),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
            )
            PillChip(
                text = "Save",
                selected = true,
                onClick = onSave,
                modifier = Modifier.testTag("chat_contact_save"),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val statusText = when (requestState) {
                "accepted" -> "Request accepted. You can chat securely."
                "pending_out" -> "Request sent. Waiting for acceptance."
                "pending_in" -> "Wants to chat with you."
                "rejected" -> "Request rejected."
                else -> "A chat request must be accepted before messaging."
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelMedium,
                color = colors.ink,
                modifier = Modifier.weight(1f).testTag("chat_request_status"),
            )
            when (requestState) {
                "pending_in" -> {
                    PillChip(
                        text = "Accept",
                        selected = true,
                        onClick = onAccept,
                        modifier = Modifier.testTag("chat_request_accept"),
                    )
                    PillChip(text = "Reject", onClick = onReject, modifier = Modifier.testTag("chat_request_reject"))
                }

                "accepted", "pending_out" -> {
                    Unit
                }

                else -> {
                    PillChip(
                        text = if (requestState == "rejected") "Send again" else "Send request",
                        selected = true,
                        onClick = onSendRequest,
                        modifier = Modifier.testTag("chat_send_request"),
                    )
                }
            }
        }
        Text(
            text = "Only this name is shown here; the account email stays hidden in the chat header.",
            style = MaterialTheme.typography.labelSmall,
            color = colors.secondaryText,
        )
    }
}

@Composable
private fun IncomingRequestsCard(
    requests: List<String>,
    onAccept: (String) -> Unit,
    onReject: (String) -> Unit,
) {
    val colors = LocalEqColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .eqGlassSurface(shape = RoundedCornerShape(20.dp), elevated = true)
            .clip(RoundedCornerShape(20.dp))
            .padding(12.dp)
            .testTag("chat_incoming_requests"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            "Chat requests",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = colors.ink,
        )
        requests.forEach { email ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    email,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.ink,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                PillChip(text = "Accept", selected = true, onClick = {
                    onAccept(email)
                }, modifier = Modifier.testTag("chat_request_accept"))
                PillChip(
                    text = "Reject",
                    onClick = { onReject(email) },
                    modifier = Modifier.testTag("chat_request_reject"),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MessageRow(
    message: ChatMessage,
    selected: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDeleteMe: () -> Unit,
    onDeleteBoth: () -> Unit,
) {
    val colors = LocalEqColors.current
    val mine = message.mine
    val emojiSticker = message.sticker && message.mediaType.isBlank() && message.text.any { it.code > 127 }
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Column(horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
            val bubbleColor = when {
                emojiSticker -> Color.Transparent
                mine -> colors.accent
                else -> colors.chip
            }
            val shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (mine) 18.dp else 4.dp,
                bottomEnd = if (mine) 4.dp else 18.dp,
            )
            Column(
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .clip(shape)
                    .background(bubbleColor)
                    .then(if (selected) Modifier.border(1.5.dp, colors.accent, shape) else Modifier)
                    .clickable(onClick = onSelect)
                    .padding(if (emojiSticker) 4.dp else 8.dp)
                    .testTag("chat_message"),
                horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
            ) {
                val metaColor = if (mine) colors.onAccent.copy(alpha = 0.78f) else colors.secondaryText
                val timeLabel = if (message.ts > 0) {
                    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.ts))
                } else {
                    "Scheduled"
                }
                val textColor = if (mine) colors.onAccent else colors.ink
                if (emojiSticker) {
                    ChatBubbleContent(message, true)
                } else if (message.mediaType.isBlank() && !message.deletedForBoth) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        Text(
                            text = if (message.sticker) {
                                message.text.replaceFirstChar { it.uppercase() } + " sticker"
                            } else {
                                message.text
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (message.sticker) FontWeight.Bold else FontWeight.Normal,
                            ),
                            color = textColor,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(top = 3.dp),
                        ) {
                            if (message.editedAt > 0) {
                                Text("edited", fontSize = 10.sp, color = metaColor)
                            }
                            Text(timeLabel, fontSize = 10.sp, color = metaColor)
                            DeliveryTicks(message, metaColor)
                        }
                    }
                } else {
                    ChatBubbleContent(message, false)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(top = 2.dp),
                    ) {
                        if (message.editedAt > 0 && !message.deletedForBoth) {
                            Text("edited", fontSize = 10.sp, color = metaColor)
                        }
                        Text(timeLabel, fontSize = 10.sp, color = metaColor)
                        DeliveryTicks(message, metaColor)
                    }
                }
            }
            if (selected && !message.deletedForBoth) {
                Row(
                    modifier = Modifier.padding(top = 2.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (message.mediaType.isBlank()) {
                        PillChip(
                            text = stringResource(R.string.chat_edit),
                            onClick = onEdit,
                            modifier = Modifier.testTag("chat_edit"),
                        )
                    }
                    PillChip(
                        text = stringResource(R.string.chat_delete_me),
                        onClick = onDeleteMe,
                        modifier = Modifier.testTag("chat_delete_me"),
                    )
                    PillChip(
                        text = stringResource(R.string.chat_delete_both),
                        onClick = onDeleteBoth,
                        modifier = Modifier.testTag("chat_delete_both"),
                    )
                }
            }
        }
    }
}

@Composable
private fun DeliveryTicks(
    message: ChatMessage,
    tint: Color,
) {
    if (!message.mine || message.ts <= 0L || message.remoteId.isBlank()) return
    Icon(
        imageVector = if (message.delivered) ChatIcons.DoubleCheck else ChatIcons.Check,
        contentDescription = if (message.delivered) "Delivered" else "Sent",
        tint = tint,
        modifier = Modifier.size(14.dp).testTag(if (message.delivered) "chat_tick_delivered" else "chat_tick_sent"),
    )
}

@Composable
private fun ChatBubbleContent(
    message: ChatMessage,
    emojiSticker: Boolean,
) {
    val colors = LocalEqColors.current
    val textColor = if (message.mine) colors.onAccent else colors.ink
    when {
        message.deletedForBoth -> {
            Text(
                stringResource(R.string.chat_deleted_message),
                style = MaterialTheme.typography.bodyMedium,
                color = if (message.mine) colors.onAccent else colors.secondaryText,
            )
        }

        message.mediaType == "image" -> {
            ImageContent(message)
        }

        message.mediaType == "voice" -> {
            VoiceContent(message)
        }

        message.mediaType == "video" -> {
            VideoContent(message)
        }

        emojiSticker -> {
            Text(message.text, fontSize = 44.sp, modifier = Modifier.testTag("chat_sticker_bubble"))
        }

        else -> {
            Text(
                text = if (message.sticker) {
                    message.text.replaceFirstChar {
                        it.uppercase()
                    } + " sticker"
                } else {
                    message.text
                },
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (message.sticker) FontWeight.Bold else FontWeight.Normal,
                ),
                color = textColor,
            )
        }
    }
}

@Composable
private fun ImageContent(message: ChatMessage) {
    val colors = LocalEqColors.current
    val bitmap = remember(message.mediaBase64) {
        runCatching {
            val bytes = Base64.decode(message.mediaBase64, Base64.NO_WRAP)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = "Photo attachment",
            modifier = Modifier
                .width(
                    260.dp,
                ).heightIn(max = 240.dp)
                .clip(RoundedCornerShape(12.dp))
                .testTag("chat_image"),
            contentScale = ContentScale.Crop,
        )
    } else {
        Text("Photo unavailable", color = colors.secondaryText)
    }
}

@Composable
private fun VoiceContent(message: ChatMessage) {
    val context = LocalContext.current
    val colors = LocalEqColors.current
    val mine = message.mine
    val tint = if (mine) colors.onAccent else colors.ink
    var playing by remember(message.id) { mutableStateOf(false) }
    var player by remember(message.id) { mutableStateOf<MediaPlayer?>(null) }

    fun stopPlayback() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        playing = false
    }
    DisposableEffect(message.id) { onDispose { stopPlayback() } }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.testTag("chat_voice_bubble"),
    ) {
        Box(
            modifier = Modifier
                .size(
                    34.dp,
                ).clip(
                    CircleShape,
                ).background(if (mine) colors.onAccent.copy(alpha = 0.2f) else colors.accentContainer)
                .clickable {
                    if (playing) {
                        stopPlayback()
                    } else {
                        val bytes = runCatching { Base64.decode(message.mediaBase64, Base64.NO_WRAP) }.getOrNull()
                        if (bytes != null) {
                            val file = File(context.cacheDir, "chat_play_${message.id}.m4a")
                            runCatching {
                                file.writeBytes(bytes)
                                val mp = MediaPlayer()
                                mp.setDataSource(file.absolutePath)
                                mp.prepare()
                                mp.setOnCompletionListener {
                                    runCatching { mp.release() }
                                    player = null
                                    playing = false
                                }
                                mp.start()
                                player = mp
                                playing = true
                            }.onFailure { stopPlayback() }
                        }
                    }
                }.testTag("chat_voice_play"),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (playing) ChatIcons.Pause else ChatIcons.Play,
                contentDescription = "Voice note",
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            listOf(6, 12, 8, 16, 10, 14, 7, 12, 9, 5).forEach { h ->
                Box(
                    Modifier
                        .width(2.dp)
                        .height(h.dp)
                        .clip(CircleShape)
                        .background(tint.copy(alpha = 0.65f)),
                )
            }
        }
        Text("${message.durationMs / 1000}s", style = MaterialTheme.typography.labelSmall, color = tint)
    }
}

@Suppress("UnusedParameter")
@Composable
private fun VideoContent(message: ChatMessage) {
    val context = LocalContext.current
    val colors = LocalEqColors.current
    var expanded by remember(message.id) { mutableStateOf(false) }
    var videoFile by remember(message.id) { mutableStateOf<File?>(null) }
    DisposableEffect(message.id) {
        onDispose {
            videoFile?.let { runCatching { it.delete() } }
        }
    }
    Box(
        modifier = Modifier
            .width(260.dp)
            .height(210.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black)
            .clickable {
                if (!expanded) {
                    val bytes = runCatching { Base64.decode(message.mediaBase64, Base64.NO_WRAP) }.getOrNull()
                    if (bytes != null) {
                        val file = File(context.cacheDir, "chat_video_${message.id}.mp4").apply { writeBytes(bytes) }
                        videoFile = file
                        expanded = true
                    }
                } else {
                    expanded = false
                }
            }.testTag("chat_video"),
        contentAlignment = Alignment.Center,
    ) {
        if (expanded && videoFile != null) {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        layoutParams =
                            ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                        setVideoPath(videoFile!!.absolutePath)
                        setMediaController(MediaController(ctx).also { it.setAnchorView(this) })
                        setOnPreparedListener {
                            it.isLooping = false
                            start()
                        }
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    Modifier.size(50.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        ChatIcons.Play,
                        contentDescription = "Play video",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Text("Video", color = colors.onAccent, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
