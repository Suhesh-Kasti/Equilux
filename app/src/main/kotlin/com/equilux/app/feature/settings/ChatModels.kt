@file:Suppress("LongMethod", "TooGenericExceptionCaught", "MaxLineLength", "ReturnCount")

package com.equilux.app.feature.settings

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaRecorder
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.scene.EqCompanionStyle
import com.equilux.core.design.scene.LumiMood
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.KeyStore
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
    val replyToText: String = "",
    val reaction: String = "",
    val forwarded: Boolean = false,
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
                    replyToText = o.optString("replyToText", ""),
                    reaction = o.optString("reaction", ""),
                    forwarded = o.optBoolean("forwarded", false),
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
                    .put("delivered", m.delivered)
                    .put("replyToText", m.replyToText)
                    .put("reaction", m.reaction)
                    .put("forwarded", m.forwarded),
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
                .Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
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

internal object ChatMedia {
    fun encodeImage(
        context: Context,
        uri: Uri,
    ): String? {
        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
        }
        val oriented = if (matrix.isIdentity) {
            bitmap
        } else {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true).also {
                if (it !== bitmap) bitmap.recycle()
            }
        }
        val scale = minOf(1f, 1280f / maxOf(oriented.width, oriented.height))
        val scaled = if (scale < 1f) {
            Bitmap
                .createScaledBitmap(
                    oriented,
                    (oriented.width * scale).toInt().coerceAtLeast(1),
                    (oriented.height * scale).toInt().coerceAtLeast(1),
                    true,
                ).also { if (it !== oriented) oriented.recycle() }
        } else {
            oriented
        }
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 80, out)
        scaled.recycle()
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
        .Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            addPath(PathParser().parsePathString(pathData).toNodes(), fill = SolidColor(Color.Black))
        }.build()

@Suppress("MaxLineLength")
internal object ChatIcons {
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

internal data class StickerItem(
    val key: String,
    val icon: ImageVector,
    val color: Color,
)

internal val stickerItems = listOf(
    StickerItem("heart", EqIcons.Favorite, Color(0xFFFF5A7A)),
    StickerItem("star", EqIcons.Star, Color(0xFFFFB74D)),
    StickerItem("sparkle", EqIcons.AutoAwesome, Color(0xFF9B8CFF)),
    StickerItem("fire", EqIcons.Fire, Color(0xFFFF7A59)),
    StickerItem("bolt", EqIcons.Bolt, Color(0xFF4FC3F7)),
    StickerItem("water", EqIcons.WaterDrop, Color(0xFF38BDF8)),
    StickerItem("sleep", EqIcons.Sleep, Color(0xFF8B7CF6)),
    StickerItem("check", EqIcons.CheckCircle, Color(0xFF34D399)),
    StickerItem("steps", EqIcons.MoveSteps, Color(0xFF60A5FA)),
    StickerItem("train", EqIcons.Train, Color(0xFFF97316)),
    StickerItem("fuel", EqIcons.Fuel, Color(0xFFF59E0B)),
    StickerItem("timer", EqIcons.Timer, Color(0xFF14B8A6)),
    StickerItem("flag", EqIcons.Flag, Color(0xFFEC4899)),
    StickerItem("starred", EqIcons.Star, Color(0xFFFACC15)),
)
internal val stickerByKey = stickerItems.associateBy { it.key }

internal data class StickerPack(
    val id: String,
    val title: String,
    val subtitle: String,
    val keys: List<String>,
)

internal val stickerPacks = listOf(
    StickerPack("companion", "Equilux companions", "Animated mascots and moods", emptyList()),
    StickerPack(
        "icons",
        "Everyday icons",
        "Heart, star, sparkle, fire and more",
        listOf("heart", "star", "sparkle", "fire", "bolt", "water", "sleep", "check"),
    ),
    StickerPack(
        "fitness",
        "Move. Fuel. Rest.",
        "Steps, train, fuel, timer and goal",
        listOf("steps", "train", "fuel", "timer", "flag", "starred"),
    ),
)

internal object ChatBackup {
    private const val ITERATIONS = 60_000

