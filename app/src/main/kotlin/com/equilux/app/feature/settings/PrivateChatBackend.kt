@file:Suppress("ReturnCount", "TooGenericExceptionCaught", "LoopWithTooManyJumpStatements")

package com.equilux.app.feature.settings

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import androidx.core.content.edit
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.equilux.app.MainActivity
import com.equilux.app.R
import com.equilux.core.domain.account.AuthRepository
import com.equilux.core.domain.account.ServerSettingsRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.spec.X509EncodedKeySpec
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import androidx.core.app.Person as CorePerson

object ChatLockStore {
    const val PREFS = "equilux_chat_lock"
    private const val KEY_UNTIL = "unlocked_until"
    private const val KEY_TIMEOUT = "timeout_min"
    private const val KEY_PEER = "peer_email"

    fun isUnlocked(context: Context): Boolean = prefs(context).getLong(KEY_UNTIL, 0L) > System.currentTimeMillis()

    fun unlock(
        context: Context,
        minutes: Int = timeoutMinutes(context),
    ) {
        prefs(context).edit { putLong(KEY_UNTIL, System.currentTimeMillis() + minutes * 60_000L) }
    }

    fun touch(context: Context) {
        if (isUnlocked(context)) unlock(context)
    }

    fun lock(context: Context) {
        prefs(context).edit { putLong(KEY_UNTIL, 0L) }
    }

    fun timeoutMinutes(context: Context): Int = prefs(context).getInt(KEY_TIMEOUT, 5).coerceIn(1, 60)

    fun setTimeoutMinutes(
        context: Context,
        minutes: Int,
    ) {
        prefs(context).edit { putInt(KEY_TIMEOUT, minutes.coerceIn(1, 60)) }
    }

    fun peerEmail(context: Context): String = prefs(context).getString(KEY_PEER, "").orEmpty()

    fun setPeerEmail(
        context: Context,
        email: String,
    ) {
        prefs(context).edit { putString(KEY_PEER, email.trim().lowercase()) }
    }

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ChatEntryPoint {
    fun authRepository(): AuthRepository

    fun serverSettings(): ServerSettingsRepository
}

internal data class ChatSession(
    val baseUrl: String,
    val token: String,
    val userId: String,
    val email: String,
)

internal object ChatCrypto {
    private const val ALIAS = "equilux_chat_e2ee_identity"

    fun ensureKeyPair(): java.security.KeyPair {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val pub = store.getCertificate(ALIAS)?.publicKey
        val priv = store.getKey(ALIAS, null) as? PrivateKey
        if (pub != null && priv != null) return java.security.KeyPair(pub, priv)
        val gen = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, "AndroidKeyStore")
        gen.initialize(
            KeyGenParameterSpec
                .Builder(ALIAS, KeyProperties.PURPOSE_AGREE_KEY)
                .setAlgorithmParameterSpec(java.security.spec.ECGenParameterSpec("secp256r1"))
                .build(),
        )
        return gen.generateKeyPair()
    }

    fun publicKeyBase64(): String = Base64.encodeToString(ensureKeyPair().public.encoded, Base64.NO_WRAP)

    fun encrypt(
        peerPublicBase64: String,
        plain: String,
    ): Pair<String, String> {
        val shared = sharedKey(peerPublicBase64)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, shared)
        val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(encrypted, Base64.NO_WRAP) to Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
    }

    fun decrypt(
        peerPublicBase64: String,
        ciphertext: String,
        iv: String,
    ): String {
        val shared = sharedKey(peerPublicBase64)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.DECRYPT_MODE,
            shared,
            GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)),
        )
        return String(cipher.doFinal(Base64.decode(ciphertext, Base64.NO_WRAP)), Charsets.UTF_8)
    }

    private fun sharedKey(peerPublicBase64: String): SecretKey {
        val peer: PublicKey = KeyFactory
            .getInstance("EC")
            .generatePublic(X509EncodedKeySpec(Base64.decode(peerPublicBase64, Base64.NO_WRAP)))
        val agreement = KeyAgreement.getInstance("ECDH")
        agreement.init(ensureKeyPair().private)
        agreement.doPhase(peer, true)
        val secret = agreement.generateSecret()
        val aes = MessageDigest.getInstance("SHA-256").digest(secret).copyOf(32)
        return SecretKeySpec(aes, "AES")
    }
}

