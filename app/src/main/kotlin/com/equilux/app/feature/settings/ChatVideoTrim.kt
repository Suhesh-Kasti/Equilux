@file:Suppress("LongMethod", "TooGenericExceptionCaught", "MagicNumber")

package com.equilux.app.feature.settings

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.util.Base64
import android.view.ViewGroup
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.components.PrimaryPillButton
import com.equilux.core.design.surface.eqGlassSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer

@Suppress("MatchingDeclarationName")
internal object ChatVideoTrim {
    @Suppress("LoopWithTooManyJumpStatements")
    fun trimToBase64(
        context: Context,
        uri: Uri,
        startMs: Long,
        endMs: Long,
        maxBytes: Int = 3_000_000,
    ): Result<String> =
        runCatching {
            val output = File(context.cacheDir, "chat_trim_${System.currentTimeMillis()}.mp4")
            val extractor = MediaExtractor()
            val afd = context.contentResolver.openAssetFileDescriptor(uri, "r")
                ?: error("Cannot open video")
            afd.use { extractor.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            val muxer = MediaMuxer(output.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val trackMap = mutableMapOf<Int, Int>()
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                    extractor.selectTrack(i)
                    trackMap[i] = muxer.addTrack(format)
                }
            }
            if (!trackMap.values.any { it >= 0 }) error("No video track found")
            val startUs = startMs.coerceAtLeast(0L) * 1000L
            val endUs = endMs.coerceAtLeast(startMs + 500L) * 1000L
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            muxer.start()
            val buffer = ByteBuffer.allocate(2 * 1024 * 1024)
            val info = MediaCodec.BufferInfo()
            while (true) {
                val trackIndex = extractor.sampleTrackIndex
                if (trackIndex < 0) break
                val muxTrack = trackMap[trackIndex]
                val size = if (muxTrack != null) extractor.readSampleData(buffer, 0) else -1
                val timeUs = extractor.sampleTime
                if (muxTrack == null || size < 0) {
                    if (!extractor.advance()) break
                    continue
                }
                if (timeUs > endUs) break
                if (timeUs >= startUs) {
                    info.offset = 0
                    info.size = size
                    info.presentationTimeUs = timeUs - startUs
                    info.flags = extractor.sampleFlags
                    muxer.writeSampleData(muxTrack, buffer, info)
                }
                if (!extractor.advance()) break
            }
            runCatching { muxer.stop() }
            runCatching { muxer.release() }
            runCatching { extractor.release() }
            val bytes = output.readBytes()
            runCatching { output.delete() }
            if (bytes.isEmpty()) error("Trimmed video is empty")
            if (bytes.size > maxBytes) error("Video is still larger than 3 MB after trimming. Choose a shorter range.")
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        }

    fun durationMs(
        context: Context,
        uri: Uri,
    ): Long =
        runCatching {
            val retriever = MediaMetadataRetriever()
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                retriever.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            }
            val value = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            retriever.release()
            value
        }.getOrDefault(0L)
}

@Composable
internal fun VideoTrimDialog(
    uri: Uri,
    onCancel: () -> Unit,
    onSend: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = LocalEqColors.current
    val durationMs = remember(uri) { ChatVideoTrim.durationMs(context, uri).coerceAtLeast(1000L) }
    val maxSec = (durationMs / 1000f).coerceAtLeast(1f)
    var startSec by remember(uri) { mutableStateOf(0f) }
    var endSec by remember(uri) { mutableStateOf(maxSec.coerceAtMost(20f)) }
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    DisposableEffect(uri) {
        onDispose { /* preview releases with composition */ }
    }
    Dialog(onDismissRequest = onCancel) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .eqGlassSurface(shape = RoundedCornerShape(28.dp), elevated = true)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
        ) {
            Text("Trim video", style = MaterialTheme.typography.titleLarge, color = colors.ink)
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 420)
                        setVideoPath(uri.toString())
                        setMediaController(MediaController(ctx).also { it.setAnchorView(this) })
                        setOnPreparedListener {
                            it.isLooping = true
                            seekTo((startSec * 1000).toInt())
                            start()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(210.dp),
            )
            Text(
                "Start: ${"%.1f".format(startSec)}s · End: ${"%.1f".format(endSec)}s",
                style = MaterialTheme.typography.labelMedium,
                color = colors.ink,
            )
            Slider(
                value = startSec,
                onValueChange = { value ->
                    startSec = value.coerceIn(0f, endSec - 0.5f)
                },
                valueRange = 0f..maxSec,
                modifier = Modifier.testTag("video_trim_start"),
            )
            Slider(
                value = endSec,
                onValueChange = { value ->
                    endSec = value.coerceIn(startSec + 0.5f, maxSec)
                },
                valueRange = 0f..maxSec,
                modifier = Modifier.testTag("video_trim_end"),
            )
            if (error.isNotBlank()) {
                Text(error, style = MaterialTheme.typography.labelSmall, color = colors.data.warning.deep)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillChip(text = "Cancel", onClick = onCancel)
                PillChip(
                    text = "First 15s",
                    onClick = {
                        startSec = 0f
                        endSec = maxSec.coerceAtMost(15f)
                    },
                )
            }
            PrimaryPillButton(
                text = if (busy) "Trimming..." else "Send trimmed video",
                enabled = !busy,
                onClick = {
                    if (!busy) {
                        busy = true
                        error = ""
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                ChatVideoTrim.trimToBase64(
                                    context,
                                    uri,
                                    (startSec * 1000).toLong(),
                                    (endSec * 1000).toLong(),
                                )
                            }
                            result
                                .onSuccess {
                                    busy = false
                                    onSend(it)
                                }.onFailure {
                                    busy = false
                                    error = it.message ?: "Could not trim video."
                                }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("video_trim_send"),
            )
        }
    }
}
