@file:Suppress("LongMethod", "TooGenericExceptionCaught", "CyclomaticComplexMethod", "MagicNumber")

package com.equilux.app.feature.settings

import android.media.MediaPlayer
import android.media.PlaybackParams
import android.view.ViewGroup
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.equilux.app.R
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.scene.Companion
import com.equilux.core.design.scene.EqCompanionStyle
import com.equilux.core.design.scene.LumiMood
import com.equilux.core.design.tokens.LocalEqColors
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
internal fun MessageRow(
    message: ChatMessage,
    selected: Boolean,
    onSelect: () -> Unit,
    onReply: () -> Unit,
    onOpenMedia: () -> Unit,
    onReaction: (String) -> Unit,
    onEdit: () -> Unit,
    onDeleteMe: () -> Unit,
    onDeleteBoth: () -> Unit,
    selectionMode: Boolean = false,
    multiSelected: Boolean = false,
    onToggleSelect: () -> Unit = {},
    pinned: Boolean = false,
    onPin: () -> Unit = {},
    onSelectMode: () -> Unit = {},
) {
    val colors = LocalEqColors.current
    val mine = message.mine
    val sticker = if (message.sticker) stickerByKey[message.text] else null
    val companionSticker = if (message.sticker) parseCompanionSticker(message.text) else null
    var companionPlay by remember(message.id) { mutableStateOf(1) }
    val emojiSticker =
        message.sticker && message.mediaType.isBlank() && sticker == null && companionSticker == null &&
            message.text.any { it.code > 127 }
    val state = remember(message.id) { MutableTransitionState(false).apply { targetState = true } }
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        AnimatedVisibility(
            visibleState = state,
            enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 3 } + scaleIn(initialScale = 0.92f),
        ) {
            Column(horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
                val bubbleColor = when {
                    sticker != null || companionSticker != null || emojiSticker -> Color.Transparent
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
                        .widthIn(max = 310.dp)
                        .clip(shape)
                        .background(bubbleColor)
                        .then(
                            if (multiSelected || selected) {
                                Modifier.border(if (multiSelected) 2.dp else 1.5.dp, colors.accent, shape)
                            } else {
                                Modifier
                            },
                        ).combinedClickable(
                            onClick = {
                                when {
                                    selectionMode -> onToggleSelect()
                                    companionSticker != null -> companionPlay++
                                    message.mediaType.isNotBlank() && !message.deletedForBoth -> onOpenMedia()
                                    else -> onReply()
                                }
                            },
                            onLongClick = onSelect,
                        ).padding(if (sticker != null || companionSticker != null || emojiSticker) 4.dp else 8.dp)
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
                    if (selectionMode) {
                        Text(
                            text = if (multiSelected) "Selected" else "Tap to select",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (mine) colors.onAccent.copy(alpha = 0.85f) else colors.accent,
                        )
                    }
                    if (message.forwarded && !message.deletedForBoth) {
                        Text(
                            text = "Forwarded",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (mine) colors.onAccent.copy(alpha = 0.8f) else colors.accent,
                            modifier = Modifier.padding(bottom = 2.dp),
                        )
                    }
                    if (message.replyToText.isNotBlank() && !message.deletedForBoth) {
                        ReplyQuote(message.replyToText, mine)
                    }
                    when {
                        companionSticker != null -> {
                            CompanionStickerVisual(
                                style = companionSticker.first,
                                mood = companionSticker.second,
                                play = companionPlay,
                                modifier = Modifier.size(106.dp).testTag("chat_companion_sticker"),
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.align(Alignment.End),
                            ) {
                                Text(timeLabel, fontSize = 10.sp, color = colors.secondaryText)
                                DeliveryTicks(message, colors.secondaryText)
                            }
                        }

                        sticker != null -> {
                            StickerArt(sticker, 88.dp)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.align(Alignment.End),
                            ) {
                                Text(timeLabel, fontSize = 10.sp, color = colors.secondaryText)
                                DeliveryTicks(message, colors.secondaryText)
                            }
                        }

                        message.deletedForBoth -> {
                            Text(
                                stringResourceSafe(R.string.chat_deleted_message),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (mine) colors.onAccent else colors.secondaryText,
                            )
                            MetaRow(message, metaColor, timeLabel)
                        }

                        message.mediaType.isNotBlank() -> {
                            MediaBubbleContent(message)
                            MetaRow(message, metaColor, timeLabel)
                        }

                        emojiSticker -> {
                            Text(message.text, fontSize = 44.sp, modifier = Modifier.testTag("chat_sticker_bubble"))
                        }

                        else -> {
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
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = textColor,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(top = 3.dp),
                                ) {
                                    if (message.editedAt > 0) Text("edited", fontSize = 10.sp, color = metaColor)
                                    Text(timeLabel, fontSize = 10.sp, color = metaColor)
                                    DeliveryTicks(message, metaColor)
                                }
                            }
                        }
                    }
                    if (message.reaction.isNotBlank() && !message.deletedForBoth) {
                        Text(
                            message.reaction,
                            fontSize = 16.sp,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.chip.copy(alpha = 0.92f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .testTag("chat_reaction"),
                        )
                    }
                }
                AnimatedVisibility(
                    visible = selected && !message.deletedForBoth,
                    enter = fadeIn(tween(140)) + expandVertically(tween(160)),
                ) {
                    MessageActionMenu(
                        message = message,
                        onReaction = onReaction,
                        onEdit = onEdit,
                        onDeleteMe = onDeleteMe,
                        onDeleteBoth = onDeleteBoth,
                        pinned = pinned,
                        onPin = onPin,
                        onSelectMode = onSelectMode,
                    )
                }
            }
        }
    }
}

