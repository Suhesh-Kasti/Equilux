package com.equilux.core.design.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.equilux.core.design.tokens.EqColors
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.design.tokens.LocalEqMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MomentIcon(
    kind: EqMomentIcon,
    modifier: Modifier = Modifier,
    play: Int = 0,
    size: Dp = 48.dp,
) {
    val colors = LocalEqColors.current
    val motion = LocalEqMotion.current
    val progress = androidx.compose.runtime.remember { Animatable(1f) }
    LaunchedEffect(play, motion.reduced) {
        if (motion.reduced || play == 0) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0f)
            progress.animateTo(1f, motion.moment())
        }
    }
    Canvas(modifier = modifier.size(size)) {
        val p = progress.value
        when (kind) {
            EqMomentIcon.WATER_ADD -> drawWaterAdd(p, colors)
            EqMomentIcon.GOAL_REACHED -> drawGoalReached(p, colors)
            EqMomentIcon.WORKOUT_DONE -> drawWorkoutDone(p, colors)
            EqMomentIcon.SLEEP_LOGGED -> drawSleepLogged(p, colors)
        }
    }
}

private fun DrawScope.drawWaterAdd(
    p: Float,
    colors: EqColors,
) {
    val water = colors.data.water
    val w = size.width
    val h = size.height
    val drop = Path().apply {
        moveTo(w * 0.5f, h * 0.14f)
        cubicTo(w * 0.78f, h * 0.42f, w * 0.80f, h * 0.64f, w * 0.5f, h * 0.84f)
        cubicTo(w * 0.20f, h * 0.64f, w * 0.22f, h * 0.42f, w * 0.5f, h * 0.14f)
        close()
    }
    drawPath(drop, color = water.fill)
    clipPath(drop) {
        val top = h * (0.86f - 0.62f * p.coerceIn(0f, 1f))
        drawRect(color = water.deep, topLeft = Offset(0f, top), size = Size(w, h * 0.9f))
    }
    drawPath(drop, color = water.deep, style = Stroke(w * 0.055f, cap = StrokeCap.Round))
    val rippleRadius = w * (0.18f + 0.34f * p.coerceIn(0f, 1f))
    drawCircle(
        color = water.deep.copy(alpha = ((1f - p) * 0.65f).coerceIn(0f, 1f)),
        radius = rippleRadius,
        center = Offset(w * 0.5f, h * 0.88f),
        style = Stroke(w * 0.04f),
    )
}

private fun DrawScope.drawGoalReached(
    p: Float,
    colors: EqColors,
) {
    val w = size.width
    val h = size.height
    val positive = colors.data.positive
    drawCircle(color = positive.fill.copy(alpha = 0.7f), radius = w * 0.40f, center = center)
    drawCircle(color = positive.deep, radius = w * 0.40f, center = center, style = Stroke(w * 0.045f))
    val check = Path().apply {
        moveTo(w * 0.29f, h * 0.52f)
        lineTo(w * 0.44f, h * 0.67f)
        lineTo(w * 0.73f, h * 0.35f)
    }
    val measure = PathMeasure().also { it.setPath(check, false) }
    val segment = Path()
    measure.getSegment(0f, measure.length * (p.coerceIn(0f, 1f) * 1.15f).coerceAtMost(1f), segment, true)
    drawPath(segment, color = positive.deep, style = Stroke(w * 0.075f, cap = StrokeCap.Round))
    drawSparkles(p, w, h, colors.accent)
}

private fun DrawScope.drawSparkles(
    p: Float,
    w: Float,
    h: Float,
    color: Color,
) {
    val spread = 0.30f + 0.12f * p.coerceIn(0f, 1f)
    val alpha = (0.35f + 0.65f * p.coerceIn(0f, 1f)).coerceIn(0f, 1f)
    val points = listOf(
        Offset(w * (0.5f - spread), h * 0.24f),
        Offset(w * (0.5f + spread), h * 0.28f),
        Offset(w * 0.22f, h * 0.66f),
        Offset(w * 0.80f, h * 0.68f),
    )
    points.forEachIndexed { index, point ->
        val r = w * (0.055f + 0.02f * (index % 2))
        drawStar(point, r, color.copy(alpha = alpha))
    }
}

