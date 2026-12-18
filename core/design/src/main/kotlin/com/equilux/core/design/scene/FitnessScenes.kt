package com.equilux.core.design.scene

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.equilux.core.design.tokens.EqColors
import com.equilux.core.design.tokens.LocalEqColors

@Composable
fun ShoeScene(
    state: LayerSceneState,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = LocalEqColors.current
    LayerScene(state = state, modifier = modifier, onClick = onClick) {
        layer("sole", 0.2f, LayerIdle.Breathe(amp = 0.02f, periodMs = 4800)) { drawShoeSole(colors) }
        layer("upper", 0.55f, LayerIdle.Float(amp = 3.dp, periodMs = 4200), setOf(SceneTrigger.Add, SceneTrigger.Tap)) {
            drawShoeUpper(colors)
        }
        layer("laces", 0.8f, LayerIdle.Shimmer(periodMs = 4500)) { drawShoeLaces(colors) }
        layer(
            "motion",
            1f,
            reacts = setOf(SceneTrigger.Add, SceneTrigger.Tap),
        ) { frame -> drawShoeMotion(frame, colors) }
    }
}

private fun DrawScope.drawShoeSole(colors: EqColors) {
    val w = size.width
    val h = size.height
    drawRoundRect(
        color = colors.ink,
        topLeft = Offset(w * 0.13f, h * 0.72f),
        size = Size(w * 0.74f, h * 0.11f),
        cornerRadius = CornerRadius(h * 0.055f),
    )
    drawLine(
        color = colors.card.copy(alpha = 0.35f),
        start = Offset(w * 0.20f, h * 0.77f),
        end = Offset(w * 0.80f, h * 0.77f),
        strokeWidth = h * 0.018f,
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawShoeUpper(colors: EqColors) {
    val w = size.width
    val h = size.height
    val upper = shoeUpperShape(w, h)
    drawPath(
        path = upper,
        brush = Brush.verticalGradient(
            listOf(colors.accentContainer, colors.accent.copy(alpha = 0.85f)),
            startY = h * 0.34f,
            endY = h * 0.78f,
        ),
    )
    drawPath(path = upper, color = colors.accent.copy(alpha = 0.85f), style = Stroke(w * 0.022f))
    drawPath(
        path = Path().apply {
            moveTo(w * 0.22f, h * 0.70f)
            cubicTo(w * 0.40f, h * 0.62f, w * 0.60f, h * 0.64f, w * 0.82f, h * 0.68f)
        },
        color = colors.card.copy(alpha = 0.55f),
        style = Stroke(w * 0.03f, cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawShoeLaces(colors: EqColors) {
    val w = size.width
    val h = size.height
    repeat(3) { index ->
        val x = w * (0.40f + index * 0.07f)
        drawLine(
            color = colors.card.copy(alpha = 0.9f),
            start = Offset(x, h * 0.44f + index * h * 0.015f),
            end = Offset(x + w * 0.07f, h * 0.53f + index * h * 0.015f),
            strokeWidth = w * 0.02f,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawShoeMotion(
    frame: LayerFrame,
    colors: EqColors,
) {
    val k = frame.kick
    if (k <= 0.02f) return
    val w = size.width
    val h = size.height
    repeat(3) { index ->
        val y = h * (0.30f + index * 0.13f)
        drawLine(
            color = colors.accent.copy(alpha = (k * 0.6f).coerceIn(0f, 1f)),
            start = Offset(w * 0.04f, y),
            end = Offset(w * (0.10f + 0.06f * (1f - k)), y),
            strokeWidth = w * 0.022f,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun DumbbellScene(
    state: LayerSceneState,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = LocalEqColors.current
    LayerScene(state = state, modifier = modifier, onClick = onClick) {
        layer("shadow", 0.1f, LayerIdle.Breathe(amp = 0.025f, periodMs = 4800)) { drawDumbbellShadow(colors) }
        layer("bar", 0.4f, LayerIdle.Breathe(amp = 0.015f, periodMs = 4200)) { drawDumbbellBar(colors) }
        layer(
            "weights",
            0.65f,
            LayerIdle.Float(amp = 3.dp, periodMs = 3900),
            setOf(SceneTrigger.Complete, SceneTrigger.Tap),
        ) {
            drawDumbbellWeights(colors)
        }
        layer("highlight", 0.9f, LayerIdle.Shimmer(periodMs = 5400)) { frame -> drawDumbbellHighlight(frame, colors) }
    }
}

private fun DrawScope.drawDumbbellShadow(colors: EqColors) {
    drawOval(
        color = colors.ink.copy(alpha = if (colors.isDark) 0.22f else 0.09f),
        topLeft = Offset(size.width * 0.20f, size.height * 0.72f),
        size = Size(size.width * 0.60f, size.height * 0.10f),
    )
}

private fun DrawScope.drawDumbbellBar(colors: EqColors) {
    val w = size.width
    val h = size.height
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(
                colors.data.gym.deep,
                colors.data.gym.deep
                    .copy(alpha = 0.8f),
            ),
        ),
        topLeft = Offset(w * 0.30f, h * 0.45f),
        size = Size(w * 0.40f, h * 0.10f),
        cornerRadius = CornerRadius(h * 0.05f),
    )
}

private fun DrawScope.drawDumbbellWeights(colors: EqColors) {
    val gym = colors.data.gym
    val w = size.width
    val h = size.height
    drawRoundRect(
        color = gym.deep,
        topLeft = Offset(w * 0.14f, h * 0.30f),
        size = Size(w * 0.16f, h * 0.40f),
        cornerRadius = CornerRadius(w * 0.055f),
    )
    drawRoundRect(
        color = gym.deep,
        topLeft = Offset(w * 0.70f, h * 0.30f),
        size = Size(w * 0.16f, h * 0.40f),
        cornerRadius = CornerRadius(w * 0.055f),
    )
    drawRoundRect(
        color = gym.fill,
        topLeft = Offset(w * 0.26f, h * 0.36f),
        size = Size(w * 0.09f, h * 0.28f),
        cornerRadius = CornerRadius(w * 0.04f),
    )
    drawRoundRect(
        color = gym.fill,
        topLeft = Offset(w * 0.65f, h * 0.36f),
        size = Size(w * 0.09f, h * 0.28f),
        cornerRadius = CornerRadius(w * 0.04f),
    )
}

private fun DrawScope.drawDumbbellHighlight(
    frame: LayerFrame,
    colors: EqColors,
) {
    val w = size.width
    val h = size.height
    val alpha = 0.25f + 0.25f * frame.phase
    drawRoundRect(
        color = Color.White.copy(alpha = alpha),
        topLeft = Offset(w * 0.16f, h * 0.34f),
        size = Size(w * 0.04f, h * 0.18f),
        cornerRadius = CornerRadius(w * 0.02f),
    )
    rotate(degrees = -8f, pivot = center) {
        drawRoundRect(
            color = colors.data.gym.deep
                .copy(alpha = 0.18f),
            topLeft = Offset(w * 0.52f, h * 0.38f),
            size = Size(w * 0.05f, h * 0.24f),
            cornerRadius = CornerRadius(w * 0.025f),
        )
    }
}
