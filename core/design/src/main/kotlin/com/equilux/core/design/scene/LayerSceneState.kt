package com.equilux.core.design.scene

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlin.math.exp

class LayerSceneState internal constructor() {
    internal val frameNanos = mutableLongStateOf(0L)
    internal val gyroX = mutableFloatStateOf(0f)
    internal val gyroY = mutableFloatStateOf(0f)
    internal val dragX = mutableFloatStateOf(0f)
    internal val dragY = mutableFloatStateOf(0f)
    internal val pressed = mutableStateOf(false)
    internal val triggers = mutableStateMapOf<SceneTrigger, Long>()
    internal var dragging: Boolean = false
    private var lastGyroNanos = 0L

    fun trigger(trigger: SceneTrigger) {
        triggers[trigger] = frameNanos.longValue
    }

    internal fun step(
        dtSeconds: Float,
        nowNanos: Long,
    ) {
        frameNanos.longValue = nowNanos
        val gyroDecay = exp(-dtSeconds * 1.4f)
        gyroX.floatValue *= gyroDecay
        gyroY.floatValue *= gyroDecay
        if (!dragging) {
            val dragDecay = exp(-dtSeconds * 5f)
            dragX.floatValue *= dragDecay
            dragY.floatValue *= dragDecay
        }
    }

    internal fun onGyro(
        rateX: Float,
        rateY: Float,
        timestampNanos: Long,
    ) {
        if (lastGyroNanos == 0L) {
            lastGyroNanos = timestampNanos
            return
        }
        val dt = ((timestampNanos - lastGyroNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
        lastGyroNanos = timestampNanos
        val nextX = (gyroX.floatValue - rateY * dt * 1.6f).coerceIn(-1f, 1f)
        val nextY = (gyroY.floatValue + rateX * dt * 1.6f).coerceIn(-1f, 1f)
        gyroX.floatValue = gyroX.floatValue * 0.86f + nextX * 0.14f
        gyroY.floatValue = gyroY.floatValue * 0.86f + nextY * 0.14f
    }

    internal fun addDrag(
        dx: Float,
        dy: Float,
    ) {
        dragging = true
        dragX.floatValue = (dragX.floatValue + dx).coerceIn(-1f, 1f)
        dragY.floatValue = (dragY.floatValue + dy).coerceIn(-1f, 1f)
    }

    internal fun endDrag() {
        dragging = false
    }

    internal fun tiltX(): Float = (gyroX.floatValue + dragX.floatValue).coerceIn(-1f, 1f)

    internal fun tiltY(): Float = (gyroY.floatValue + dragY.floatValue).coerceIn(-1f, 1f)

    internal fun reactionsFor(
        layer: SceneLayer,
        nowNanos: Long,
    ): SceneReactions = if (layer.reactsTo.isEmpty()) SceneReactions.Zero else sceneReactions(triggers, nowNanos)

    internal fun frameFor(
        layer: SceneLayer,
        index: Int,
        reduced: Boolean,
    ): LayerFrame {
        val now = if (reduced) 0L else frameNanos.longValue
        val timeSeconds = now / 1_000_000_000f
        val reaction = if (reduced) SceneReactions.Zero else reactionsFor(layer, now)
        return LayerFrame(
            phase = sceneIdlePhase(layer.idle, layer.id, index, timeSeconds),
            timeSeconds = timeSeconds,
            kick = reaction.kick,
            tiltX = if (reduced) 0f else tiltX(),
            tiltY = if (reduced) 0f else tiltY(),
            isReducedMotion = reduced,
            tap = reaction.tap,
            add = reaction.add,
            success = reaction.success,
            complete = reaction.complete,
        )
    }
}

@Composable
fun rememberLayerSceneState(): LayerSceneState = remember { LayerSceneState() }
