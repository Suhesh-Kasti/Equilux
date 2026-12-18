package com.equilux.core.design.scene

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.equilux.core.design.tokens.EqColors
import com.equilux.core.design.tokens.LocalEqColors
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun WaterDropScene(
    state: LayerSceneState,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = LocalEqColors.current
    LayerScene(state = state, modifier = modifier, onClick = onClick) {
        layer("shadow", 0.1f, LayerIdle.Breathe(amp = 0.03f, periodMs = 5400)) { drawDropShadow(colors) }
        layer("body", 0.5f, LayerIdle.Float(amp = 4.dp, periodMs = 3900), setOf(SceneTrigger.Add, SceneTrigger.Tap)) {
            drawDropBody(colors)
        }
        layer("shine", 0.8f, LayerIdle.Shimmer(periodMs = 5700)) { frame -> drawDropShine(frame, colors) }
        layer(
            "ripple",
            1f,
            reacts = setOf(SceneTrigger.Add, SceneTrigger.Tap),
        ) { frame -> drawDropRipple(frame, colors) }
    }
}

private fun DrawScope.drawDropShadow(colors: EqColors) {
    drawOval(
        color = colors.ink.copy(alpha = if (colors.isDark) 0.22f else 0.09f),
        topLeft = Offset(size.width * 0.28f, size.height * 0.80f),
        size = Size(size.width * 0.44f, size.height * 0.09f),
    )
}

private fun DrawScope.drawDropBody(colors: EqColors) {
    val water = colors.data.water
    val w = size.width
    val h = size.height
    val drop = dropShape(w, h)
    drawPath(
        path = drop,
        brush = Brush.verticalGradient(
            listOf(water.deep.copy(alpha = 0.92f), water.deep),
            startY = h * 0.18f,
            endY = h * 0.86f,
        ),
    )
    drawPath(path = drop, color = colors.card.copy(alpha = 0.85f), style = Stroke(width = w * 0.022f))
    drawOval(
        color = Color.White.copy(alpha = 0.42f),
        topLeft = Offset(w * 0.36f, h * 0.34f),
        size = Size(w * 0.10f, h * 0.18f),
    )
}

private fun DrawScope.drawDropShine(
    frame: LayerFrame,
    colors: EqColors,
) {
    val wave = 0.5f + 0.5f * sin(frame.phase * 2f * PI.toFloat())
    drawCircle(
        color = Color.White.copy(alpha = 0.12f + 0.24f * wave),
        radius = size.width * 0.065f,
        center = Offset(size.width * 0.63f, size.height * 0.46f),
    )
    drawPath(
        path = starShape(Offset(size.width * 0.70f, size.height * 0.30f), size.width * 0.055f),
        color = colors.card.copy(alpha = 0.55f + 0.45f * wave),
    )
}

private fun DrawScope.drawDropRipple(
    frame: LayerFrame,
    colors: EqColors,
) {
    val k = frame.kick
    if (k <= 0.02f) return
    val water = colors.data.water
    val base = maxOf(size.width, size.height) * 0.34f
    val center = Offset(size.width * 0.5f, size.height * 0.62f)
    val spread = (1f - k.coerceIn(0f, 1f))
    drawCircle(
        color = water.deep.copy(alpha = (k * 0.45f).coerceIn(0f, 1f)),
        radius = base * (0.65f + 0.65f * spread),
        center = center,
        style = Stroke(width = size.width * 0.016f),
    )
    drawCircle(
        color = water.deep.copy(alpha = (k * 0.28f).coerceIn(0f, 1f)),
        radius = base * (0.9f + 1.0f * spread),
        center = center,
        style = Stroke(width = size.width * 0.011f),
    )
}

@Composable
fun FlameScene(
    state: LayerSceneState,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = LocalEqColors.current
    LayerScene(state = state, modifier = modifier, onClick = onClick) {
        layer("glow", 0.1f, LayerIdle.Shimmer(periodMs = 3300)) { drawFlameGlow(colors) }
        layer(
            "outer",
            0.45f,
            LayerIdle.Breathe(amp = 0.03f, periodMs = 2600),
            setOf(SceneTrigger.Complete, SceneTrigger.Tap),
        ) {
            drawFlameOuter(colors)
        }
        layer(
            "inner",
            0.65f,
            LayerIdle.Breathe(amp = 0.05f, periodMs = 2000),
        ) { frame -> drawFlameInner(frame, colors) }
        layer(
            "sparks",
            1f,
            reacts = setOf(SceneTrigger.Complete, SceneTrigger.Tap),
        ) { frame -> drawFlameSparks(frame, colors) }
    }
}

private fun DrawScope.drawFlameGlow(colors: EqColors) {
    val color = colors.data.warning.deep
    drawCircle(
        brush = Brush.radialGradient(
            listOf(color.copy(alpha = 0.32f), Color.Transparent),
            center = Offset(size.width * 0.5f, size.height * 0.58f),
            radius = size.minDimension * 0.48f,
        ),
        radius = size.minDimension * 0.48f,
        center = Offset(size.width * 0.5f, size.height * 0.58f),
    )
}

