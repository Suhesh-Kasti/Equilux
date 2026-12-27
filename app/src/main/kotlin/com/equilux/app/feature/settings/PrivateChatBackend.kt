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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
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
    private const val KEY_STYLE = "disguise_style"
    private const val KEY_NOTIF_ACTIVE = "notif_active"
    private const val KEY_NOTIF_SENDER = "notif_sender"
    private const val KEY_NOTIF_PREVIEW = "notif_preview"

    fun isUnlocked(context: Context): Boolean = prefs(context).getLong(KEY_UNTIL, 0L) > System.currentTimeMillis()

    fun unlock(
        context: Context,
        minutes: Int = timeoutMinutes(context),
    ) {
        prefs(context).edit { putLong(KEY_UNTIL, System.currentTimeMillis() + minutes * 60_000L) }
        ChatLockExpiryWorker.schedule(context, minutes * 60_000L)
    }

    fun touch(context: Context) {
        if (isUnlocked(context)) unlock(context)
    }

    fun lock(context: Context) {
        prefs(context).edit { putLong(KEY_UNTIL, 0L) }
    }

    fun timeoutMinutes(context: Context): Int = prefs(context).getInt(KEY_TIMEOUT, 15).coerceIn(1, 120)

    fun setTimeoutMinutes(
        context: Context,
        minutes: Int,
    ) {
        prefs(context).edit { putInt(KEY_TIMEOUT, minutes.coerceIn(1, 120)) }
    }

    fun disguiseStyle(context: Context): String = prefs(context).getString(KEY_STYLE, "random").orEmpty()

    fun setDisguiseStyle(
        context: Context,
        style: String,
    ) {
        prefs(context).edit { putString(KEY_STYLE, style) }
    }

    fun setActiveNotification(
        context: Context,
        sender: String,
        preview: String,
    ) {
        prefs(context).edit {
            putBoolean(KEY_NOTIF_ACTIVE, true)
            putString(KEY_NOTIF_SENDER, sender)
            putString(KEY_NOTIF_PREVIEW, preview)
        }
    }

    fun activeNotification(context: Context): Pair<String, String>? {
        val p = prefs(context)
        if (!p.getBoolean(KEY_NOTIF_ACTIVE, false)) return null
        return p.getString(KEY_NOTIF_SENDER, "").orEmpty() to p.getString(KEY_NOTIF_PREVIEW, "").orEmpty()
    }

    fun clearActiveNotification(context: Context) {
        prefs(context).edit { putBoolean(KEY_NOTIF_ACTIVE, false) }
    }

    fun peerEmail(context: Context): String = prefs(context).getString(KEY_PEER, "").orEmpty()

    fun aliasFor(
        context: Context,
        email: String,
    ): String {
        val raw = prefs(context).getString("peer_aliases", "{}").orEmpty()
        return runCatching { JSONObject(raw).optString(email.trim().lowercase()) }.getOrDefault("")
    }

    fun setAlias(
        context: Context,
        email: String,
        alias: String,
    ) {
        val key = email.trim().lowercase()
        val raw = prefs(context).getString("peer_aliases", "{}").orEmpty()
        val obj = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
        obj.put(key, alias.trim())
        prefs(context).edit { putString("peer_aliases", obj.toString()) }
    }

    fun requestState(
        context: Context,
        email: String,
    ): String = mapGet(context, "request_states", email)

    fun setRequestState(
        context: Context,
        email: String,
        state: String,
    ) {
        mapPut(context, "request_states", email, state)
    }

    fun incomingRequestId(
        context: Context,
        email: String,
    ): String = mapGet(context, "incoming_request_ids", email)

    fun setIncomingRequestId(
        context: Context,
        email: String,
        id: String,
    ) {
        mapPut(context, "incoming_request_ids", email, id)
    }

    fun isMuted(
        context: Context,
        email: String,
    ): Boolean = mapGet(context, "muted_peers", email) == "1"

    fun setMuted(
        context: Context,
        email: String,
        muted: Boolean,
    ) {
        mapPut(context, "muted_peers", email, if (muted) "1" else "")
    }

    fun isArchived(
        context: Context,
        email: String,
    ): Boolean = mapGet(context, "archived_peers", email) == "1"

    fun setArchived(
        context: Context,
        email: String,
        archived: Boolean,
    ) {
        mapPut(context, "archived_peers", email, if (archived) "1" else "")
    }

    fun pinnedMessage(
        context: Context,
        email: String,
    ): String = mapGet(context, "pinned_messages", email)

    fun setPinnedMessage(
        context: Context,
        email: String,
        messageId: String,
    ) {
        mapPut(context, "pinned_messages", email, messageId)
    }

    fun chatWallpaper(context: Context): String = prefs(context).getString("chat_wallpaper", "doodle").orEmpty()

    fun setChatWallpaper(
        context: Context,
        mode: String,
    ) {
        prefs(context).edit { putString("chat_wallpaper", mode) }
    }

    fun installedPacks(context: Context): Set<String> =
        prefs(context).getStringSet("sticker_packs", setOf("companion", "icons")).orEmpty()

    fun setInstalledPacks(
        context: Context,
        packs: Set<String>,
    ) {
        prefs(context).edit { putStringSet("sticker_packs", packs) }
    }

    fun allPeers(context: Context): Set<String> {
        val out = linkedSetOf<String>()
        val p = prefs(context)
        for (key in listOf("request_states", "peer_aliases")) {
            val obj = runCatching { JSONObject(p.getString(key, "{}").orEmpty()) }.getOrDefault(JSONObject())
            obj.keys().forEach { out += it }
        }
        p
            .getString(KEY_PEER, "")
            .orEmpty()
            .takeIf { it.isNotBlank() }
            ?.let { out += it }
        return out
    }

    fun incomingRequests(context: Context): List<String> {
        val raw = prefs(context).getString("request_states", "{}").orEmpty()
        val obj = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
        return obj
            .keys()
            .asSequence()
            .filter { obj.optString(it) == "pending_in" }
            .toList()
    }

    fun reset(context: Context) {
        prefs(context).edit { clear() }
    }

    private fun mapGet(
        context: Context,
        key: String,
        email: String,
    ): String {
        val raw = prefs(context).getString(key, "{}").orEmpty()
        return runCatching { JSONObject(raw).optString(email.trim().lowercase()) }.getOrDefault("")
    }

    private fun mapPut(
        context: Context,
        key: String,
        email: String,
        value: String,
    ) {
        val raw = prefs(context).getString(key, "{}").orEmpty()
        val obj = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
        obj.put(email.trim().lowercase(), value)
        prefs(context).edit { putString(key, obj.toString()) }
    }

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
    private const val PREFS = "equilux_chat_crypto"
    private const val KEY_PRIV = "priv"
    private const val KEY_PUB = "pub"
    private const val WRAP_ALIAS = "equilux_chat_ec_wrap"

    fun ensureKeyPair(context: Context): java.security.KeyPair {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val storedPriv = prefs.getString(KEY_PRIV, null)
        val storedPub = prefs.getString(KEY_PUB, null)
        if (!storedPriv.isNullOrBlank() && !storedPub.isNullOrBlank()) {
            runCatching {
                val factory = KeyFactory.getInstance("EC")
                val priv = factory.generatePrivate(java.security.spec.PKCS8EncodedKeySpec(unwrap(storedPriv)))
                val pub = factory.generatePublic(X509EncodedKeySpec(Base64.decode(storedPub, Base64.NO_WRAP)))
                return java.security.KeyPair(pub, priv)
            }
        }
        val gen = KeyPairGenerator.getInstance("EC")
        gen.initialize(java.security.spec.ECGenParameterSpec("secp256r1"))
        val pair = gen.generateKeyPair()
        prefs.edit {
            putString(KEY_PRIV, wrap(pair.private.encoded))
            putString(KEY_PUB, Base64.encodeToString(pair.public.encoded, Base64.NO_WRAP))
        }
        return pair
    }

    fun publicKeyBase64(context: Context): String =
        Base64.encodeToString(ensureKeyPair(context).public.encoded, Base64.NO_WRAP)

    fun encrypt(
        context: Context,
        peerPublicBase64: String,
        plain: String,
    ): Pair<String, String> {
        val shared = sharedKey(context, peerPublicBase64)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, shared)
        val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(encrypted, Base64.NO_WRAP) to Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
    }

    fun decrypt(
        context: Context,
        peerPublicBase64: String,
        ciphertext: String,
        iv: String,
    ): String {
        val shared = sharedKey(context, peerPublicBase64)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.DECRYPT_MODE,
            shared,
            GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)),
        )
        return String(cipher.doFinal(Base64.decode(ciphertext, Base64.NO_WRAP)), Charsets.UTF_8)
    }

    private fun sharedKey(
        context: Context,
        peerPublicBase64: String,
    ): SecretKey {
        val peer: PublicKey = KeyFactory
            .getInstance("EC")
            .generatePublic(X509EncodedKeySpec(Base64.decode(peerPublicBase64, Base64.NO_WRAP)))
        val agreement = KeyAgreement.getInstance("ECDH")
        agreement.init(ensureKeyPair(context).private)
        agreement.doPhase(peer, true)
        val secret = agreement.generateSecret()
        val aes = MessageDigest.getInstance("SHA-256").digest(secret).copyOf(32)
        return SecretKeySpec(aes, "AES")
    }

    private fun wrap(plain: ByteArray): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, wrapKey())
        return Base64.encodeToString(cipher.iv + cipher.doFinal(plain), Base64.NO_WRAP)
    }

    private fun unwrap(encoded: String): ByteArray {
        val raw = Base64.decode(encoded, Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, wrapKey(), GCMParameterSpec(128, raw.copyOfRange(0, 12)))
        return cipher.doFinal(raw.copyOfRange(12, raw.size))
    }

    private fun wrapKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(WRAP_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = javax.crypto.KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec
                .Builder(
                    WRAP_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build(),
        )
        return generator.generateKey()
    }
}