internal object ChatApi {
    private suspend fun session(context: Context): ChatSession? {
        val entry = EntryPointAccessors.fromApplication(context.applicationContext, ChatEntryPoint::class.java)
        val auth = entry.authRepository().restoreSession() ?: return null
        val base = entry
            .serverSettings()
            .serverUrl
            .first()
            ?.ifBlank { null } ?: "https://equilux.suhesh.com.np"
        return ChatSession(base.trimEnd('/'), auth.token, auth.userId, auth.email.lowercase())
    }

    private fun request(
        session: ChatSession,
        method: String,
        path: String,
        body: JSONObject? = null,
    ): JSONObject {
        val conn = (URL(session.baseUrl + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15000
            readTimeout = 20000
            setRequestProperty("Authorization", session.token)
            setRequestProperty("Accept", "application/json")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }
        }
        try {
            if (body != null) conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()
            if (code !in 200..299) error("HTTP $code")
            return if (text.isBlank()) JSONObject() else JSONObject(text)
        } finally {
            conn.disconnect()
        }
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private suspend fun sessionOrThrow(context: Context): ChatSession =
        session(context) ?: error("Sign in to use private chat")

    suspend fun ensurePublicKey(context: Context): ChatSession {
        val s = sessionOrThrow(context)
        val publicKey = ChatCrypto.publicKeyBase64()
        val existing = request(
            s,
            "GET",
            "/api/collections/chat_keys/records?perPage=1&filter=${enc("(owner='${s.userId}')")}",
        ).optJSONArray("items")
        if (existing != null && existing.length() > 0) {
            val id = existing.getJSONObject(0).optString("id")
            if (existing.getJSONObject(0).optString("public_key") != publicKey) {
                request(
                    s,
                    "PATCH",
                    "/api/collections/chat_keys/records/$id",
                    JSONObject().put("public_key", publicKey),
                )
            }
        } else {
            request(
                s,
                "POST",
                "/api/collections/chat_keys/records",
                JSONObject()
                    .put("owner", s.userId)
                    .put("owner_email", s.email)
                    .put("public_key", publicKey),
            )
        }
        return s
    }

    suspend fun fetchPublicKey(
        context: Context,
        email: String,
    ): String {
        val s = sessionOrThrow(context)
        val normalized = email.trim().lowercase()
        val resp = request(
            s,
            "GET",
            "/api/collections/chat_keys/records?perPage=1&filter=${enc("(owner_email='$normalized')")}",
        )
        val items = resp.optJSONArray("items")
        if (items == null || items.length() == 0) error("No private chat key found for $normalized")
        return items.getJSONObject(0).getString("public_key")
    }

    suspend fun send(
        context: Context,
        toEmail: String,
        plain: String,
        scheduledAt: Long = 0L,
    ): String {
        val s = ensurePublicKey(context)
        val to = toEmail.trim().lowercase()
        val peerKey = fetchPublicKey(context, to)
        val (cipher, iv) = ChatCrypto.encrypt(peerKey, plain)
        val resp = request(
            s,
            "POST",
            "/api/collections/chat_messages/records",
            JSONObject()
                .put("sender", s.userId)
                .put("sender_email", s.email)
                .put("recipient_email", to)
                .put("ciphertext", cipher)
                .put("iv", iv)
                .put("scheduled_at", scheduledAt),
        )
        return resp.optString("id")
    }

    suspend fun updateMessage(
        context: Context,
        remoteId: String,
        plain: String,
    ) {
        val s = ensurePublicKey(context)
        val resp = request(
            s,
            "GET",
            "/api/collections/chat_messages/records/$remoteId",
        )
        val peerEmail = resp.optString("recipient_email")
        val peerKey = fetchPublicKey(context, peerEmail)
        val (cipher, iv) = ChatCrypto.encrypt(peerKey, plain)
        request(
            s,
            "PATCH",
            "/api/collections/chat_messages/records/$remoteId",
            JSONObject().put("ciphertext", cipher).put("iv", iv),
        )
    }

    suspend fun deleteMessage(
        context: Context,
        remoteId: String,
    ) {
        val s = session(context) ?: return
        runCatching { request(s, "DELETE", "/api/collections/chat_messages/records/$remoteId") }
    }

    suspend fun incoming(context: Context): Pair<ChatSession, List<JSONObject>> {
        val s = ensurePublicKey(context)
        val resp = request(
            s,
            "GET",
            "/api/collections/chat_messages/records?sort=-created&perPage=50&filter=" +
                enc("(recipient_email='${s.email}')"),
        )
        val items = resp.optJSONArray("items") ?: JSONArray()
        val out = mutableListOf<JSONObject>()
        for (i in 0 until items.length()) out += items.getJSONObject(i)
        return s to out
    }
}

internal object PrivateChatNotifier {
    const val CHANNEL_CHAT = "equilux_private_chat"
    const val CHAT_ID = 4301
    const val REPLY_KEY = "private_chat_reply"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(CHANNEL_CHAT, "Private messages", NotificationManager.IMPORTANCE_HIGH).apply {
            setShowBadge(false)
            enableVibration(false)
        }
        manager.createNotificationChannel(channel)
    }

