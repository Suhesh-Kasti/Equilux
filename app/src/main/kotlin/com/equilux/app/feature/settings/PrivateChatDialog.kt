@file:Suppress("LongMethod", "TooGenericExceptionCaught", "CyclomaticComplexMethod")

package com.equilux.app.feature.settings

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.edit
import com.equilux.app.R
import com.equilux.core.design.components.EqTopBar
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.components.PrimaryPillButton
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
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
                    .put("remoteId", m.remoteId),
            )
        }
        runCatching {
            context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit {
                putString(KEY_DATA, encrypt(array.toString()))
            }
        }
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

@Composable
fun PrivateChatDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val colors = LocalEqColors.current
    var messages by remember { mutableStateOf<List<ChatMessage>>(ChatVault.load(context)) }
    var input by rememberSaveable { mutableStateOf("") }
    var selectedId by rememberSaveable { mutableStateOf("") }
    var editId by rememberSaveable { mutableStateOf("") }
    var editText by rememberSaveable { mutableStateOf("") }
    var scheduleText by rememberSaveable { mutableStateOf("") }
    var notice by rememberSaveable { mutableStateOf("") }
    var peer by rememberSaveable { mutableStateOf(ChatLockStore.peerEmail(context)) }

    LaunchedEffect(Unit) {
        ChatSyncWorker.syncNow(context)
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            if (!ChatLockStore.isUnlocked(context)) {
                onDismiss()
                break
            }
        }
    }

    fun reload() {
        messages = ChatVault.load(context)
    }

    fun persist(next: List<ChatMessage>) {
        messages = next
        ChatVault.save(context, next)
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
                            val remoteId = ChatSync.sendMessage(context, m.peer, m.text, m.sticker, 0L)
                            if (remoteId != null) {
                                val current = ChatVault.load(context).map {
                                    if (it.id ==
                                        m.id
                                    ) {
                                        it.copy(remoteId = remoteId)
                                    } else {
                                        it
                                    }
                                }
                                ChatVault.save(context, current)
                                messages = current
                            }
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
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
            Column(modifier = Modifier.fillMaxSize()) {
                EqTopBar(
                    title = stringResource(R.string.chat_title),
                    onBack = onDismiss,
                    modifier = Modifier.testTag("chat_top_bar"),
                )
                OutlinedTextField(
                    value = peer,
                    onValueChange = {
                        peer = it.trim().lowercase().take(320)
                        ChatLockStore.setPeerEmail(context, peer)
                    },
                    label = { Text("Chat with account email") },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = EqSpacing.page).testTag("chat_peer_email"),
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                )
                Text(
                    text = stringResource(R.string.chat_encryption_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText,
                    modifier = Modifier.padding(horizontal = EqSpacing.page),
                )
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth().testTag("chat_screen"),
                    contentPadding = PaddingValues(EqSpacing.page),
                    verticalArrangement = Arrangement.spacedBy(EqSpacing.xs),
                ) {
                    items(messages.filter { it.scheduledAt == 0L }, key = { it.id }) { message ->
                        ChatBubble(
                            message = message,
                            selected = selectedId == message.id,
                            onSelect = { selectedId = if (selectedId == message.id) "" else message.id },
                        )
                        if (selectedId == message.id && message.deletedForBoth.not()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
                                PillChip(
                                    text = stringResource(R.string.chat_edit),
                                    onClick = {
                                        if (System.currentTimeMillis() - message.ts > 15 * 60 * 1000L) {
                                            notice = "Edit window closed (15 minutes)."
                                        } else {
                                            editId = message.id
                                            editText = message.text
                                            notice = ""
                                        }
                                    },
                                    modifier = Modifier.testTag("chat_edit"),
                                )
                                PillChip(
                                    text = stringResource(R.string.chat_delete_me),
                                    onClick = {
                                        persist(messages.filterNot { it.id == message.id })
                                        selectedId = ""
                                    },
                                    modifier = Modifier.testTag("chat_delete_me"),
                                )
                                PillChip(
                                    text = stringResource(R.string.chat_delete_both),
                                    onClick = {
                                        if (message.remoteId.isNotBlank()) {
                                            scope.launch {
                                                ChatSync.deleteRemote(
                                                    context,
                                                    message.remoteId,
                                                )
                                            }
                                        }
                                        persist(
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
                                    modifier = Modifier.testTag("chat_delete_both"),
                                )
                            }
                        }
                    }
                }
                if (editId.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = EqSpacing.page, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = editText,
                            onValueChange = { editText = it.take(500) },
                            modifier = Modifier.weight(1f).testTag("chat_edit_field"),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                        )
                        PillChip(
                            text = stringResource(R.string.chat_save_edit),
                            selected = true,
                            onClick = {
                                val editedText = editText.trim()
                                persist(
                                    messages.map {
                                        if (it.id == editId) {
                                            it.copy(text = editedText, editedAt = System.currentTimeMillis())
                                        } else {
                                            it
                                        }
                                    },
                                )
                                val target = messages.firstOrNull { it.id == editId }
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
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = EqSpacing.page),
                    horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
                ) {
                    listOf("heart", "star", "sparkle", "fire").forEach { sticker ->
                        PillChip(
                            text = sticker,
                            onClick = {
                                val msg = ChatMessage(
                                    id = java.util.UUID
                                        .randomUUID()
                                        .toString(),
                                    text = sticker,
                                    ts = System.currentTimeMillis(),
                                    sticker = true,
                                    peer = peer,
                                )
                                persist(messages + msg)
                                ChatLockStore.touch(context)
                                if (peer.isNotBlank()) {
                                    scope.launch {
                                        val remoteId = ChatSync.sendMessage(context, peer, sticker, true, 0L)
                                        if (remoteId != null) {
                                            val current = ChatVault.load(context).map {
                                                if (it.id ==
                                                    msg.id
                                                ) {
                                                    it.copy(remoteId = remoteId)
                                                } else {
                                                    it
                                                }
                                            }
                                            ChatVault.save(context, current)
                                            messages = current
                                        }
                                    }
                                }
                                notice = ""
                            },
                            modifier = Modifier.testTag("chat_sticker_$sticker"),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(EqSpacing.page),
                    horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it.take(1000) },
                        placeholder = { Text(stringResource(R.string.chat_message_hint)) },
                        modifier = Modifier.weight(1f).testTag("chat_input"),
                        maxLines = 3,
                        shape = RoundedCornerShape(18.dp),
                    )
                    OutlinedTextField(
                        value = scheduleText,
                        onValueChange = { scheduleText = it.filter(Char::isDigit).take(3) },
                        placeholder = { Text(stringResource(R.string.chat_schedule_min)) },
                        modifier = Modifier.weight(0.55f).testTag("chat_schedule_minutes"),
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                    )
                }
                if (notice.isNotBlank()) {
                    Text(
                        notice,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.data.warning.deep,
                        modifier = Modifier.padding(horizontal = EqSpacing.page),
                    )
                }
                PrimaryPillButton(
                    text = stringResource(R.string.chat_send),
                    enabled = input.isNotBlank(),
                    onClick = {
                        val minutes = scheduleText.toIntOrNull()?.coerceIn(1, 1440)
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
                        persist(messages + message)
                        input = ""
                        scheduleText = ""
                        ChatLockStore.touch(context)
                        notice = if (minutes != null) "Message scheduled in $minutes min." else ""
                        if (peer.isNotBlank() && minutes == null) {
                            scope.launch {
                                val remoteId = ChatSync.sendMessage(context, peer, textToSend, false, 0L)
                                if (remoteId != null) {
                                    val current = ChatVault.load(context).map {
                                        if (it.id ==
                                            message.id
                                        ) {
                                            it.copy(remoteId = remoteId)
                                        } else {
                                            it
                                        }
                                    }
                                    ChatVault.save(context, current)
                                    messages = current
                                    notice = "Encrypted and sent."
                                } else {
                                    notice = "Saved locally; could not reach the server."
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(EqSpacing.page).testTag("chat_send"),
                )
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val colors = LocalEqColors.current
    val display = when {
        message.deletedForBoth -> stringResource(R.string.chat_deleted_message)
        message.sticker -> message.text.replaceFirstChar { it.uppercase() } + " sticker"
        else -> message.text
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onSelect)
            .eqPanelSurface(shape = RoundedCornerShape(18.dp), tint = if (selected) colors.accentContainer else null)
            .padding(12.dp),
        horizontalAlignment = Alignment.End,
    ) {
        Text(
            text = display,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (message.sticker) FontWeight.Bold else FontWeight.Normal,
            ),
            color = if (message.deletedForBoth) colors.secondaryText else colors.ink,
            modifier = Modifier.testTag("chat_message").padding(bottom = 4.dp),
        )
        Text(
            text = if (message.editedAt > 0) "edited" else "tap for actions",
            style = MaterialTheme.typography.labelSmall,
            color = colors.secondaryText,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}