private fun DrawScope.drawFlameOuter(colors: EqColors) {
    val w = size.width
    val h = size.height
    val flame = flameShape(w, h, scale = 1f)
    drawPath(
        path = flame,
        brush = Brush.verticalGradient(
            listOf(
                colors.data.calories.deep,
                colors.data.warning.deep
                    .copy(alpha = 0.88f),
            ),
            startY = h * 0.12f,
            endY = h * 0.88f,
        ),
    )
    drawPath(path = flame, color = colors.card.copy(alpha = 0.5f), style = Stroke(w * 0.018f))
}

private fun DrawScope.drawFlameInner(
    frame: LayerFrame,
    colors: EqColors,
) {
    val w = size.width
    val h = size.height
    val wave = 0.5f + 0.5f * sin(frame.phase * 2f * PI.toFloat())
    val scaleFactor = 0.72f + 0.05f * wave
    scale(scale = scaleFactor, pivot = Offset(w * 0.5f, h * 0.74f)) {
        val inner = flameShape(w, h, scale = 0.9f)
        drawPath(inner, color = colors.data.warning.fill)
        drawPath(inner, color = colors.data.warning.deep, style = Stroke(w * 0.02f))
        drawCircle(
            color = colors.card.copy(alpha = 0.82f),
            radius = w * 0.09f,
            center = Offset(w * 0.5f, h * 0.68f),
        )
    }
}

private fun DrawScope.drawFlameSparks(
    frame: LayerFrame,
    colors: EqColors,
) {
    val k = frame.kick
    if (k <= 0.02f) return
    val w = size.width
    val h = size.height
    val points = listOf(
        Offset(w * 0.32f, h * 0.26f),
        Offset(w * 0.68f, h * 0.20f),
        Offset(w * 0.52f, h * 0.10f),
    )
    points.forEachIndexed { index, point ->
        val rise = (1f - k.coerceIn(0f, 1f)) * h * (0.08f + 0.05f * index)
        drawCircle(
            color = colors.data.warning.deep
                .copy(alpha = (k * 0.85f).coerceIn(0f, 1f)),
            radius = w * (0.024f + 0.012f * (index % 2)),
            center = Offset(point.x, point.y - rise),
        )
    }
}

@Composable
fun SunScene(
    state: LayerSceneState,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = LocalEqColors.current
    LayerScene(state = state, modifier = modifier, onClick = onClick) {
        layer("glow", 0.1f, LayerIdle.Breathe(amp = 0.03f, periodMs = 6300)) { drawSunGlow(colors) }
        layer("rays", 0.35f, LayerIdle.Shimmer(periodMs = 16000)) { frame -> drawSunRays(frame, colors) }
        layer(
            "disc",
            0.6f,
            LayerIdle.Breathe(amp = 0.02f, periodMs = 4800),
            setOf(SceneTrigger.Success, SceneTrigger.Tap),
        ) {
            drawSunDisc(colors)
        }
        layer("highlight", 0.85f, LayerIdle.Shimmer(periodMs = 5400)) { frame -> drawSunHighlight(frame) }
    }
}

private fun DrawScope.drawSunGlow(colors: EqColors) {
    val color = colors.data.warning.deep
    drawCircle(
        brush = Brush.radialGradient(
            listOf(color.copy(alpha = 0.28f), Color.Transparent),
            center = center,
            radius = size.minDimension * 0.5f,
        ),
        radius = size.minDimension * 0.5f,
        center = center,
    )
}

private fun DrawScope.drawSunRays(
    frame: LayerFrame,
    colors: EqColors,
) {
    val w = size.width
    val h = size.height
    val rayColor = colors.data.warning.deep
    rotate(degrees = frame.timeSeconds * 4f, pivot = center) {
        repeat(12) { index ->
            rotate(degrees = index * 30f, pivot = center) {
                drawLine(
                    color = rayColor.copy(alpha = 0.85f),
                    start = Offset(w * 0.5f, h * 0.22f),
                    end = Offset(w * 0.5f, h * 0.09f),
                    strokeWidth = w * 0.028f,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

private fun DrawScope.drawSunDisc(colors: EqColors) {
    val warning = colors.data.warning
    drawCircle(
        brush = Brush.radialGradient(
            listOf(warning.fill, warning.deep.copy(alpha = 0.95f)),
            center = Offset(size.width * 0.42f, size.height * 0.42f),
            radius = size.minDimension * 0.38f,
        ),
        radius = size.minDimension * 0.29f,
        center = center,
    )
    drawCircle(
        color = warning.deep,
        radius = size.minDimension * 0.29f,
        center = center,
        style = Stroke(size.width * 0.02f),
    )
}

private fun DrawScope.drawSunHighlight(frame: LayerFrame) {
    val wave = 0.5f + 0.5f * sin(frame.phase * 2f * PI.toFloat())
    drawOval(
        color = Color.White.copy(alpha = 0.28f + 0.25f * wave),
        topLeft = Offset(size.width * 0.34f, size.height * 0.33f),
        size = Size(size.width * 0.14f, size.height * 0.09f),
    )
}
