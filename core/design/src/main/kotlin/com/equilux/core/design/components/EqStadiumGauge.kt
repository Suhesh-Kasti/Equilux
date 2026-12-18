package com.equilux.core.design.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.design.tokens.LocalEqMotion

@Composable
fun StadiumRingGauge(
    progress: Float,
    modifier: Modifier = Modifier,
    secondaryProgress: Float = 0f,
    strokeWidth: Dp = 15.dp,
    color: Color = LocalEqColors.current.accent,
    innerColor: Color = LocalEqColors.current.data.sleep.deep,
    trackColor: Color = LocalEqColors.current.chip,
    innerTrackColor: Color = LocalEqColors.current.chip.copy(alpha = 0.78f),
    content: @Composable BoxScope.() -> Unit = {},
) {
    val motion = LocalEqMotion.current
    val animated = animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = motion.ringFill,
        label = "stadiumProgress",
    )
    val innerAnimated = animateFloatAsState(
        targetValue = secondaryProgress.coerceIn(0f, 1f),
        animationSpec = motion.ringFill,
        label = "stadiumSecondary",
    )
    Box(
        modifier = modifier
            .height(208.dp)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(progress.coerceIn(0f, 1f), 0f..1f)
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawStadiumGauge(
                animated.value,
                innerAnimated.value,
                strokeWidth.toPx(),
                color,
                innerColor,
                trackColor,
                innerTrackColor,
            )
        }
        content()
    }
}

private fun DrawScope.drawStadiumGauge(
    progress: Float,
    secondary: Float,
    stroke: Float,
    color: Color,
    innerColor: Color,
    trackColor: Color,
    innerTrackColor: Color,
) {
    val inset = stroke / 2f + 3.dp.toPx()
    val outer = stadiumPath(Rect(inset, inset, size.width - inset, size.height - inset))
    val outerMeasure = PathMeasure().apply { setPath(outer, false) }
    drawPath(outer, trackColor, style = Stroke(stroke, cap = StrokeCap.Round))
    drawStadiumSegment(outerMeasure, progress, color, stroke)
    drawStadiumKnob(outerMeasure, progress, color, stroke)
    val innerInset = inset + stroke + 9.dp.toPx()
    val inner = stadiumPath(Rect(innerInset, innerInset, size.width - innerInset, size.height - innerInset))
    val innerMeasure = PathMeasure().apply { setPath(inner, false) }
    val innerStroke = stroke * 0.30f
    if (innerMeasure.length > 0f) {
        drawPath(inner, innerTrackColor, style = Stroke(innerStroke, cap = StrokeCap.Round))
        val segment = Path().apply { innerMeasure.getSegment(0f, innerMeasure.length * secondary, this, true) }
        if (secondary > 0.005f) {
            drawPath(segment, innerColor, style = Stroke(innerStroke, cap = StrokeCap.Round))
        }
    }
}

private fun stadiumPath(rect: Rect): Path {
    val radius = rect.height / 2f
    return Path().apply { addRoundRect(RoundRect(rect, CornerRadius(radius, radius))) }
}

private fun DrawScope.drawStadiumSegment(
    measure: PathMeasure,
    progress: Float,
    color: Color,
    stroke: Float,
) {
    if (progress <= 0.002f) return
    val segment = Path().apply { measure.getSegment(0f, measure.length * progress, this, true) }
    drawPath(segment, color.copy(alpha = 0.18f), style = Stroke(stroke * 1.18f, cap = StrokeCap.Round))
    drawPath(segment, color, style = Stroke(stroke, cap = StrokeCap.Round))
    val highlight = Path().apply { measure.getSegment(0f, measure.length * progress * 0.55f, this, true) }
    drawPath(
        highlight,
        lerp(color, Color.White, 0.28f).copy(alpha = 0.55f),
        style = Stroke(stroke * 0.28f, cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawStadiumKnob(
    measure: PathMeasure,
    progress: Float,
    color: Color,
    stroke: Float,
) {
    if (progress <= 0.002f) return
    val position = measure.getPosition(measure.length * progress.coerceIn(0f, 0.999f))
    drawCircle(color = color.copy(alpha = 0.24f), radius = stroke * 1.10f, center = position)
    drawCircle(color = Color.White, radius = stroke * 0.68f, center = position)
    drawCircle(color = color, radius = stroke * 0.45f, center = position)
}
