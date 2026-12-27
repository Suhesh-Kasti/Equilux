@file:Suppress(
    "LongMethod",
    "TooGenericExceptionCaught",
    "CyclomaticComplexMethod",
    "TooManyFunctions",
    "MagicNumber",
    "ReturnCount",
    "MaxLineLength",
    "LongParameterList",
)

package com.equilux.app.feature.settings

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.equilux.app.R
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.scene.EqCompanionStyle
import com.equilux.core.design.scene.LumiMood
import com.equilux.core.design.surface.eqGlassSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class ThreadSummary(
    val peer: String,
    val alias: String,
    val preview: String,
    val lastTs: Long,
    val pending: Boolean,
)

@Composable
fun PrivateChatDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = LocalEqColors.current
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    var messages by remember { mutableStateOf(ChatVault.load(context)) }
    var input by rememberSaveable { mutableStateOf("") }
    var activePeer by rememberSaveable { mutableStateOf("") }
    var newChatMode by rememberSaveable { mutableStateOf(false) }
    var peer by rememberSaveable { mutableStateOf("") }
    var alias by rememberSaveable { mutableStateOf("") }
    var requestState by rememberSaveable { mutableStateOf("") }
    var incomingRequests by remember { mutableStateOf(ChatLockStore.incomingRequests(context)) }
    var showContact by rememberSaveable { mutableStateOf(false) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedId by rememberSaveable { mutableStateOf("") }
    var menuMessageId by rememberSaveable { mutableStateOf("") }
    var editId by rememberSaveable { mutableStateOf("") }
    var editText by rememberSaveable { mutableStateOf("") }
    var replyToId by rememberSaveable { mutableStateOf("") }
    var scheduleText by rememberSaveable { mutableStateOf("") }
    var scheduleOpen by rememberSaveable { mutableStateOf(false) }
    var emojiOpen by rememberSaveable { mutableStateOf(false) }
    var emojiTab by rememberSaveable { mutableStateOf("Emoji") }
    var attachOpen by rememberSaveable { mutableStateOf(false) }
    var notice by rememberSaveable { mutableStateOf("") }
    var viewer by remember { mutableStateOf<ChatMessage?>(null) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recFile by remember { mutableStateOf<File?>(null) }
    var recStarted by remember { mutableStateOf(0L) }
    var recording by remember { mutableStateOf(false) }

    fun persistLocal(next: List<ChatMessage>) {
        messages = next
        ChatVault.save(context, next)
    }

    fun updateRemoteId(
        localId: String,
        remoteId: String,
    ) {
        val current = ChatVault.load(context).map { if (it.id == localId) it.copy(remoteId = remoteId) else it }
        ChatVault.save(context, current)
        messages = current
    }

    fun refreshRequests() {
        requestState = if (activePeer.isNotBlank()) ChatLockStore.requestState(context, activePeer) else requestState
        incomingRequests = ChatLockStore.incomingRequests(context)
    }

    fun enterThread(email: String) {
        activePeer = email
        peer = email
        alias = ChatLockStore.aliasFor(context, email)
        requestState = ChatLockStore.requestState(context, email)
        showContact = false
        newChatMode = false
        searchOpen = false
        query = ""
        selectedId = ""
        menuMessageId = ""
        editId = ""
        replyToId = ""
        input = ""
        emojiOpen = false
        attachOpen = false
        scheduleOpen = false
        notice = ""
    }

    fun goList() {
        activePeer = ""
        peer = ""
        alias = ""
        requestState = ""
        showContact = false
        newChatMode = false
        searchOpen = false
        query = ""
        selectedId = ""
        menuMessageId = ""
        editId = ""
        replyToId = ""
        emojiOpen = false
        attachOpen = false
        notice = ""
        refreshRequests()
    }

    fun sendChatRequest() {
        if (!peer.contains("@")) {
            notice = "Enter a valid account email."
            return
        }
        scope.launch {
            val ok = ChatSync.sendRequest(context, peer)
            refreshRequests()
            notice = if (ok) "Chat request sent. Waiting for acceptance." else "Request failed. Check connection."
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
                    if (activePeer.isBlank()) {
                        activePeer = email
                        newChatMode = false
                        showContact = false
                    }
                }
            } else {
                notice = "Could not update request. Try again."
            }
            refreshRequests()
            if (ChatLockStore.requestState(context, peer) == "accepted") showContact = false
        }
    }

    fun replySnippet(): String {
        val target = messages.firstOrNull { it.id == replyToId } ?: return ""
        replyToId = ""
        return messagePreview(target).take(90)
    }

    fun sendMedia(
        msg: ChatMessage,
        data: String,
        mime: String,
    ) {
        if (msg.peer.isBlank()) {
            notice = "Saved locally."
            return
        }
        if (ChatLockStore.requestState(context, msg.peer) != "accepted") {
            notice = "Chat request must be accepted first."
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
                replyTo = msg.replyToText,
            )
            if (remoteId != null) {
                updateRemoteId(msg.id, remoteId)
                notice = ""
            } else {
                notice = "Send failed. Check connection or sign in again."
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
        val data = runCatching {
            android.util.Base64.encodeToString(
                file.readBytes(),
                android.util.Base64.NO_WRAP,
            )
        }.getOrNull()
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
            peer = activePeer,
            mediaType = "voice",
            mediaBase64 = data,
            mime = "audio/mp4",
            durationMs = duration,
            replyToText = replySnippet(),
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

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startVoice() else notice = "Microphone permission is required for voice notes."
    }

    fun requestVoice() {
        if (recording) {
            finishVoice()
        } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            startVoice()
        } else {
            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val imageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null && activePeer.isNotBlank()) {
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
                    peer = activePeer,
                    mediaType = "image",
                    mediaBase64 = data,
                    mime = "image/jpeg",
                    replyToText = replySnippet(),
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
        if (uri != null && activePeer.isNotBlank()) {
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
                    peer = activePeer,
                    mediaType = "video",
                    mediaBase64 = data,
                    mime = "video/mp4",
                    replyToText = replySnippet(),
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
        if (activePeer.isBlank()) return
        if (ChatLockStore.requestState(context, activePeer) != "accepted") {
            notice = "Chat request must be accepted first."
            showContact = true
            return
        }
        val msg = ChatMessage(
            id = java.util.UUID
                .randomUUID()
                .toString(),
            text = sticker,
            ts = System.currentTimeMillis(),
            sticker = true,
            peer = activePeer,
            replyToText = replySnippet(),
        )
        persistLocal(messages + msg)
        ChatLockStore.touch(context)
        emojiOpen = false
        scope.launch {
            val remoteId = ChatSync.sendMessage(
                context = context,
                peerEmail = activePeer,
                text = sticker,
                sticker = true,
                scheduledAt = 0L,
                replyTo = msg.replyToText,
            )
            if (remoteId != null) {
                updateRemoteId(msg.id, remoteId)
            } else {
                notice = "Send failed. Check connection or sign in again."
            }
        }
    }

    fun openThreadMedia(message: ChatMessage) {
        if (!message.deletedForBoth) viewer = message
    }

    LaunchedEffect(Unit) {
        ChatSyncWorker.syncNow(context)
        runCatching { ChatSync.syncRequests(context) }
        runCatching { ChatSync.pickup(context) }
        messages = ChatVault.load(context)
        refreshRequests()
        PrivateChatNotifier.clear(context)
    }
    LaunchedEffect(activePeer) {
        if (activePeer.isNotBlank()) PrivateChatNotifier.clear(context)
    }
    LaunchedEffect(notice) {
        if (notice.isNotBlank()) {
            delay(3500)
            notice = ""
        }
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
                                replyTo = m.replyToText,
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

    val inThread = activePeer.isNotBlank() && !newChatMode
    val visible = messages.filter { m ->
        m.peer == activePeer &&
            m.scheduledAt == 0L &&
            (query.isBlank() || messagePreview(m).contains(query, ignoreCase = true))
    }
    LaunchedEffect(visible.size, activePeer) {
        if (inThread && visible.isNotEmpty()) runCatching { listState.animateScrollToItem(visible.lastIndex + 3) }
    }
    LaunchedEffect(visible.size, activePeer) {
        if (inThread) PrivateChatNotifier.clear(context)
    }
    val replyTarget = messages.firstOrNull { it.id == replyToId }
    val peerSet = ChatLockStore.allPeers(context) + messages.map { it.peer }.filter { it.isNotBlank() }
    val threads = peerSet
        .map { email ->
            val msgs = messages.filter { it.peer == email && it.scheduledAt == 0L }
            val last = msgs.maxByOrNull { it.ts }
            val state = ChatLockStore.requestState(context, email)
            ThreadSummary(
                peer = email,
                alias = ChatLockStore.aliasFor(context, email),
                preview = when {
                    last != null -> messagePreview(last)
                    state == "pending_in" -> "Wants to chat with you"
                    state == "pending_out" -> "Request sent"
                    state == "accepted" -> "Start the conversation"
                    else -> "No messages yet"
                },
                lastTs = last?.ts ?: 0L,
                pending = state == "pending_in" || state == "pending_out",
            )
        }.filter { query.isBlank() || it.alias.contains(query, true) || it.preview.contains(query, true) }
        .sortedByDescending { it.lastTs }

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
                    if (!inThread && !newChatMode) {
                        ChatHeader(
                            title = "Chats",
                            subtitle = "End-to-end encrypted",
                            onBack = onDismiss,
                            onSearch = {
                                searchOpen = !searchOpen
                                if (!searchOpen) query = ""
                            },
                            onEdit = null,
                            onNew = {
                                newChatMode = true
                                activePeer = ""
                                peer = ""
                                alias = ""
                                requestState = ""
                                showContact = false
                                selectedId = ""
                                query = ""
                                notice = ""
                            },
                            searchOpen = searchOpen,
                        )
                        if (searchOpen) {
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it.take(100) },
                                placeholder = { Text("Search") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = 12.dp,
                                        vertical = 4.dp,
                                    ).testTag("chat_search"),
                                singleLine = true,
                                shape = RoundedCornerShape(24.dp),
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
                            modifier = Modifier.weight(1f).fillMaxWidth().testTag("chat_list"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (threads.isEmpty()) {
                                item { EmptyChatsCard() }
                            } else {
                                items(threads, key = { it.peer }) { thread ->
                                    ThreadCard(thread = thread, onClick = { enterThread(thread.peer) })
                                }
                            }
                        }
                    } else {
                        val headerTitle = if (newChatMode) "New chat" else alias.ifBlank { "Chat" }
                        ChatHeader(
                            title = headerTitle,
                            subtitle = if (newChatMode) "Add a contact email" else "End-to-end encrypted",
                            onBack = {
                                if (newChatMode) {
                                    newChatMode = false
                                    showContact = false
                                } else {
                                    goList()
                                }
                            },
                            onSearch = {
                                searchOpen = !searchOpen
                                if (!searchOpen) query = ""
                            },
                            onEdit = { showContact = !showContact },
                            onNew = null,
                            searchOpen = searchOpen,
                        )
                        if (searchOpen) {
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it.take(100) },
                                placeholder = { Text("Search in chat") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = 12.dp,
                                        vertical = 4.dp,
                                    ).testTag("chat_search"),
                                singleLine = true,
                                shape = RoundedCornerShape(24.dp),
                            )
                        }
                        AnimatedVisibility(
                            visible = showContact || newChatMode,
                            enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                            exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
                        ) {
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
                                        val target = peer.trim().lowercase()
                                        ChatLockStore.setPeerEmail(context, target)
                                        ChatLockStore.setAlias(context, target, alias)
                                        peer = target
                                        activePeer = target
                                        newChatMode = false
                                        refreshRequests()
                                        showContact = ChatLockStore.requestState(context, target) != "accepted"
                                        notice = if (showContact) "Contact saved. Send a chat request to start." else ""
                                    }
                                },
                                onSendRequest = { sendChatRequest() },
                                onAccept = { respondToRequest(peer, true) },
                                onReject = { respondToRequest(peer, false) },
                            )
                        }
                        AnimatedVisibility(
                            visible = notice.isNotBlank(),
                            enter = fadeIn(tween(150)),
                            exit = fadeOut(tween(150)),
                        ) {
                            Text(
                                text = notice,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.ink.copy(alpha = 0.8f),
                                modifier = Modifier
                                    .padding(horizontal = 16.dp, vertical = 2.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.chip.copy(alpha = 0.86f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .testTag("chat_notice"),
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
                                        selected = menuMessageId == message.id,
                                        onSelect = {
                                            menuMessageId = if (menuMessageId ==
                                                message.id
                                            ) {
                                                ""
                                            } else {
                                                message.id
                                            }
                                        },
                                        onReply = {
                                            replyToId = message.id
                                            menuMessageId = ""
                                            notice = ""
                                        },
                                        onOpenMedia = { openThreadMedia(message) },
                                        onReaction = { emoji ->
                                            val nextReaction = if (message.reaction == emoji) "" else emoji
                                            persistLocal(
                                                messages.map {
                                                    if (it.id ==
                                                        message.id
                                                    ) {
                                                        it.copy(reaction = nextReaction)
                                                    } else {
                                                        it
                                                    }
                                                },
                                            )
                                            menuMessageId = ""
                                            if (message.remoteId.isNotBlank() && activePeer.isNotBlank()) {
                                                scope.launch {
                                                    ChatSync.sendReaction(
                                                        context,
                                                        activePeer,
                                                        message.remoteId,
                                                        nextReaction,
                                                    )
                                                }
                                            }
                                        },
                                        onEdit = {
                                            if (System.currentTimeMillis() - message.ts > 15 * 60 * 1000L) {
                                                notice = "Edit window closed (15 minutes)."
                                            } else {
                                                editId = message.id
                                                editText = message.text
                                            }
                                            menuMessageId = ""
                                        },
                                        onDeleteMe = {
                                            persistLocal(messages.filterNot { it.id == message.id })
                                            if (replyToId == message.id) replyToId = ""
                                            menuMessageId = ""
                                        },
                                        onDeleteBoth = {
                                            if (message.remoteId.isNotBlank()) {
                                                scope.launch { ChatSync.deleteRemote(context, message.remoteId) }
                                            }
                                            persistLocal(
                                                messages.map {
                                                    if (it.id == message.id) {
                                                        it.copy(
                                                            deletedForBoth = true,
                                                            text = "",
                                                            editedAt = 0L,
                                                            replyToText = "",
                                                        )
                                                    } else {
                                                        it
                                                    }
                                                },
                                            )
                                            menuMessageId = ""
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
                        AnimatedVisibility(
                            visible = replyTarget != null,
                            enter =
                                expandVertically(tween(160)) + fadeIn(tween(140)),
                            exit =
                                shrinkVertically(tween(140)) + fadeOut(tween(100)),
                        ) {
                            if (replyTarget != null) {
                                ReplyBar(target = replyTarget, onCancel = { replyToId = "" })
                            }
                        }
                        AnimatedVisibility(
                            visible = scheduleOpen,
                            enter = expandVertically(tween(160)),
                            exit = shrinkVertically(tween(140)),
                        ) {
                            OutlinedTextField(
                                value = scheduleText,
                                onValueChange = { scheduleText = it.filter(Char::isDigit).take(3) },
                                placeholder = { Text(stringResource(R.string.chat_schedule_min)) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = 12.dp,
                                        vertical = 4.dp,
                                    ).testTag("chat_schedule_minutes"),
                                singleLine = true,
                                shape = RoundedCornerShape(18.dp),
                            )
                        }
                        AnimatedVisibility(
                            visible = attachOpen,
                            enter = slideInVertically(tween(180)) { it / 3 } + fadeIn(tween(140)),
                            exit = slideOutVertically(tween(140)) { it / 3 } + fadeOut(tween(100)),
                        ) {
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
                                if (ChatLockStore.requestState(context, activePeer) != "accepted") {
                                    notice = "Send a chat request first; chat unlocks after it is accepted."
                                    showContact = true
                                } else {
                                    val minutes = if (scheduleOpen) {
                                        scheduleText.toIntOrNull()?.coerceIn(
                                            1,
                                            1440,
                                        )
                                    } else {
                                        null
                                    }
                                    val now = System.currentTimeMillis()
                                    val textToSend = input.trim()
                                    val replyText = replySnippet()
                                    val message = ChatMessage(
                                        id = java.util.UUID
                                            .randomUUID()
                                            .toString(),
                                        text = textToSend,
                                        ts = if (minutes != null) 0L else now,
                                        scheduledAt = if (minutes != null) now + minutes * 60_000L else 0L,
                                        peer = activePeer,
                                        replyToText = replyText,
                                    )
                                    persistLocal(messages + message)
                                    input = ""
                                    scheduleText = ""
                                    scheduleOpen = false
                                    emojiOpen = false
                                    ChatLockStore.touch(context)
                                    if (minutes != null) notice = "Message scheduled in $minutes min."
                                    if (minutes == null) {
                                        scope.launch {
                                            val remoteId = ChatSync.sendMessage(
                                                context = context,
                                                peerEmail = activePeer,
                                                text = textToSend,
                                                sticker = false,
                                                scheduledAt = 0L,
                                                replyTo = replyText,
                                            )
                                            if (remoteId != null) {
                                                updateRemoteId(message.id, remoteId)
                                                notice = ""
                                            } else {
                                                notice = "Send failed. Check connection or sign in again."
                                            }
                                        }
                                    }
                                }
                            },
                        )
                        AnimatedVisibility(
                            visible = emojiOpen,
                            enter = slideInVertically(tween(220)) { it } + fadeIn(tween(150)),
                            exit = slideOutVertically(tween(180)) { it } + fadeOut(tween(120)),
                        ) {
                            EmojiPanel(
                                tab = emojiTab,
                                onTab = { emojiTab = it },
                                onEmoji = { sticker -> sendSticker(sticker) },
                                onClose = { emojiOpen = false },
                            )
                        }
                    }
                }
            }
        }
    }
    viewer?.let { message ->
        MediaViewer(message = message, onDismiss = { viewer = null })
    }
}

