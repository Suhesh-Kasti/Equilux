package com.equilux.core.design.scene

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.equilux.core.design.tokens.EqColors
import com.equilux.core.design.tokens.LocalEqColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MoonStarsScene(
    state: LayerSceneState,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = LocalEqColors.current
    LayerScene(state = state, modifier = modifier, onClick = onClick) {
        layer("glow", 0.1f, LayerIdle.Shimmer(periodMs = 6300)) { drawMoonGlow(colors) }
        layer(
            "moon",
            0.5f,
            LayerIdle.Float(amp = 4.dp, periodMs = 5100),
            setOf(SceneTrigger.Complete, SceneTrigger.Tap),
        ) {
            drawMoonBody(colors)
        }
        layer("stars", 0.8f, LayerIdle.Shimmer(periodMs = 3900)) { frame -> drawStars(frame, colors) }
        layer(
            "sparkle",
            1f,
            reacts = setOf(SceneTrigger.Complete, SceneTrigger.Tap),
        ) { frame -> drawMoonSparkle(frame, colors) }
    }
}

private fun DrawScope.drawMoonGlow(colors: EqColors) {
    val color = colors.data.sleep.deep
    drawCircle(
        brush = Brush.radialGradient(
            listOf(color.copy(alpha = if (colors.isDark) 0.34f else 0.16f), Color.Transparent),
            center = Offset(size.width * 0.52f, size.height * 0.5f),
            radius = size.minDimension * 0.48f,
        ),
        radius = size.minDimension * 0.48f,
        center = Offset(size.width * 0.52f, size.height * 0.5f),
    )
}

private fun DrawScope.drawMoonBody(colors: EqColors) {
    val sleep = colors.data.sleep
    val w = size.width
    val h = size.height
    val moon = crescentShape(w, h)
    drawPath(
        path = moon,
        brush = Brush.linearGradient(
            listOf(sleep.deep.copy(alpha = 0.92f), sleep.deep),
            start = Offset(w * 0.2f, h * 0.2f),
            end = Offset(w * 0.8f, h * 0.8f),
        ),
    )
    drawPath(path = moon, color = colors.card.copy(alpha = 0.4f), style = Stroke(w * 0.018f))
    drawCircle(color = colors.card.copy(alpha = 0.22f), radius = w * 0.035f, center = Offset(w * 0.56f, h * 0.44f))
    drawCircle(color = colors.card.copy(alpha = 0.16f), radius = w * 0.024f, center = Offset(w * 0.64f, h * 0.58f))
}

private fun DrawScope.drawStars(
    frame: LayerFrame,
    colors: EqColors,
) {
    val w = size.width
    val h = size.height
    val color = colors.data.warning.deep
    val starPositions = listOf(
        Offset(w * 0.20f, h * 0.24f),
        Offset(w * 0.76f, h * 0.18f),
        Offset(w * 0.82f, h * 0.40f),
        Offset(w * 0.26f, h * 0.70f),
    )
    starPositions.forEachIndexed { index, point ->
        val pulse = 0.55f + 0.45f * (0.5f + 0.5f * sin((frame.phase + index * 0.23f) * 2f * PI.toFloat()))
        drawPath(
            path = starShape(point, w * (0.035f + 0.012f * (index % 2))),
            color = color.copy(alpha = 0.35f + 0.65f * pulse),
        )
    }
}

private fun DrawScope.drawMoonSparkle(
    frame: LayerFrame,
    colors: EqColors,
) {
    val k = frame.kick
    if (k <= 0.02f) return
    val w = size.width
    val h = size.height
    val color = colors.data.warning.deep
    val center = Offset(w * 0.5f, h * 0.5f)
    val spread = w * (0.30f + 0.18f * (1f - k.coerceIn(0f, 1f)))
    drawCircle(
        color = color.copy(alpha = (k * 0.5f).coerceIn(0f, 1f)),
        radius = spread,
        center = center,
        style = Stroke(w * 0.014f),
    )
    drawPath(
        path = starShape(Offset(center.x + spread * 0.4f, center.y - spread * 0.5f), w * 0.04f),
        color = color.copy(alpha = (k * 0.9f).coerceIn(0f, 1f)),
    )
}

@Composable
fun HeartScene(
    state: LayerSceneState,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = LocalEqColors.current
    LayerScene(state = state, modifier = modifier, onClick = onClick) {
        layer("glow", 0.1f, LayerIdle.Breathe(amp = 0.04f, periodMs = 2700)) { drawHeartGlow(colors) }
        layer(
            "body",
            0.5f,
            LayerIdle.Breathe(amp = 0.045f, periodMs = 2300),
            setOf(SceneTrigger.Add, SceneTrigger.Success),
        ) {
            drawHeartBody(colors)
        }
        layer("shine", 0.8f, LayerIdle.Shimmer(periodMs = 4200)) { frame -> drawHeartShine(frame) }
        layer(
            "pulse",
            1f,
            reacts = setOf(SceneTrigger.Add, SceneTrigger.Success),
        ) { frame -> drawHeartPulse(frame, colors) }
    }
}

private fun DrawScope.drawHeartGlow(colors: EqColors) {
    val color = colors.data.fat.deep
    drawCircle(
        brush = Brush.radialGradient(
            listOf(color.copy(alpha = 0.28f), Color.Transparent),
            center = Offset(size.width * 0.5f, size.height * 0.52f),
            radius = size.minDimension * 0.46f,
        ),
        radius = size.minDimension * 0.46f,
        center = Offset(size.width * 0.5f, size.height * 0.52f),
    )
}