private fun DrawScope.drawStar(
    center: Offset,
    radius: Float,
    color: Color,
) {
    val path = Path()
    val inner = radius * 0.36f
    for (i in 0 until 8) {
        val angle = (i * 45f - 90f) * PI.toFloat() / 180f
        val r = if (i % 2 == 0) radius else inner
        val x = center.x + cos(angle) * r
        val y = center.y + sin(angle) * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color)
}

private fun DrawScope.drawWorkoutDone(
    p: Float,
    colors: EqColors,
) {
    val gym = colors.data.gym
    val w = size.width
    val h = size.height
    val settle = 1f - p.coerceIn(0f, 1f)
    rotate(degrees = settle * 24f, pivot = center) {
        val plateW = w * 0.13f
        val plateH = h * 0.42f
        val innerH = h * 0.30f
        val cy = h * 0.5f
        drawRoundRect(
            color = gym.deep,
            topLeft = Offset(w * 0.14f, cy - plateH / 2f),
            size = Size(plateW, plateH),
            cornerRadius = CornerRadius(w * 0.05f),
        )
        drawRoundRect(
            color = gym.deep,
            topLeft = Offset(w * 0.73f, cy - plateH / 2f),
            size = Size(plateW, plateH),
            cornerRadius = CornerRadius(w * 0.05f),
        )
        drawRoundRect(
            color = gym.deep.copy(alpha = 0.8f),
            topLeft = Offset(w * 0.27f, cy - innerH / 2f),
            size = Size(w * 0.09f, innerH),
            cornerRadius = CornerRadius(w * 0.04f),
        )
        drawRoundRect(
            color = gym.deep.copy(alpha = 0.8f),
            topLeft = Offset(w * 0.64f, cy - innerH / 2f),
            size = Size(w * 0.09f, innerH),
            cornerRadius = CornerRadius(w * 0.04f),
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(gym.deep, gym.deep.copy(alpha = 0.7f))),
            topLeft = Offset(w * 0.32f, cy - h * 0.04f),
            size = Size(w * 0.36f, h * 0.08f),
            cornerRadius = CornerRadius(h * 0.04f),
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.35f),
            topLeft = Offset(w * 0.16f, cy - plateH * 0.36f),
            size = Size(plateW * 0.35f, plateH * 0.5f),
            cornerRadius = CornerRadius(w * 0.025f),
        )
    }
}

private fun DrawScope.drawSleepLogged(
    p: Float,
    colors: EqColors,
) {
    val sleep = colors.data.sleep
    val w = size.width
    val h = size.height
    val moon = Path().apply {
        moveTo(w * 0.58f, h * 0.16f)
        cubicTo(w * 0.30f, h * 0.20f, w * 0.20f, h * 0.48f, w * 0.34f, h * 0.70f)
        cubicTo(w * 0.42f, h * 0.86f, w * 0.66f, h * 0.88f, w * 0.78f, h * 0.74f)
        cubicTo(w * 0.56f, h * 0.78f, w * 0.38f, h * 0.56f, w * 0.44f, h * 0.32f)
        cubicTo(w * 0.46f, h * 0.25f, w * 0.52f, h * 0.20f, w * 0.58f, h * 0.16f)
        close()
    }
    drawPath(moon, color = sleep.deep)
    drawCircle(color = sleep.deep.copy(alpha = 0.25f), radius = w * 0.06f, center = Offset(w * 0.74f, h * 0.30f))
    val lidY = h * (0.52f + 0.08f * (p.coerceIn(0f, 1f) - 0.5f))
    val lid = Path().apply {
        moveTo(w * 0.24f, lidY)
        quadraticTo(w * 0.34f, lidY + h * 0.07f, w * 0.46f, lidY)
    }
    drawPath(
        path = lid,
        color = colors.ink.copy(alpha = 0.75f),
        style = Stroke(w * 0.045f, cap = StrokeCap.Round),
    )
    drawStar(Offset(w * 0.78f, h * 0.64f), w * (0.045f + 0.03f * p), colors.accent.copy(alpha = 0.6f + 0.4f * p))
}