@Composable
private fun ThreadCard(
    thread: ThreadSummary,
    onClick: () -> Unit,
) {
    val colors = LocalEqColors.current
    val name = thread.alias.ifBlank { "Unnamed chat" }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .eqGlassSurface(shape = RoundedCornerShape(24.dp), elevated = true)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("chat_thread_${thread.peer}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.size(48.dp).clip(CircleShape).background(colors.accentContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                name.take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.ink,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = thread.preview,
                style = MaterialTheme.typography.bodySmall,
                color = if (thread.pending) colors.accent else colors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (thread.lastTs > 0) {
            Text(
                text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(thread.lastTs)),
                style = MaterialTheme.typography.labelSmall,
                color = colors.secondaryText,
            )
        }
    }
}

@Composable
private fun EmptyChatsCard() {
    val colors = LocalEqColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .eqGlassSurface(shape = RoundedCornerShape(24.dp), elevated = true)
            .clip(RoundedCornerShape(24.dp))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            "No chats yet",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.ink,
        )
        Text(
            "Tap + to add a contact by account email and set the name only you see.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText,
        )
    }
}

@Composable
private fun ReplyBar(
    target: ChatMessage,
    onCancel: () -> Unit,
) {
    val colors = LocalEqColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 2.dp)
            .eqGlassSurface(shape = RoundedCornerShape(18.dp), elevated = false)
            .clip(RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("chat_reply_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(width = 3.dp, height = 28.dp).clip(RoundedCornerShape(2.dp)).background(colors.accent))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "Reply to ${if (target.mine) "you" else "contact"}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.accent,
            )
            Text(
                messagePreview(target),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onCancel, modifier = Modifier.size(32.dp).testTag("chat_reply_cancel")) {
            Icon(
                EqIcons.Close,
                contentDescription = "Cancel reply",
                tint = colors.secondaryText,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun ChatHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    onSearch: () -> Unit,
    onEdit: (() -> Unit)?,
    onNew: (() -> Unit)?,
    searchOpen: Boolean,
) {
    val colors = LocalEqColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp).testTag("chat_top_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(
                    46.dp,
                ).eqGlassSurface(shape = CircleShape, elevated = true)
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
                .weight(
                    1f,
                ).eqGlassSurface(
                    shape = RoundedCornerShape(28.dp),
                    elevated = true,
                ).clip(RoundedCornerShape(28.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                Modifier.size(38.dp).clip(CircleShape).background(colors.accentContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    title.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.ink,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("chat_title"),
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(
            modifier = Modifier
                .eqGlassSurface(
                    shape = RoundedCornerShape(28.dp),
                    elevated = true,
                ).clip(RoundedCornerShape(28.dp))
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
            if (onEdit != null) {
                IconButton(onClick = onEdit, modifier = Modifier.testTag("chat_contact_toggle")) {
                    Icon(
                        EqIcons.Edit,
                        contentDescription = "Edit contact",
                        tint = colors.ink,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
            if (onNew != null) {
                IconButton(onClick = onNew, modifier = Modifier.testTag("chat_new")) {
                    Icon(
                        EqIcons.Add,
                        contentDescription = "New chat",
                        tint = colors.ink,
                        modifier = Modifier.size(23.dp),
                    )
                }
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
                when ((row * 7 + col * 3) % 6) {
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
                .clip(
                    RoundedCornerShape(16.dp),
                ).background(
                    colors.chip.copy(alpha = 0.86f),
                ).padding(horizontal = 12.dp, vertical = 5.dp)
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
    val sendScale by animateFloatAsState(
        if (input.isNotBlank() ||
            recording
        ) {
            1f
        } else {
            0.9f
        },
        tween(160),
        label = "sendScale",
    )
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
                        Text("Message", style = MaterialTheme.typography.bodyLarge, color = colors.secondaryText)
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
                    .size(
                        44.dp,
                    ).scale(
                        sendScale,
                    ).clip(CircleShape)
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
                    .size(
                        44.dp,
                    ).scale(
                        sendScale,
                    ).clip(
                        CircleShape,
                    ).background(
                        colors.accent,
                    ).clickable(
                        onClick = if (recording) onMic else onSend,
                    ).testTag(if (recording) "chat_voice_toggle" else "chat_send"),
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
            .clickable(
                onClick = onClick,
            ).padding(horizontal = 16.dp, vertical = 10.dp)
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
    onClose: () -> Unit,
) {
    val colors = LocalEqColors.current
    var companionStyle by rememberSaveable { mutableStateOf(EqCompanionStyle.BAKHRI.name) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(310.dp)
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(colors.chip.copy(alpha = 0.95f))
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
                                .clip(
                                    CircleShape,
                                ).clickable { onEmoji(emoji) }
                                .padding(6.dp)
                                .testTag("chat_sticker_emoji"),
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        EqCompanionStyle.entries.forEach { style ->
                            PillChip(
                                text = style.name.lowercase().replaceFirstChar { it.uppercase() },
                                selected = companionStyle == style.name,
                                onClick = { companionStyle = style.name },
                                modifier = Modifier.testTag("chat_companion_style_${style.name}"),
                            )
                        }
                    }
                    val style = EqCompanionStyle.valueOf(companionStyle)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        listOf(
                            LumiMood.HAPPY to "Smile",
                            LumiMood.HOP to "Hop",
                            LumiMood.IDLE to "Chill",
                            LumiMood.DRINK to "Drink",
                            LumiMood.SLEEPY to "Sleepy",
                        ).forEach { (mood, label) ->
                            var tapPlay by remember(companionStyle, mood) { mutableStateOf(0) }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(colors.background.copy(alpha = 0.25f))
                                    .clickable {
                                        tapPlay++
                                        onEmoji(companionStickerKey(style, mood))
                                    }.padding(6.dp)
                                    .testTag("chat_companion_${style.name}_${mood.name}"),
                            ) {
                                CompanionStickerVisual(
                                    style = style,
                                    mood = mood,
                                    play = if (tapPlay == 0) 1 else tapPlay,
                                    modifier = Modifier.size(76.dp),
                                )
                                Text(label, style = MaterialTheme.typography.labelSmall, color = colors.ink)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        stickerItems.forEach { sticker ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        onEmoji(sticker.key)
                                    }.padding(4.dp)
                                    .testTag("chat_sticker_${sticker.key}"),
                            ) {
                                StickerArt(sticker, 46.dp)
                                Text(
                                    sticker.key.replaceFirstChar {
                                        it.uppercase()
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.secondaryText,
                                )
                            }
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf("Emoji", "Stickers").forEach { item ->
                PillChip(
                    text = item,
                    selected = tab == item,
                    onClick = { onTab(item) },
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            PillChip(text = "Close", onClick = onClose, modifier = Modifier.padding(horizontal = 4.dp))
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
            PillChip(text = "Save", selected = true, onClick = onSave, modifier = Modifier.testTag("chat_contact_save"))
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
                statusText,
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
            "Only the name you set is shown in chat lists and headers; the account email stays private.",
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