    fun export(
        context: Context,
        passphrase: String,
    ): String {
        val json = JSONArray()
        ChatVault.load(context).forEach { m ->
            json.put(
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
                    .put("delivered", m.delivered)
                    .put("replyToText", m.replyToText)
                    .put("reaction", m.reaction)
                    .put("forwarded", m.forwarded),
            )
        }
        val salt = ByteArray(16).also { java.security.SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { java.security.SecureRandom().nextBytes(it) }
        val key = deriveKey(passphrase, salt)
        val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(javax.crypto.Cipher.ENCRYPT_MODE, key, javax.crypto.spec.GCMParameterSpec(128, iv))
        val encrypted = cipher.doFinal(json.toString().toByteArray(Charsets.UTF_8))
        return JSONObject()
            .put("format", "equilux-chat-backup")
            .put("version", 1)
            .put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
            .put("data", Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .toString()
    }

    fun import(
        context: Context,
        payload: String,
        passphrase: String,
    ): Int {
        val obj = JSONObject(payload)
        require(obj.optString("format") == "equilux-chat-backup") { "Not an Equilux chat backup." }
        val salt = Base64.decode(obj.getString("salt"), Base64.NO_WRAP)
        val iv = Base64.decode(obj.getString("iv"), Base64.NO_WRAP)
        val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            javax.crypto.Cipher.DECRYPT_MODE,
            deriveKey(passphrase, salt),
            javax.crypto.spec.GCMParameterSpec(128, iv),
        )
        val list =
            JSONArray(String(cipher.doFinal(Base64.decode(obj.getString("data"), Base64.NO_WRAP)), Charsets.UTF_8))
        val existing = ChatVault.load(context).associateBy { it.id }.toMutableMap()
        for (i in 0 until list.length()) {
            val o = list.getJSONObject(i)
            existing[o.getString("id")] = ChatMessage(
                id = o.getString("id"),
                text = o.optString("text"),
                ts = o.optLong("ts"),
                mine = o.optBoolean("mine", true),
                deletedForBoth = o.optBoolean("deletedForBoth", false),
                editedAt = o.optLong("editedAt"),
                scheduledAt = o.optLong("scheduledAt"),
                sticker = o.optBoolean("sticker", false),
                peer = o.optString("peer"),
                remoteId = o.optString("remoteId"),
                mediaType = o.optString("mediaType"),
                mediaBase64 = o.optString("mediaBase64"),
                mime = o.optString("mime"),
                durationMs = o.optLong("durationMs"),
                delivered = o.optBoolean("delivered", false),
                replyToText = o.optString("replyToText"),
                reaction = o.optString("reaction"),
                forwarded = o.optBoolean("forwarded", false),
            )
        }
        ChatVault.save(context, existing.values.sortedBy { it.ts })
        return list.length()
    }

    private fun deriveKey(
        passphrase: String,
        salt: ByteArray,
    ): javax.crypto.SecretKey {
        val spec = javax.crypto.spec.PBEKeySpec(passphrase.toCharArray(), salt, ITERATIONS, 256)
        val bytes = javax.crypto.SecretKeyFactory
            .getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(spec)
            .encoded
        return javax.crypto.spec.SecretKeySpec(bytes, "AES")
    }
}

internal val emojiStickers = listOf(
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

internal fun companionStickerKey(
    style: EqCompanionStyle,
    mood: LumiMood,
): String = "companion|${style.name}|${mood.name}"

internal fun parseCompanionSticker(text: String): Pair<EqCompanionStyle, LumiMood>? {
    if (!text.startsWith("companion|")) return null
    val parts = text.split("|")
    if (parts.size < 3) return null
    val style = runCatching { EqCompanionStyle.valueOf(parts[1]) }.getOrNull() ?: return null
    val mood = runCatching { LumiMood.valueOf(parts[2]) }.getOrNull() ?: return null
    return style to mood
}

internal fun messagePreview(message: ChatMessage): String =
    when {
        message.deletedForBoth -> "Deleted message"

        message.mediaType == "image" -> "Photo"

        message.mediaType == "video" -> "Video"

        message.mediaType == "voice" -> "Voice note"

        message.sticker && (
            stickerByKey.containsKey(
                message.text,
            ) || parseCompanionSticker(message.text) != null
        ) -> "Sticker"

        message.sticker -> message.text

        else -> message.text
    }

internal object ChatMediaStore {
    fun imageBitmap(base64: String): Bitmap? =
        runCatching {
            val bytes = Base64.decode(base64, Base64.NO_WRAP)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()

    fun writeTemp(
        context: Context,
        id: String,
        extension: String,
        base64: String,
    ): File? =
        runCatching {
            val bytes = Base64.decode(base64, Base64.NO_WRAP)
            File(context.cacheDir, "chat_$id.$extension").apply { writeBytes(bytes) }
        }.getOrNull()
}

internal object ChunkStore {
    fun aliasOrContact(
        context: Context,
        email: String,
    ): String {
        val alias = ChatLockStore.aliasFor(context, email)
        return alias.ifBlank { "chat" }
    }
}