@Composable
private fun stringResourceSafe(id: Int): String =
    androidx.compose.ui.res
        .stringResource(id)

@Composable
private fun MetaRow(
    message: ChatMessage,
    metaColor: Color,
    timeLabel: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.padding(top = 2.dp),
    ) {
        if (message.editedAt > 0 && !message.deletedForBoth) Text("edited", fontSize = 10.sp, color = metaColor)
        Text(timeLabel, fontSize = 10.sp, color = metaColor)
        DeliveryTicks(message, metaColor)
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
internal fun CompanionStickerVisual(
    style: EqCompanionStyle,
    mood: LumiMood,
    play: Int,
    modifier: Modifier = Modifier,
) {
    val sceneState = com.equilux.core.design.scene
        .rememberLayerSceneState()
    Companion(
        modifier = modifier,
        state = sceneState,
        style = style,
        mood = mood,
        play = play,
    )
}

@Composable
internal fun StickerArt(
    sticker: StickerItem,
    size: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(listOf(sticker.color.copy(alpha = 0.95f), sticker.color.copy(alpha = 0.62f))),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(sticker.icon, contentDescription = sticker.key, tint = Color.White, modifier = Modifier.size(size * 0.52f))
    }
}

@Composable
private fun ReplyQuote(
    text: String,
    mine: Boolean,
) {
    val colors = LocalEqColors.current
    val tint = if (mine) colors.onAccent else colors.accent
    Row(
        modifier = Modifier
            .padding(bottom = 4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background((if (mine) colors.onAccent else colors.ink).copy(alpha = 0.10f))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(3.dp)
                .height(26.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(tint),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (mine) colors.onAccent.copy(alpha = 0.9f) else colors.secondaryText,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MessageActionMenu(
    message: ChatMessage,
    onReaction: (String) -> Unit,
    onEdit: () -> Unit,
    onDeleteMe: () -> Unit,
    onDeleteBoth: () -> Unit,
    pinned: Boolean,
    onPin: () -> Unit,
    onSelectMode: () -> Unit,
) {
    val colors = LocalEqColors.current
    Column(
        modifier = Modifier
            .padding(top = 4.dp, bottom = 6.dp)
            .widthIn(max = 310.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(colors.chip)
            .border(1.dp, colors.hairline, RoundedCornerShape(18.dp))
            .padding(8.dp)
            .testTag("chat_action_menu"),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf(0, 1, 5, 6, 7, 2, 9, 12).map { emojiStickers[it] }.forEach { emoji ->
                Text(
                    emoji,
                    fontSize = 24.sp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onReaction(emoji) }
                        .padding(horizontal = 5.dp, vertical = 3.dp)
                        .testTag("chat_reaction_option"),
                )
            }
        }
        ActionRow(EqIcons.Flag, if (pinned) "Unpin" else "Pin", "chat_pin", onPin)
        ActionRow(EqIcons.CheckCircle, "Select", "chat_select", onSelectMode)
        if (message.mediaType.isBlank()) {
            ActionRow(
                EqIcons.Edit,
                androidx.compose.ui.res
                    .stringResource(R.string.chat_edit),
                "chat_edit",
                onEdit,
            )
        }
        ActionRow(
            EqIcons.Delete,
            androidx.compose.ui.res
                .stringResource(R.string.chat_delete_me),
            "chat_delete_me",
            onDeleteMe,
        )
        ActionRow(
            EqIcons.Delete,
            androidx.compose.ui.res
                .stringResource(R.string.chat_delete_both),
            "chat_delete_both",
            onDeleteBoth,
        )
    }
}

@Composable
private fun ActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit,
) {
    val colors = LocalEqColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, contentDescription = label, tint = colors.accent, modifier = Modifier.size(18.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
    }
}

@Composable
private fun MediaBubbleContent(message: ChatMessage) {
    when (message.mediaType) {
        "image" -> ImageContent(message)
        "voice" -> VoiceContent(message)
        "video" -> VideoContent()
    }
}

@Composable
private fun ImageContent(message: ChatMessage) {
    val colors = LocalEqColors.current
    val bitmap = remember(message.mediaBase64) { ChatMediaStore.imageBitmap(message.mediaBase64)?.asImageBitmap() }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = "Photo attachment",
            modifier = Modifier
                .width(
                    260.dp,
                ).heightIn(max = 260.dp)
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
    var progress by remember(message.id) { mutableStateOf(0f) }
    var speed by remember(message.id) { mutableStateOf(1f) }
    val bars = remember { listOf(8, 14, 10, 18, 12, 16, 9, 15, 11, 7, 13, 9, 16, 10) }

    fun stopPlayback() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        playing = false
    }

    fun applySpeed(
        mp: MediaPlayer,
        value: Float,
    ) {
        runCatching { mp.playbackParams = (mp.playbackParams ?: PlaybackParams()).setSpeed(value) }
    }

    fun seekTo(fraction: Float) {
        val mp = player ?: return
        val total = runCatching { mp.duration }.getOrDefault(0).coerceAtLeast(message.durationMs.toInt())
        if (total > 0) {
            val clamped = fraction.coerceIn(0f, 1f)
            runCatching { mp.seekTo((total * clamped).toInt()) }
            progress = clamped
        }
    }

    LaunchedEffect(playing) {
        while (playing) {
            val mp = player
            if (mp != null) {
                val total = runCatching { mp.duration }.getOrDefault(0).coerceAtLeast(message.durationMs.toInt())
                if (total >
                    0
                ) {
                    progress =
                        runCatching { mp.currentPosition.toFloat() / total }.getOrDefault(progress).coerceIn(0f, 1f)
                }
            }
            delay(100)
        }
    }
    DisposableEffect(message.id) { onDispose { stopPlayback() } }
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.testTag("chat_voice_bubble"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (mine) colors.onAccent.copy(alpha = 0.2f) else colors.accentContainer)
                    .clickable {
                        if (playing) {
                            stopPlayback()
                        } else {
                            val file = ChatMediaStore.writeTemp(context, message.id, "m4a", message.mediaBase64)
                            if (file != null) {
                                runCatching {
                                    val mp = MediaPlayer()
                                    mp.setDataSource(file.absolutePath)
                                    mp.prepare()
                                    applySpeed(mp, speed)
                                    mp.setOnCompletionListener {
                                        progress = 0f
                                        playing = false
                                        runCatching { mp.seekTo(0) }
                                    }
                                    mp.start()
                                    player = mp
                                    playing = true
                                    applySpeed(mp, speed)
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
            Canvas(
                modifier = Modifier
                    .width(150.dp)
                    .height(30.dp)
                    .pointerInput(message.id) {
                        detectTapGestures { offset -> seekTo(offset.x / size.width) }
                    }.pointerInput(message.id) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            seekTo(change.position.x / size.width)
                        }
                    }.testTag("chat_voice_waveform"),
            ) {
                val step = size.width / bars.size
                val barWidth = step * 0.42f
                val maxH = size.height * 0.86f
                bars.forEachIndexed { index, h ->
                    val frac = h / 18f
                    val left = index * step + (step - barWidth) / 2f
                    val height = maxH * frac
                    val top = (size.height - height) / 2f
                    val played = (index + 0.5f) / bars.size <= progress
                    drawRoundRect(
                        color = tint.copy(alpha = if (played) 1f else 0.38f),
                        topLeft = Offset(left, top),
                        size = Size(barWidth, height),
                        cornerRadius = CornerRadius(barWidth / 2f),
                    )
                }
            }
            Text(
                text = "${((progress * message.durationMs) / 1000).toInt()}s / ${message.durationMs / 1000}s",
                style = MaterialTheme.typography.labelSmall,
                color = tint,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${if (speed == 1f) {
                    "1"
                } else if (speed == 1.5f) {
                    "1.5"
                } else {
                    "2"
                }}x",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = tint,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background((if (mine) colors.onAccent else colors.ink).copy(alpha = 0.12f))
                    .clickable {
                        speed = when (speed) {
                            1f -> 1.5f
                            1.5f -> 2f
                            else -> 1f
                        }
                        player?.let { applySpeed(it, speed) }
                    }.padding(horizontal = 8.dp, vertical = 3.dp)
                    .testTag("chat_voice_speed"),
            )
        }
    }
}

@Composable
private fun VideoContent() {
    val colors = LocalEqColors.current
    Box(
        modifier = Modifier
            .width(260.dp)
            .height(200.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black)
            .testTag("chat_video"),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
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

@Composable
internal fun MediaViewer(
    message: ChatMessage,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var videoFile by remember(message.id) { mutableStateOf<File?>(null) }
    DisposableEffect(message.id) {
        onDispose { videoFile?.let { runCatching { it.delete() } } }
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            if (message.mediaType == "image") {
                val bitmap =
                    remember(message.mediaBase64) { ChatMediaStore.imageBitmap(message.mediaBase64)?.asImageBitmap() }
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "Photo viewer",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                top = 72.dp,
                                bottom = 32.dp,
                            ).testTag("media_viewer_image"),
                        contentScale = ContentScale.Fit,
                    )
                }
            } else if (message.mediaType == "video") {
                val file =
                    remember(message.id) { ChatMediaStore.writeTemp(context, message.id, "mp4", message.mediaBase64) }
                videoFile = file
                if (file != null) {
                    AndroidView(
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                layoutParams =
                                    ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                    )
                                setVideoPath(file.absolutePath)
                                setMediaController(MediaController(ctx).also { it.setAnchorView(this) })
                                setOnPreparedListener {
                                    it.isLooping = false
                                    start()
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                top = 72.dp,
                                bottom = 32.dp,
                            ).testTag("media_viewer_video"),
                    )
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(
                        Alignment.TopEnd,
                    ).statusBarsPadding()
                    .padding(12.dp)
                    .testTag("media_viewer_close"),
            ) {
                Box(
                    Modifier.size(42.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(EqIcons.Close, contentDescription = "Close viewer", tint = Color.White)
                }
            }
        }
    }
}