    fun post(
        context: Context,
        senderEmail: String,
        text: String,
    ) {
        ensureChannel(context)
        val manager = NotificationManagerCompat.from(context)
        val open = PendingIntent.getActivity(
            context,
            4302,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (!ChatLockStore.isUnlocked(context)) {
            val disguise = listOf(
                R.string.chat_disguise_water,
                R.string.chat_disguise_workout,
                R.string.chat_disguise_meal,
                R.string.chat_disguise_pill,
            ).random()
            val notification = NotificationCompat
                .Builder(context, CHANNEL_CHAT)
                .setSmallIcon(R.drawable.ic_stat_equilux)
                .setContentTitle(context.getString(R.string.notif_today_title))
                .setContentText(context.getString(disguise))
                .setContentIntent(open)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .build()
            runCatching { manager.notify(CHAT_ID, notification) }
            return
        }
        val person = CorePerson
            .Builder()
            .setName("Private")
            .setKey(senderEmail)
            .build()
        val style = NotificationCompat
            .MessagingStyle("Private")
            .addMessage(text, System.currentTimeMillis(), person)
        val replyIntent = Intent(context, ChatReplyReceiver::class.java).apply {
            action = ACTION_CHAT_REPLY
            putExtra(EXTRA_SENDER, senderEmail)
        }
        val reply = RemoteInput.Builder(REPLY_KEY).setLabel("Reply").build()
        val replyPending = PendingIntent.getBroadcast(
            context,
            4303,
            replyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val replyAction = NotificationCompat.Action
            .Builder(0, "Reply", replyPending)
            .addRemoteInput(reply)
            .build()
        val shortcut = ShortcutInfoCompat
            .Builder(context, "equilux_private_chat")
            .setShortLabel("Equilux")
            .setLongLabel("Private")
            .setIcon(IconCompat.createWithResource(context, R.drawable.ic_stat_equilux))
            .setIntent(Intent(context, MainActivity::class.java))
            .build()
        runCatching { ShortcutManagerCompat.pushDynamicShortcut(context, shortcut) }
        val bubble = NotificationCompat.BubbleMetadata
            .Builder(
                open,
                IconCompat.createWithResource(context, R.drawable.ic_stat_equilux),
            ).setDesiredHeight(280)
            .setAutoExpandBubble(true)
            .setSuppressNotification(true)
            .build()
        val notification = NotificationCompat
            .Builder(context, CHANNEL_CHAT)
            .setSmallIcon(R.drawable.ic_stat_equilux)
            .setStyle(style)
            .setShortcutId("equilux_private_chat")
            .addAction(replyAction)
            .setBubbleMetadata(bubble)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()
        runCatching { manager.notify(CHAT_ID, notification) }
    }

    const val ACTION_CHAT_REPLY = "com.equilux.app.action.PRIVATE_CHAT_REPLY"
    const val EXTRA_SENDER = "chat_sender"
}

internal object ChatSync {
    private const val PREFS = "equilux_chat_sync"
    private const val KEY_SEEN = "seen_ids"

    suspend fun sendMessage(
        context: Context,
        peerEmail: String,
        text: String,
        sticker: Boolean,
        scheduledAt: Long,
    ): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject()
                    .put("type", if (sticker) "sticker" else "text")
                    .put("text", text)
                    .toString()
                ChatApi.send(context, peerEmail, payload, scheduledAt)
            }.getOrNull()
        }

    suspend fun updateRemoteMessage(
        context: Context,
        remoteId: String,
        text: String,
        sticker: Boolean,
    ) {
        withContext(Dispatchers.IO) {
            if (remoteId.isBlank()) return@withContext
            runCatching {
                val payload = JSONObject().put("type", if (sticker) "sticker" else "text").put("text", text).toString()
                ChatApi.updateMessage(context, remoteId, payload)
            }
        }
    }

