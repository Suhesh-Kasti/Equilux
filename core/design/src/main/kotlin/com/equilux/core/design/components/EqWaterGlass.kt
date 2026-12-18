package com.equilux.core.design.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.equilux.core.design.tokens.EqColors
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.design.tokens.LocalEqMotion
import kotlin.math.sin

@Composable
fun WaterGlass(
    level: Float,
    modifier: Modifier = Modifier,
    size: Dp = 112.dp,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val colors = LocalEqColors.current
    val motion = LocalEqMotion.current
    val animated = animateFloatAsState(
        targetValue = level.coerceIn(0f, 1f),
        animationSpec = motion.smooth(),
        label = "waterLevel",
    )
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .semantics {
                    progressBarRangeInfo = ProgressBarRangeInfo(level.coerceIn(0f, 1f), 0f..1f)
                },
        ) {
            drawGlassVessel(colors, animated.value)
        }
        content()
    }
}

private fun DrawScope.drawGlassVessel(
    colors: EqColors,
    level: Float,
) {
    val w = size.width
    val h = size.height
    val water = colors.data.water
    val glass = waterGlassPath(w, h)
    drawOval(
        color = colors.ink.copy(alpha = if (colors.isDark) 0.30f else 0.10f),
        topLeft = Offset(w * 0.20f, h * 0.885f),
        size = Size(w * 0.60f, h * 0.070f),
    )
    drawPath(
        path = glass,
        brush = Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = 0.45f), colors.card.copy(alpha = 0.25f)),
            startY = h * 0.08f,
            endY = h * 0.95f,
        ),
    )
    clipPath(glass) { drawWaterFill(colors, w, h, level) }
    drawOval(
        color = colors.card.copy(alpha = 0.78f),
        topLeft = Offset(w * 0.24f, h * 0.045f),
        size = Size(w * 0.52f, h * 0.082f),
    )
    drawOval(
        color = water.deep.copy(alpha = 0.58f),
        topLeft = Offset(w * 0.24f, h * 0.045f),
        size = Size(w * 0.52f, h * 0.082f),
        style = Stroke(width = w * 0.022f),
    )
    drawPath(
        path = glass,
        color = water.deep.copy(alpha = 0.85f),
        style = Stroke(width = w * 0.026f, cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawWaterFill(
    colors: EqColors,
    w: Float,
    h: Float,
    level: Float,
) {
    val water = colors.data.water
    val top = h * (0.92f - 0.72f * level)
    drawPath(
        path = waterWavePath(w, h, top),
        brush = Brush.verticalGradient(
            listOf(water.deep.copy(alpha = 0.72f), water.deep, water.deep),
            startY = top,
            endY = h,
        ),
    )
    drawOval(
        color = Color.White.copy(alpha = 0.28f),
        topLeft = Offset(w * 0.30f, top - h * 0.035f),
        size = Size(w * 0.40f, h * 0.06f),
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.38f),
        radius = w * 0.036f,
        center = Offset(w * 0.60f, top + h * 0.08f + sin(level * 6f) * 1.5f),
    )
    drawLine(
        color = Color.White.copy(alpha = 0.58f),
        start = Offset(w * 0.345f, h * 0.26f),
        end = Offset(w * 0.37f, h * 0.67f),
        strokeWidth = w * 0.028f,
        cap = StrokeCap.Round,
    )
}

private fun waterGlassPath(
    w: Float,
    h: Float,
): Path =
    Path().apply {
        moveTo(w * 0.24f, h * 0.08f)
        lineTo(w * 0.76f, h * 0.08f)
        lineTo(w * 0.68f, h * 0.90f)
        quadraticTo(w * 0.67f, h * 0.95f, w * 0.61f, h * 0.95f)
        lineTo(w * 0.39f, h * 0.95f)
        quadraticTo(w * 0.33f, h * 0.95f, w * 0.32f, h * 0.90f)
        close()
    }

private fun waterWavePath(
    w: Float,
    h: Float,
    top: Float,
): Path =
    Path().apply {
        moveTo(0f, top)
        quadraticTo(w * 0.25f, top - h * 0.05f, w * 0.5f, top)
        quadraticTo(w * 0.75f, top + h * 0.05f, w, top)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
