package com.equilux.core.design.scene

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.equilux.core.design.tokens.EqColors
import com.equilux.core.design.tokens.LocalEqColors
import kotlin.math.sin

@Composable
fun EquiluxMarkScene(
    state: LayerSceneState,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = LocalEqColors.current
    LayerScene(state = state, modifier = modifier, onClick = onClick) {
        layer("glow", 0.1f, LayerIdle.Breathe(amp = 0.03f, periodMs = 6300)) { drawMarkGlow(colors) }
        layer(
            "tile",
            0.5f,
            LayerIdle.Float(amp = 3.dp, periodMs = 5400),
            setOf(SceneTrigger.Success, SceneTrigger.Tap),
        ) { drawMarkTile(colors) }
        layer(
            "sun-moon",
            0.8f,
            LayerIdle.Breathe(amp = 0.03f, periodMs = 4500),
        ) { frame -> drawMarkPetals(frame, colors) }
        layer(
            "ring",
            1f,
            reacts = setOf(SceneTrigger.Success, SceneTrigger.Tap),
        ) { frame -> drawMarkRing(frame, colors) }
    }
}

private fun DrawScope.drawMarkGlow(colors: EqColors) {
    drawCircle(
        brush = Brush.radialGradient(
            listOf(colors.accent.copy(alpha = 0.28f), Color.Transparent),
            center = center,
            radius = size.minDimension * 0.52f,
        ),
        radius = size.minDimension * 0.52f,
        center = center,
    )
}

private fun DrawScope.drawMarkTile(colors: EqColors) {
    val side = size.minDimension * 0.66f
    val topLeft = Offset(center.x - side / 2f, center.y - side / 2f)
    val radius = CornerRadius(side * 0.24f, side * 0.24f)
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                lerp(colors.accent, Color.White, 0.34f),
                colors.accent,
                lerp(colors.accent, Color.Black, 0.24f),
            ),
            start = topLeft,
            end = Offset(topLeft.x + side, topLeft.y + side),
        ),
        topLeft = topLeft,
        size = Size(side, side),
        cornerRadius = radius,
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.32f),
        topLeft = topLeft,
        size = Size(side, side),
        cornerRadius = radius,
        style = Stroke(size.minDimension * 0.014f),
    )
}

private fun DrawScope.drawMarkPetals(
    frame: LayerFrame,
    colors: EqColors,
) {
    val r = size.minDimension * 0.20f
    val c = center
    val sway = 8f * sin(frame.phase * 2f * kotlin.math.PI.toFloat())
    val alphas = listOf(0.95f, 0.76f, 0.58f)
    repeat(3) { index ->
        rotate(degrees = index * 120f + sway, pivot = c) {
            val petal = Path().apply {
                moveTo(c.x, c.y - r)
                cubicTo(c.x + r * 0.58f, c.y - r * 0.56f, c.x + r * 0.50f, c.y - r * 0.10f, c.x, c.y)
                cubicTo(c.x - r * 0.50f, c.y - r * 0.10f, c.x - r * 0.58f, c.y - r * 0.56f, c.x, c.y - r)
                close()
            }
            drawPath(path = petal, color = colors.onAccent, alpha = alphas[index])
        }
    }
    drawCircle(color = colors.accentContainer, radius = r * 0.28f, center = c)
    drawCircle(color = colors.onAccent, radius = r * 0.11f, center = c)
}

private fun DrawScope.drawMarkRing(
    frame: LayerFrame,
    colors: EqColors,
) {
    val k = frame.kick
    if (k <= 0.02f) return
    val spread = 1f - k.coerceIn(0f, 1f)
    val base = size.minDimension * 0.40f
    drawCircle(
        color = colors.accent.copy(alpha = (k * 0.45f).coerceIn(0f, 1f)),
        radius = base * (1.05f + 0.42f * spread),
        center = center,
        style = Stroke(size.width * 0.014f),
    )
}