internal object ChatApi {
    @Volatile
    private var ownKeyUserId: String = ""
    private val peerKeyCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    suspend fun realtimeSession(context: Context): ChatSession? = runCatching { session(context) }.getOrNull()

    private fun tokenExpired(token: String): Boolean =
        runCatching {
            val parts = token.split(".")
            if (parts.size < 2) return@runCatching false
            val payload = String(
                Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING),
                Charsets.UTF_8,
            )
            val exp = JSONObject(payload).optLong("exp", 0L)
            exp > 0L && exp * 1000L <= System.currentTimeMillis() + 60_000L
        }.getOrDefault(false)

    private suspend fun session(context: Context): ChatSession? {
        val entry = EntryPointAccessors.fromApplication(context.applicationContext, ChatEntryPoint::class.java)
        val repo = entry.authRepository()
        var auth = repo.restoreSession() ?: return null
        if (tokenExpired(auth.token)) {
            val refreshed = repo.refreshSession()
            if (refreshed is com.equilux.core.domain.account.AuthResult.Success) {
                auth = refreshed.value
            }
        }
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
            setRequestProperty("User-Agent", "Equilux/${com.equilux.app.BuildConfig.VERSION_NAME}")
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
            if (code !in 200..299) {
                val detail = runCatching { JSONObject(text).optString("message") }.getOrDefault("").take(100)
                val shortPath = path.substringBefore("?")
                android.util.Log.w("ChatApi", "HTTP $code $method $shortPath ${text.take(160)}")
                error("HTTP $code $shortPath $detail")
            }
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
        if (ownKeyUserId == s.userId) return s
        val publicKey = ChatCrypto.publicKeyBase64(context)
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
        ownKeyUserId = s.userId
        return s
    }

    suspend fun fetchPublicKey(
        context: Context,
        email: String,
    ): String {
        val s = sessionOrThrow(context)
        val normalized = email.trim().lowercase()
        peerKeyCache[normalized]?.let { return it }
        val resp = request(
            s,
            "GET",
            "/api/collections/chat_keys/records?perPage=1&filter=${enc("(owner_email='$normalized')")}",
        )
        val items = resp.optJSONArray("items")
        if (items == null || items.length() == 0) error("No private chat key found for $normalized")
        val key = items.getJSONObject(0).getString("public_key")
        peerKeyCache[normalized] = key
        return key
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
        val (cipher, iv) = ChatCrypto.encrypt(context, peerKey, plain)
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
        val (cipher, iv) = ChatCrypto.encrypt(context, peerKey, plain)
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

    suspend fun sendRequest(
        context: Context,
        toEmail: String,
    ): String {
        val s = ensurePublicKey(context)
        val to = toEmail.trim().lowercase()
        val resp = request(
            s,
            "POST",
            "/api/collections/chat_requests/records",
            JSONObject()
                .put("sender", s.userId)
                .put("sender_email", s.email)
                .put("recipient_email", to)
                .put("status", "pending"),
        )
        return resp.optString("id")
    }

    suspend fun requests(context: Context): Pair<ChatSession, List<JSONObject>> {
        val s = ensurePublicKey(context)
        val resp = request(
            s,
            "GET",
            "/api/collections/chat_requests/records?sort=created&perPage=100&filter=" +
                enc("(sender_email='${s.email}' || recipient_email='${s.email}')"),
        )
        val items = resp.optJSONArray("items") ?: JSONArray()
        val out = mutableListOf<JSONObject>()
        for (i in 0 until items.length()) out += items.getJSONObject(i)
        return s to out
    }

    suspend fun respondRequest(
        context: Context,
        requestId: String,
        accept: Boolean,
    ) {
        val s = sessionOrThrow(context)
        request(
            s,
            "PATCH",
            "/api/collections/chat_requests/records/$requestId",
            JSONObject().put("status", if (accept) "accepted" else "rejected"),
        )
    }

    suspend fun markDelivered(
        context: Context,
        messageId: String,
    ) {
        val s = session(context) ?: return
        request(s, "PATCH", "/api/collections/chat_messages/records/$messageId", JSONObject().put("delivered", true))
    }

    suspend fun deliveredIds(context: Context): Set<String> {
        val s = session(context) ?: return emptySet()
        val resp = request(
            s,
            "GET",
            "/api/collections/chat_messages/records?perPage=100&filter=" +
                enc("(sender_email='${s.email}' && delivered=true)"),
        )
        val items = resp.optJSONArray("items") ?: JSONArray()
        val out = mutableSetOf<String>()
        for (i in 0 until items.length()) out += items.getJSONObject(i).optString("id")
        return out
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
    private data class UnreadMessage(
        val ts: Long,
        val sender: String,
        val text: String,
    )

    private val unread = java.util.Collections.synchronizedList(mutableListOf<UnreadMessage>())
    const val CHANNEL_CHAT = "equilux_private_chat"
    const val CHAT_ID = 4301
    const val REPLY_KEY = "private_chat_reply"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(CHANNEL_CHAT, "Daily reminders", NotificationManager.IMPORTANCE_HIGH).apply {
            setShowBadge(false)
            enableVibration(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun disguiseText(context: Context): String? =
        when (ChatLockStore.disguiseStyle(context)) {
            "hidden" -> null

            "water" -> context.getString(R.string.chat_disguise_water)

            "workout" -> context.getString(R.string.chat_disguise_workout)

            "meal" -> context.getString(R.string.chat_disguise_meal)

            "pill" -> context.getString(R.string.chat_disguise_pill)

            else -> listOf(
                R.string.chat_disguise_water,
                R.string.chat_disguise_workout,
                R.string.chat_disguise_meal,
                R.string.chat_disguise_pill,
            ).random().let { context.getString(it) }
        }

    private fun postDisguised(
        context: Context,
        manager: NotificationManagerCompat,
        open: PendingIntent,
    ): Boolean {
        val text = disguiseText(context)
        if (text == null) {
            runCatching { manager.cancel(CHAT_ID) }
            return false
        }
        val notification = NotificationCompat
            .Builder(context, CHANNEL_CHAT)
            .setSmallIcon(R.drawable.ic_stat_equilux)
            .setContentTitle(context.getString(R.string.notif_today_title))
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .build()
        runCatching { manager.notify(CHAT_ID, notification) }
            .onFailure { android.util.Log.w("ChatNotifier", "disguise notify failed", it) }
        return true
    }

    fun applyLockToNotification(context: Context) {
        val active = ChatLockStore.activeNotification(context) ?: return
        ensureChannel(context)
        val manager = NotificationManagerCompat.from(context)
        val open = PendingIntent.getActivity(
            context,
            4302,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val shown = postDisguised(context, manager, open)
        if (!shown && active.first.isNotBlank()) ChatLockStore.clearActiveNotification(context)
    }

    fun refreshForCurrentLockState(context: Context) {
        val active = ChatLockStore.activeNotification(context) ?: return
        post(context, active.first, active.second)
    }

    fun clear(context: Context) {
        unread.clear()
        ChatLockStore.clearActiveNotification(context)
        runCatching { NotificationManagerCompat.from(context).cancel(CHAT_ID) }
    }

    fun post(
        context: Context,
        senderEmail: String,
        text: String,
    ) {
        ensureChannel(context)
        unread.add(UnreadMessage(System.currentTimeMillis(), senderEmail, text))
        while (unread.size > 12) unread.removeAt(0)
        ChatLockStore.setActiveNotification(context, senderEmail, text)
        val manager = NotificationManagerCompat.from(context)
        val open = PendingIntent.getActivity(
            context,
            4302,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (!ChatLockStore.isUnlocked(context)) {
            postDisguised(context, manager, open)
            return
        }
        val history = runCatching {
            ChatVault
                .load(context)
                .filter { it.peer == senderEmail && !it.mine && !it.deletedForBoth }
                .sortedBy { it.ts }
                .takeLast(4)
        }.getOrDefault(emptyList())
        val entries: List<Triple<Long, String, String>> = if (history.isNotEmpty()) {
            history.map { Triple(it.ts, it.peer, messagePreview(it)) }
        } else {
            synchronized(unread) { unread.toList().takeLast(4).map { Triple(it.ts, it.sender, it.text) } }
        }
        val style = NotificationCompat.MessagingStyle("Equilux")
        entries.forEach { (ts, sender, preview) ->
            val person = CorePerson
                .Builder()
                .setName("Equilux")
                .setKey(sender)
                .build()
            style.addMessage(preview, ts, person)
        }
        val replyIntent = Intent(context, ChatReplyReceiver::class.java).apply {
            action = ACTION_CHAT_REPLY
            putExtra(EXTRA_SENDER, senderEmail)
        }
        val reply = RemoteInput.Builder(REPLY_KEY).setLabel("Reply").build()
        val replyPending = PendingIntent.getBroadcast(
            context,
            4303,
            replyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
        )
        val replyAction = NotificationCompat.Action
            .Builder(0, "Reply", replyPending)
            .addRemoteInput(reply)
            .build()
        val shortcut = ShortcutInfoCompat
            .Builder(context, "equilux_private_chat")
            .setShortLabel("Equilux")
            .setLongLabel("Equilux")
            .setIcon(IconCompat.createWithResource(context, R.drawable.ic_stat_equilux))
            .setIntent(Intent(context, MainActivity::class.java))
            .build()
        val shortcutPublished = runCatching {
            ShortcutManagerCompat.pushDynamicShortcut(context, shortcut)
        }.getOrDefault(false)
        val builder = NotificationCompat
            .Builder(context, CHANNEL_CHAT)
            .setSmallIcon(R.drawable.ic_stat_equilux)
            .setStyle(style)
            .setSubText("${entries.size.coerceAtLeast(1)} recent messages")
            .setNumber(entries.size.coerceAtLeast(1))
            .addAction(replyAction)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setTimeoutAfter(ChatLockStore.timeoutMinutes(context) * 60_000L)
        if (shortcutPublished) {
            val bubble = NotificationCompat.BubbleMetadata
                .Builder(
                    open,
                    IconCompat.createWithResource(context, R.drawable.ic_stat_equilux),
                ).setDesiredHeight(280)
                .setAutoExpandBubble(true)
                .setSuppressNotification(true)
                .build()
            builder.setShortcutId("equilux_private_chat").setBubbleMetadata(bubble)
        }
        runCatching { manager.notify(CHAT_ID, builder.build()) }
            .onFailure { android.util.Log.w("ChatNotifier", "notify failed", it) }
    }

    const val ACTION_CHAT_REPLY = "com.equilux.app.action.PRIVATE_CHAT_REPLY"
    const val EXTRA_SENDER = "chat_sender"
}

internal object ChatSync {
    private const val PREFS = "equilux_chat_sync"
    private const val KEY_SEEN = "seen_ids"

    @Volatile
    var lastError: String = ""
        private set

    fun reset(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { clear() }
        ChatVault.clear(context)
        ChatLockStore.lock(context)
        ChatLockStore.reset(context)
    }

    suspend fun sendRequest(
        context: Context,
        toEmail: String,
    ): Boolean =
        withContext(Dispatchers.IO) {
            if (toEmail.isBlank() || "@" !in toEmail) return@withContext false
            runCatching {
                ChatApi.sendRequest(context, toEmail)
            }.onSuccess {
                ChatLockStore.setRequestState(context, toEmail, "pending_out")
                lastError = ""
            }.onFailure {
                lastError = it.message ?: it.javaClass.simpleName
            }.isSuccess
        }

    suspend fun syncRequests(context: Context): Int =
        withContext(Dispatchers.IO) {
            val (session, records) = runCatching { ChatApi.requests(context) }
                .onFailure {
                    lastError = it.message ?: it.javaClass.simpleName
                    android.util.Log.w("ChatSync", "syncRequests failed", it)
                }.getOrElse { return@withContext 0 }
            var newIncoming = 0
            for (obj in records) {
                val sender = obj.optString("sender_email").lowercase()
                val recipient = obj.optString("recipient_email").lowercase()
                val status = obj.optString("status")
                val id = obj.optString("id")
                val peer = if (sender == session.email) recipient else sender
                if (peer.isBlank() || peer == session.email) continue
                if (sender == session.email) {
                    val mapped = if (status == "pending") "pending_out" else status
                    ChatLockStore.setRequestState(context, peer, mapped)
                } else {
                    when (status) {
                        "pending" -> {
                            val before = ChatLockStore.requestState(context, peer)
                            if (before != "accepted" && before != "pending_in") {
                                newIncoming++
                                PrivateChatNotifier.post(context, peer, "Chat request")
                            }
                            if (before != "accepted") ChatLockStore.setRequestState(context, peer, "pending_in")
                            ChatLockStore.setIncomingRequestId(context, peer, id)
                        }

                        "accepted" -> {
                            ChatLockStore.setRequestState(context, peer, "accepted")
                            ChatLockStore.setIncomingRequestId(context, peer, "")
                        }

                        "rejected" -> {
                            if (ChatLockStore.requestState(context, peer) != "accepted") {
                                ChatLockStore.setRequestState(context, peer, "rejected")
                            }
                            ChatLockStore.setIncomingRequestId(context, peer, "")
                        }
                    }
                }
            }
            newIncoming
        }

    suspend fun respondRequest(
        context: Context,
        email: String,
        accept: Boolean,
    ): Boolean =
        withContext(Dispatchers.IO) {
            if (ChatLockStore.incomingRequestId(context, email).isBlank()) syncRequests(context)
            val id = ChatLockStore.incomingRequestId(context, email)
            if (id.isBlank()) {
                lastError = "Request not found"
                return@withContext false
            }
            runCatching {
                ChatApi.respondRequest(context, id, accept)
            }.onSuccess {
                ChatLockStore.setRequestState(context, email, if (accept) "accepted" else "rejected")
                ChatLockStore.setIncomingRequestId(context, email, "")
                lastError = ""
            }.onFailure {
                lastError = it.message ?: it.javaClass.simpleName
            }.isSuccess
        }

    suspend fun sendMessage(
        context: Context,
        peerEmail: String,
        text: String,
        sticker: Boolean,
        scheduledAt: Long,
        mediaType: String = "",
        mediaBase64: String = "",
        mime: String = "",
        durationMs: Long = 0L,
        replyTo: String = "",
        forwarded: Boolean = false,
    ): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val type = mediaType.ifBlank { if (sticker) "sticker" else "text" }
                val payload = JSONObject()
                    .put("type", type)
                    .put("text", text)
                if (mediaBase64.isNotBlank()) payload.put("data", mediaBase64)
                if (mime.isNotBlank()) payload.put("mime", mime)
                if (durationMs > 0L) payload.put("durationMs", durationMs)
                if (replyTo.isNotBlank()) payload.put("replyTo", replyTo)
                if (forwarded) payload.put("forwarded", true)
                ChatApi.send(context, peerEmail, payload.toString(), scheduledAt)
            }.onFailure {
                lastError = it.message ?: it.javaClass.simpleName
            }.onSuccess {
                lastError = ""
            }.getOrNull()
        }

    suspend fun sendReaction(
        context: Context,
        peerEmail: String,
        targetRemoteId: String,
        emoji: String,
    ) {
        if (peerEmail.isBlank() || targetRemoteId.isBlank()) return
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject()
                    .put("type", "reaction")
                    .put("text", emoji)
                    .put("replyTo", targetRemoteId)
                ChatApi.send(context, peerEmail, payload.toString(), 0L)
            }
        }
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

    @Suppress("CyclomaticComplexMethod")
    private val pickupMutex = kotlinx.coroutines.sync.Mutex()

    suspend fun pickup(context: Context): Int = pickupMutex.withLock { pickupInner(context) }

    @Suppress("CyclomaticComplexMethod")
    private suspend fun pickupInner(context: Context): Int =
        withContext(Dispatchers.IO) {
            runCatching { syncRequests(context) }
            val (session, records) = runCatching { ChatApi.incoming(context) }
                .onFailure {
                    android.util.Log.w("ChatSync", "pickup failed", it)
                }.getOrElse { return@withContext 0 }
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
                if (ChatLockStore.requestState(context, senderEmail) != "accepted") continue
                if (scheduledAt > now) continue
                val peerKey = keys.getOrPut(senderEmail) {
                    runCatching { ChatApi.fetchPublicKey(context, senderEmail) }.getOrDefault("")
                }
                val plain = runCatching {
                    ChatCrypto.decrypt(context, peerKey, obj.optString("ciphertext"), obj.optString("iv"))
                }.getOrNull() ?: continue
                val payload = runCatching { JSONObject(plain) }.getOrNull()
                val text = payload?.optString("text").orEmpty()
                val type = payload?.optString("type").orEmpty()
                val data = payload?.optString("data").orEmpty()
                if (type == "reaction") {
                    seen += id
                    runCatching { ChatApi.markDelivered(context, id) }
                    val targetRemoteId = payload?.optString("replyTo").orEmpty()
                    if (targetRemoteId.isNotBlank() && text.isNotBlank()) {
                        val vault = ChatVault.load(context)
                        if (vault.any { it.remoteId == targetRemoteId }) {
                            ChatVault.save(
                                context,
                                vault.map { if (it.remoteId == targetRemoteId) it.copy(reaction = text) else it },
                            )
                        }
                    }
                    continue
                }
                val mediaType = if (type == "image" || type == "voice" || type == "video") type else ""
                if (text.isBlank() && data.isBlank()) continue
                seen += id
                runCatching { ChatApi.markDelivered(context, id) }
                newMessages += ChatMessage(
                    id = id,
                    text = text,
                    ts = if (createdMs > 0) createdMs else now,
                    mine = false,
                    sticker = type == "sticker",
                    peer = senderEmail,
                    remoteId = id,
                    mediaType = mediaType,
                    mediaBase64 = data,
                    mime = payload?.optString("mime").orEmpty(),
                    durationMs = payload?.optLong("durationMs", 0L) ?: 0L,
                    replyToText = payload?.optString("replyTo").orEmpty(),
                    forwarded = payload?.optBoolean("forwarded", false) ?: false,
                )
            }
            if (newMessages.isNotEmpty()) {
                val existing = ChatVault.load(context)
                val merged = existing + newMessages.filter { n -> existing.none { it.id == n.id } }
                ChatVault.save(context, merged)
                newMessages.forEach { last ->
                    if (ChatLockStore.isMuted(context, last.peer)) return@forEach
                    val preview = when (last.mediaType) {
                        "image" -> "Photo"
                        "video" -> "Video"
                        "voice" -> "Voice note"
                        "sticker" -> "Sticker"
                        else -> last.text
                    }
                    PrivateChatNotifier.post(context, last.peer, preview)
                }
            }
            prefs.edit { putStringSet(KEY_SEEN, seen) }
            runCatching {
                val delivered = ChatApi.deliveredIds(context)
                if (delivered.isNotEmpty()) {
                    val vault = ChatVault.load(context)
                    if (vault.any { it.mine && !it.delivered && it.remoteId in delivered }) {
                        ChatVault.save(
                            context,
                            vault.map { if (it.mine && it.remoteId in delivered) it.copy(delivered = true) else it },
                        )
                    }
                }
            }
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
                PrivateChatNotifier.clear(context)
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
        if (intent.action == Intent.ACTION_SCREEN_OFF) {
            ChatLockStore.lock(context)
            PrivateChatNotifier.applyLockToNotification(context)
        }
    }
}

class ChatLockExpiryWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        if (!ChatLockStore.isUnlocked(applicationContext)) {
            ChatLockStore.lock(applicationContext)
            PrivateChatNotifier.applyLockToNotification(applicationContext)
        }
        return Result.success()
    }

    companion object {
        const val WORK_NAME = "equilux_chat_lock_expiry"

        fun schedule(
            context: Context,
            delayMs: Long,
        ) {
            val request = OneTimeWorkRequestBuilder<ChatLockExpiryWorker>()
                .setInitialDelay(delayMs.coerceAtLeast(1000L), TimeUnit.MILLISECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)
        }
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

internal object ChatRealtime {
    @Volatile
    private var started = false

    fun start(context: Context) {
        if (started) return
        started = true
        val appContext = context.applicationContext
        kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
            while (true) {
                val session = ChatApi.realtimeSession(appContext)
                if (session == null) {
                    delay(15000)
                    continue
                }
                runCatching { connect(appContext, session) }
                delay(4000)
            }
        }
    }

    @Suppress("NestedBlockDepth")
    private suspend fun connect(
        context: Context,
        session: ChatSession,
    ) {
        val conn = (URL(session.baseUrl + "/api/realtime").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 0
            setRequestProperty("Authorization", session.token)
            setRequestProperty("Accept", "text/event-stream")
            setRequestProperty("User-Agent", "Equilux/${com.equilux.app.BuildConfig.VERSION_NAME}")
        }
        try {
            conn.inputStream.bufferedReader().use { reader ->
                var event = ""
                val data = StringBuilder()
                while (true) {
                    val line = reader.readLine() ?: break
                    when {
                        line.isEmpty() -> {
                            if (data.isNotBlank()) {
                                val payload = data.toString().trim()
                                if (event == "PB_CONNECT") {
                                    val clientId = runCatching {
                                        JSONObject(
                                            payload,
                                        ).optString("clientId")
                                    }.getOrDefault("")
                                    if (clientId.isNotBlank()) subscribe(session, clientId)
                                } else if (event.startsWith("chat_messages") || event.startsWith("chat_requests")) {
                                    kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
                                        runCatching { ChatSync.pickup(context) }
                                    }
                                }
                            }
                            event = ""
                            data.setLength(0)
                        }

                        line.startsWith("event:") -> {
                            event = line.removePrefix("event:").trim()
                        }

                        line.startsWith("data:") -> {
                            if (data.isNotEmpty()) data.append('\n')
                            data.append(line.removePrefix("data:").trim())
                        }
                    }
                }
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun subscribe(
        session: ChatSession,
        clientId: String,
    ) {
        val body = JSONObject()
            .put("clientId", clientId)
            .put("subscriptions", org.json.JSONArray(listOf("chat_messages/*", "chat_requests/*")))
            .toString()
        val conn = (URL(session.baseUrl + "/api/realtime").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 10000
            readTimeout = 10000
            setRequestProperty("Authorization", session.token)
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("User-Agent", "Equilux/${com.equilux.app.BuildConfig.VERSION_NAME}")
        }
        try {
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            conn.responseCode
        } finally {
            conn.disconnect()
        }
    }
}
