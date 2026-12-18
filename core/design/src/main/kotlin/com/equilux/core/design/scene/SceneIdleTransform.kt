package com.equilux.core.design.scene

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal data class SceneIdleTransform(
    val scale: Float = 1f,
    val offsetY: Dp = 0.dp,
    val alpha: Float = 1f,
    val rotation: Float = 0f,
)