private fun DrawScope.drawHeartBody(colors: EqColors) {
    val fat = colors.data.fat
    val w = size.width
    val h = size.height
    val heart = heartShape(w, h)
    drawPath(
        path = heart,
        brush = Brush.verticalGradient(
            listOf(fat.deep.copy(alpha = 0.95f), fat.deep),
            startY = h * 0.22f,
            endY = h * 0.86f,
        ),
    )
    drawPath(path = heart, color = colors.card.copy(alpha = 0.45f), style = Stroke(w * 0.018f))
    drawOval(
        color = Color.White.copy(alpha = 0.35f),
        topLeft = Offset(w * 0.30f, h * 0.34f),
        size = Size(w * 0.12f, h * 0.09f),
    )
}

private fun DrawScope.drawHeartShine(frame: LayerFrame) {
    val wave = 0.5f + 0.5f * sin(frame.phase * 2f * PI.toFloat())
    drawCircle(
        color = Color.White.copy(alpha = 0.18f + 0.2f * wave),
        radius = size.width * 0.055f,
        center = Offset(size.width * 0.66f, size.height * 0.36f),
    )
}

private fun DrawScope.drawHeartPulse(
    frame: LayerFrame,
    colors: EqColors,
) {
    val k = frame.kick
    if (k <= 0.02f) return
    val color = colors.data.fat.deep
    val spread = (1f - k.coerceIn(0f, 1f))
    val base = size.minDimension * 0.28f
    drawCircle(
        color = color.copy(alpha = (k * 0.5f).coerceIn(0f, 1f)),
        radius = base * (0.9f + 0.8f * spread),
        center = Offset(size.width * 0.5f, size.height * 0.5f),
        style = Stroke(size.width * 0.016f),
    )
}

@Composable
fun SparkleScene(
    state: LayerSceneState,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = LocalEqColors.current
    LayerScene(state = state, modifier = modifier, onClick = onClick) {
        layer("glow", 0.1f, LayerIdle.Shimmer(periodMs = 4800)) { drawSparkleGlow(colors) }
        layer(
            "main",
            0.55f,
            LayerIdle.Breathe(amp = 0.035f, periodMs = 3500),
            setOf(SceneTrigger.Success, SceneTrigger.Complete),
        ) {
            drawSparkleMain(colors)
        }
        layer(
            "satellites",
            0.85f,
            LayerIdle.Float(amp = 3.dp, periodMs = 4500),
        ) { frame -> drawSparkleSatellites(frame, colors) }
        layer(
            "burst",
            1f,
            reacts = setOf(SceneTrigger.Success, SceneTrigger.Complete),
        ) { frame -> drawSparkleBurst(frame, colors) }
    }
}

private fun DrawScope.drawSparkleGlow(colors: EqColors) {
    val color = colors.data.warning.deep
    drawCircle(
        brush = Brush.radialGradient(
            listOf(color.copy(alpha = 0.26f), Color.Transparent),
            center = center,
            radius = size.minDimension * 0.48f,
        ),
        radius = size.minDimension * 0.48f,
        center = center,
    )
}

private fun DrawScope.drawSparkleMain(colors: EqColors) {
    val warning = colors.data.warning
    val w = size.width
    val h = size.height
    val main = starShape(Offset(w * 0.5f, h * 0.5f), w * 0.32f, innerRatio = 0.34f)
    drawPath(
        path = main,
        brush = Brush.linearGradient(
            listOf(warning.fill, warning.deep),
            start = Offset(w * 0.2f, h * 0.2f),
            end = Offset(w * 0.8f, h * 0.8f),
        ),
    )
    drawPath(path = main, color = warning.deep, style = Stroke(w * 0.018f))
}

private fun DrawScope.drawSparkleSatellites(
    frame: LayerFrame,
    colors: EqColors,
) {
    val w = size.width
    val h = size.height
    val color = colors.data.warning.deep
    val pulse = 0.6f + 0.4f * (0.5f + 0.5f * sin(frame.phase * 2f * PI.toFloat()))
    val points = listOf(
        Offset(w * 0.22f, h * 0.28f) to 0.06f,
        Offset(w * 0.80f, h * 0.32f) to 0.045f,
        Offset(w * 0.76f, h * 0.76f) to 0.055f,
        Offset(w * 0.23f, h * 0.74f) to 0.04f,
    )
    points.forEachIndexed { index, (point, radius) ->
        drawPath(
            path = starShape(point, w * radius),
            color = color.copy(alpha = if (index % 2 == 0) pulse else 1f - pulse * 0.5f),
        )
    }
}

private fun DrawScope.drawSparkleBurst(
    frame: LayerFrame,
    colors: EqColors,
) {
    val k = frame.kick
    if (k <= 0.02f) return
    val w = size.width
    val h = size.height
    val color = colors.data.warning.deep
    val spread = w * 0.36f * (1f + 0.4f * (1f - k.coerceIn(0f, 1f)))
    repeat(6) { index ->
        val angle = (index * 60f) * PI.toFloat() / 180f
        val point = Offset(w * 0.5f + cos(angle) * spread, h * 0.5f + sin(angle) * spread)
        drawCircle(color = color.copy(alpha = (k * 0.8f).coerceIn(0f, 1f)), radius = w * 0.022f, center = point)
    }
}
