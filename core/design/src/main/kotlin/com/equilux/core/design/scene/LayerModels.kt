package com.equilux.core.design.scene

import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class SceneTrigger { Tap, Success, Add, Complete, Error }

sealed interface LayerIdle {
    data object None : LayerIdle

    data class Breathe(
        val amp: kotlin.Float = 0.02f,
        val periodMs: Int = 3200,
    ) : LayerIdle

    data class Float(
        val amp: Dp = 3.dp,
        val periodMs: Int = 2600,
    ) : LayerIdle

    data class Shimmer(
        val periodMs: Int = 4200,
    ) : LayerIdle
}

data class LayerFrame(
    val phase: Float,
    val timeSeconds: Float,
    val kick: Float,
    val tiltX: Float,
    val tiltY: Float,
    val isReducedMotion: Boolean,
    val tap: Float = 0f,
    val add: Float = 0f,
    val success: Float = 0f,
    val complete: Float = 0f,
)

class SceneLayer internal constructor(
    val id: String,
    val depth: Float,
    val idle: LayerIdle,
    val reactsTo: Set<SceneTrigger>,
    val draw: DrawScope.(LayerFrame) -> Unit,
)

class LayerSceneScope internal constructor() {
    internal val layers = mutableListOf<SceneLayer>()

    fun layer(
        id: String,
        depth: Float,
        idle: LayerIdle = LayerIdle.None,
        reacts: Set<SceneTrigger> = emptySet(),
        draw: DrawScope.(LayerFrame) -> Unit,
    ) {
        layers.add(SceneLayer(id, depth, idle, reacts, draw))
    }
}
