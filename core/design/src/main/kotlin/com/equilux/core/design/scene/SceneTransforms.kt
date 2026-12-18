package com.equilux.core.design.scene

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

internal fun sceneIdlePhase(
    idle: LayerIdle,
    id: String,
    index: Int,
    timeSeconds: Float,
): Float {
    val periodMs = when (idle) {
        LayerIdle.None -> 1000
        is LayerIdle.Breathe -> idle.periodMs
        is LayerIdle.Float -> idle.periodMs
        is LayerIdle.Shimmer -> idle.periodMs
    }
    val period = periodMs.coerceAtLeast(1) / 1000f
    val offset = ((id.hashCode() * 31 + index * 17) and 0xFFFF) / 65536f
    return (((timeSeconds / period) + offset) % 1f + 1f) % 1f
}

internal fun sceneIdleTransform(
    idle: LayerIdle,
    phase: Float,
    animate: Boolean,
): SceneIdleTransform {
    if (!animate) return SceneIdleTransform()
    val wave = sin(phase * 2f * PI.toFloat())
    return when (idle) {
        LayerIdle.None -> SceneIdleTransform()
        is LayerIdle.Breathe -> SceneIdleTransform(scale = 1f + idle.amp * wave)
        is LayerIdle.Float -> SceneIdleTransform(offsetY = -idle.amp * wave)
        is LayerIdle.Shimmer -> SceneIdleTransform(alpha = 0.72f + 0.28f * (0.5f + 0.5f * wave))
    }
}
