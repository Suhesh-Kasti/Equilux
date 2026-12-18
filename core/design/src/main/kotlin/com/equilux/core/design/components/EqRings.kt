package com.equilux.core.design.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.equilux.core.design.surface.eqGlassSurface
import com.equilux.core.design.theme.tabular
import com.equilux.core.design.tokens.EqColorPair
import com.equilux.core.design.tokens.EqColors
import com.equilux.core.design.tokens.EqRadii
import com.equilux.core.design.tokens.EqSizes
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.design.tokens.LocalEqMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RingGauge(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 156.dp,
    stroke: Dp = EqSizes.ringStroke,
    color: Color = LocalEqColors.current.accent,
    trackColor: Color = LocalEqColors.current.accentContainer,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val colors = LocalEqColors.current
    val motion = LocalEqMotion.current
    val animated = animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = motion.ringFill,
        label = "ringProgress",
    )
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .semantics {
                    progressBarRangeInfo = ProgressBarRangeInfo(progress.coerceIn(0f, 1f), 0f..1f)
                },
        ) {
            drawDialGauge(animated.value, color, trackColor, colors, stroke.toPx())
        }
        content()
    }
}

private fun DrawScope.drawDialGauge(
    fraction: Float,
    color: Color,
    trackColor: Color,
    colors: EqColors,
    strokePx: Float,
) {
    val side = size.minDimension
    val center = this.center
    val radius = (side - strokePx) / 2f - 4.dp.toPx()
    val arcTopLeft = Offset(center.x - radius, center.y - radius)
    val arcSize = Size(radius * 2f, radius * 2f)
    drawDialTicks(center, radius, strokePx, colors)
    drawDialTrack(center, radius, strokePx, trackColor, colors)
    val sweep = 360f * fraction
    if (sweep > 0.4f) {
        drawDialProgress(center, radius, arcTopLeft, arcSize, strokePx, sweep, color, colors)
    }
}

private fun DrawScope.drawDialTicks(
    center: Offset,
    radius: Float,
    strokePx: Float,
    colors: EqColors,
) {
    repeat(24) { index ->
        val angle = index * 15f * PI.toFloat() / 180f
        val major = index % 3 == 0
        val inner = radius + strokePx * 0.62f + if (major) 1.dp.toPx() else 0f
        val outer = inner + if (major) 4.dp.toPx() else 2.dp.toPx()
        drawLine(
            color = colors.ink.copy(alpha = if (major) 0.22f else 0.10f),
            start = Offset(center.x + cos(angle) * inner, center.y + sin(angle) * inner),
            end = Offset(center.x + cos(angle) * outer, center.y + sin(angle) * outer),
            strokeWidth = if (major) 1.5.dp.toPx() else 1.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawDialTrack(
    center: Offset,
    radius: Float,
    strokePx: Float,
    trackColor: Color,
    colors: EqColors,
) {
    drawCircle(
        color = colors.ink.copy(alpha = 0.08f),
        radius = radius,
        center = Offset(center.x, center.y + 1.5.dp.toPx()),
        style = Stroke(strokePx, cap = StrokeCap.Round),
    )
    drawCircle(color = trackColor, radius = radius, center = center, style = Stroke(strokePx, cap = StrokeCap.Round))
    drawCircle(
        color = Color.White.copy(alpha = 0.32f),
        radius = radius - strokePx * 0.28f,
        center = center,
        style = Stroke(strokePx * 0.16f, cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawDialProgress(
    center: Offset,
    radius: Float,
    arcTopLeft: Offset,
    arcSize: Size,
    strokePx: Float,
    sweep: Float,
    color: Color,
    colors: EqColors,
) {
    drawArc(
        color = colors.ink.copy(alpha = 0.12f),
        startAngle = -90f + 2f,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = Offset(arcTopLeft.x + 1.dp.toPx(), arcTopLeft.y + 2.dp.toPx()),
        size = arcSize,
        style = Stroke(strokePx, cap = StrokeCap.Round),
    )
    drawArc(
        brush = Brush.sweepGradient(listOf(color.copy(alpha = 0.62f), color, color), center = center),
        startAngle = -90f,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = arcTopLeft,
        size = arcSize,
        style = Stroke(strokePx, cap = StrokeCap.Round),
    )
    val angle = (-90f + sweep) * PI.toFloat() / 180f
    val tip = Offset(center.x + cos(angle) * radius, center.y + sin(angle) * radius)
    drawCircle(color = color.copy(alpha = 0.22f), radius = strokePx * 1.05f, center = tip)
    drawCircle(color = colors.card, radius = strokePx * 0.54f, center = tip)
    drawCircle(color = color, radius = strokePx * 0.28f, center = tip)
}

@Composable
fun MultiRing(
    rings: List<RingSpec>,
    modifier: Modifier = Modifier,
    size: Dp = 156.dp,
    stroke: Dp = 12.dp,
    gap: Dp = 5.dp,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val motion = LocalEqMotion.current
    val animatedProgress = rings.map { ring ->
        animateFloatAsState(
            targetValue = ring.progress.coerceIn(0f, 1f),
            animationSpec = motion.ringFill,
            label = "multiRing",
        )
    }
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = stroke.toPx()
            val gapPx = gap.toPx()
            rings.forEachIndexed { index, spec ->
                val inset = strokePx / 2f + (strokePx + gapPx) * index
                val side = this.size.minDimension - inset * 2f
                if (side <= 0f) return@forEachIndexed
                val topLeft = Offset((this.size.width - side) / 2f, (this.size.height - side) / 2f)
                drawArc(
                    color = spec.trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = Size(side, side),
                    style = Stroke(strokePx, cap = StrokeCap.Round),
                )
                val sweep = 360f * animatedProgress[index].value
                if (sweep > 0f) {
                    drawArc(
                        color = spec.color,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(side, side),
                        style = Stroke(strokePx, cap = StrokeCap.Round),
                    )
                }
            }
        }
        content()
    }
}