    suspend fun deleteRemote(
        context: Context,
        remoteId: String,
    ) {
        withContext(Dispatchers.IO) {
            if (remoteId.isNotBlank()) ChatApi.deleteMessage(context, remoteId)
        }
    }

    suspend fun pickup(context: Context): Int =
        withContext(Dispatchers.IO) {
            val (session, records) = runCatching { ChatApi.incoming(context) }.getOrElse { return@withContext 0 }
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val seen = prefs.getStringSet(KEY_SEEN, emptySet()).orEmpty().toMutableSet()
            val keys = mutableMapOf<String, String>()
            val newMessages = mutableListOf<ChatMessage>()
            val now = System.currentTimeMillis()
            for (i in records.indices.reversed()) {
                val obj = records[i]
                val id = obj.optString("id")
                if (id.isBlank() || id in seen) continue
                val senderEmail = obj.optString("sender_email")
                val scheduledAt = obj.optLong("scheduled_at", 0L)
                val createdMs = runCatching {
                    java.time.Instant
                        .parse(obj.optString("created").replace(" ", "T") + "Z")
                        .toEpochMilli()
                }.getOrDefault(0L)
                if (senderEmail == session.email) {
                    seen += id
                    continue
                }
                if (scheduledAt > now) continue
                val peerKey = keys.getOrPut(senderEmail) {
                    runCatching { ChatApi.fetchPublicKey(context, senderEmail) }.getOrDefault("")
                }
                val plain = runCatching {
                    ChatCrypto.decrypt(peerKey, obj.optString("ciphertext"), obj.optString("iv"))
                }.getOrNull() ?: continue
                val payload = runCatching { JSONObject(plain) }.getOrNull()
                val text = payload?.optString("text").orEmpty()
                val type = payload?.optString("type").orEmpty()
                if (text.isBlank()) continue
                seen += id
                newMessages += ChatMessage(
                    id = id,
                    text = text,
                    ts = if (createdMs > 0) createdMs else now,
                    mine = false,
                    sticker = type == "sticker",
                    peer = senderEmail,
                    remoteId = id,
                )
            }
            if (newMessages.isNotEmpty()) {
                val existing = ChatVault.load(context)
                val merged = existing + newMessages.filter { n -> existing.none { it.id == n.id } }
                ChatVault.save(context, merged)
                newMessages.lastOrNull()?.let { last ->
                    PrivateChatNotifier.post(context, last.peer, last.text)
                }
            }
            prefs.edit { putStringSet(KEY_SEEN, seen) }
            newMessages.size
        }
}

class ChatReplyReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (intent.action != PrivateChatNotifier.ACTION_CHAT_REPLY) return
        if (!ChatLockStore.isUnlocked(context)) return
        val reply = RemoteInput
            .getResultsFromIntent(intent)
            ?.getCharSequence(PrivateChatNotifier.REPLY_KEY)
            ?.toString()
            ?.trim()
            .orEmpty()
        val sender = intent.getStringExtra(PrivateChatNotifier.EXTRA_SENDER).orEmpty()
        if (reply.isBlank() || sender.isBlank()) return
        val pending = goAsync()
        kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
            try {
                val remoteId = ChatSync.sendMessage(context, sender, reply, false, 0L)
                val local = ChatMessage(
                    id = remoteId ?: java.util.UUID
                        .randomUUID()
                        .toString(),
                    text = reply,
                    ts = System.currentTimeMillis(),
                    mine = true,
                    peer = sender,
                    remoteId = remoteId.orEmpty(),
                )
                ChatVault.save(context, ChatVault.load(context) + local)
                val manager = NotificationManagerCompat.from(context)
                manager.cancel(PrivateChatNotifier.CHAT_ID)
            } finally {
                pending.finish()
            }
        }
    }
}

class ScreenOffLockReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (intent.action == Intent.ACTION_SCREEN_OFF) ChatLockStore.lock(context)
    }
}

class ChatSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        runCatching { ChatSync.pickup(applicationContext) }
        return Result.success()
    }

    companion object {
        const val WORK_NAME = "equilux_chat_pickup"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<ChatSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }

        fun syncNow(context: Context) {
            val request = OneTimeWorkRequestBuilder<ChatSyncWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                "equilux_chat_pickup_now",
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }
    }
}
