package com.equilux.core.design.scene

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import com.equilux.core.design.tokens.EqColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun DrawScope.drawBakhriBody(
    frame: LayerFrame,
    colors: EqColors,
    showBeard: Boolean = true,
) {
    val w = size.width
    val h = size.height
    val warm = colors.data.warning
    val pink = colors.data.fat
    val outline = warm.deep.copy(alpha = 0.78f)
    val t = frame.timeSeconds
    val bob = sin(t * 1.1f) * h * 0.014f + frame.kick * h * 0.03f
    val earFlap = sin(t * 1.7f) * 6f + frame.kick * 14f
    translate(top = bob) {
        drawBakhriEar(w, h, left = true, angle = earFlap + 18f, colors = colors, pink = pink.fill, outline = outline)
        drawBakhriEar(w, h, left = false, angle = -earFlap - 18f, colors = colors, pink = pink.fill, outline = outline)
        drawBakhriHorns(w, h, warm.fill, outline)
        val head = bakhriHeadPath(w, h)
        drawPath(
            path = head,
            brush = Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.92f), colors.card, warm.fill.copy(alpha = 0.52f)),
                startY = h * 0.30f,
                endY = h * 0.88f,
            ),
        )
        drawPath(path = head, color = outline, style = Stroke(w * 0.021f, join = StrokeJoin.Round))
        if (showBeard) drawBakhriBeard(w, h, outline, t, frame.kick)
        drawOval(
            color = Color.White.copy(alpha = 0.42f),
            topLeft = Offset(w * 0.30f, h * 0.38f),
            size = Size(w * 0.10f, h * 0.065f),
        )
    }
}

internal fun DrawScope.drawBakhriFace(
    frame: LayerFrame,
    mood: LumiMood,
    colors: EqColors,
) {
    val w = size.width
    val h = size.height
    val ink = colors.ink
    val pink = colors.data.fat.deep
    val blink = (frame.timeSeconds % 5.4f) > 5.22f
    val eyeY = h * 0.545f
    val eyeSpread = w * 0.115f
    val eyeRadius = w * 0.034f
    listOf(-1f, 1f).forEach { dir ->
        val cx = w * 0.5f + dir * eyeSpread
        if (blink || mood == LumiMood.SLEEPY) {
            val path = Path().apply {
                moveTo(cx - w * 0.045f, eyeY)
                quadraticTo(cx, eyeY + w * 0.03f, cx + w * 0.045f, eyeY)
            }
            drawPath(path, color = ink, style = Stroke(w * 0.02f, cap = StrokeCap.Round))
        } else if (mood == LumiMood.HAPPY || mood == LumiMood.HOP) {
            val path = Path().apply {
                moveTo(cx - w * 0.045f, eyeY + w * 0.012f)
                quadraticTo(cx, eyeY - w * 0.04f, cx + w * 0.045f, eyeY + w * 0.012f)
            }
            drawPath(path, color = ink, style = Stroke(w * 0.02f, cap = StrokeCap.Round))
        } else {
            drawCircle(color = ink, radius = eyeRadius, center = Offset(cx, eyeY))
            drawCircle(
                color = Color.White.copy(alpha = 0.92f),
                radius = eyeRadius * 0.34f,
                center = Offset(cx - eyeRadius * 0.32f, eyeY - eyeRadius * 0.36f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.55f),
                radius = eyeRadius * 0.16f,
                center = Offset(cx + eyeRadius * 0.34f, eyeY + eyeRadius * 0.38f),
            )
        }
        drawOval(
            color = pink.copy(alpha = 0.28f),
            topLeft = Offset(w * 0.5f + dir * w * 0.245f - w * 0.055f, h * 0.635f - h * 0.025f),
            size = Size(w * 0.11f, h * 0.05f),
        )
    }
    val noseColor = pink.copy(alpha = 0.82f)
    drawOval(
        color = noseColor,
        topLeft = Offset(w * 0.462f, h * 0.648f),
        size = Size(w * 0.076f, h * 0.05f),
    )
    drawOval(
        color = Color.White.copy(alpha = 0.42f),
        topLeft = Offset(w * 0.478f, h * 0.652f),
        size = Size(w * 0.02f, h * 0.012f),
    )
    val mouthColor = ink.copy(alpha = 0.88f)
    val leftMouth = Path().apply {
        moveTo(w * 0.5f, h * 0.695f)
        quadraticTo(w * 0.47f, h * 0.735f, w * 0.435f, h * 0.715f)
    }
    val rightMouth = Path().apply {
        moveTo(w * 0.5f, h * 0.695f)
        quadraticTo(w * 0.53f, h * 0.735f, w * 0.565f, h * 0.715f)
    }
    drawPath(leftMouth, color = mouthColor, style = Stroke(w * 0.019f, cap = StrokeCap.Round))
    drawPath(rightMouth, color = mouthColor, style = Stroke(w * 0.019f, cap = StrokeCap.Round))
}

private fun DrawScope.drawBakhriHorns(
    w: Float,
    h: Float,
    fill: Color,
    outline: Color,
) {
    listOf(-1f, 1f).forEach { dir ->
        val path = Path().apply {
            moveTo(w * (0.50f + dir * 0.095f), h * 0.355f)
            cubicTo(
                w * (0.50f + dir * 0.105f),
                h * 0.24f,
                w * (0.50f + dir * 0.19f),
                h * 0.18f,
                w * (0.50f + dir * 0.24f),
                h * 0.235f,
            )
        }
        drawPath(path, color = outline, style = Stroke(w * 0.058f, cap = StrokeCap.Round))
        drawPath(path, color = fill, style = Stroke(w * 0.032f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawBakhriEar(
    w: Float,
    h: Float,
    left: Boolean,
    angle: Float,
    colors: EqColors,
    pink: Color,
    outline: Color,
) {
    val dir = if (left) -1f else 1f
    val pivot = Offset(w * (0.50f + dir * 0.22f), h * 0.50f)
    rotate(degrees = angle, pivot = pivot) {
        val ear = Path().apply {
            moveTo(w * (0.50f + dir * 0.21f), h * 0.475f)
            cubicTo(
                w * (0.50f + dir * 0.37f),
                h * 0.45f,
                w * (0.50f + dir * 0.44f),
                h * 0.55f,
                w * (0.50f + dir * 0.40f),
                h * 0.635f,
            )
            cubicTo(
                w * (0.50f + dir * 0.31f),
                h * 0.60f,
                w * (0.50f + dir * 0.26f),
                h * 0.555f,
                w * (0.50f + dir * 0.21f),
                h * 0.53f,
            )
            close()
        }
        drawPath(ear, color = colors.card)
        drawPath(ear, color = outline, style = Stroke(w * 0.019f, join = StrokeJoin.Round))
        val inner = Path().apply {
            moveTo(w * (0.50f + dir * 0.245f), h * 0.505f)
            cubicTo(
                w * (0.50f + dir * 0.34f),
                h * 0.49f,
                w * (0.50f + dir * 0.385f),
                h * 0.55f,
                w * (0.50f + dir * 0.37f),
                h * 0.595f,
            )
            cubicTo(
                w * (0.50f + dir * 0.32f),
                h * 0.57f,
                w * (0.50f + dir * 0.28f),
                h * 0.54f,
                w * (0.50f + dir * 0.245f),
                h * 0.53f,
            )
            close()
        }
        drawPath(inner, color = pink.copy(alpha = 0.72f))
    }
}

private fun bakhriHeadPath(
    w: Float,
    h: Float,
): Path =
    Path().apply {
        moveTo(w * 0.50f, h * 0.32f)
        cubicTo(w * 0.69f, h * 0.32f, w * 0.79f, h * 0.45f, w * 0.77f, h * 0.61f)
        cubicTo(w * 0.75f, h * 0.79f, w * 0.66f, h * 0.87f, w * 0.50f, h * 0.87f)
        cubicTo(w * 0.34f, h * 0.87f, w * 0.25f, h * 0.79f, w * 0.23f, h * 0.61f)
        cubicTo(w * 0.21f, h * 0.45f, w * 0.31f, h * 0.32f, w * 0.50f, h * 0.32f)
        close()
    }

private fun DrawScope.drawBakhriBeard(
    w: Float,
    h: Float,
    outline: Color,
    time: Float,
    kick: Float,
) {
    val sway = sin(time * 1.5f) * w * 0.022f + kick * w * 0.035f
    val beard = Path().apply {
        moveTo(w * 0.455f, h * 0.835f)
        quadraticTo(w * 0.48f + sway * 0.4f, h * 0.90f, w * 0.50f + sway, h * 0.955f)
        quadraticTo(w * 0.53f + sway * 0.4f, h * 0.90f, w * 0.545f, h * 0.835f)
        quadraticTo(w * 0.50f, h * 0.87f, w * 0.455f, h * 0.835f)
        close()
    }
    drawPath(beard, color = Color.White.copy(alpha = 0.92f))
    drawPath(beard, color = outline, style = Stroke(w * 0.017f, join = StrokeJoin.Round))
}

internal fun DrawScope.drawBakhriExtras(
    frame: LayerFrame,
    w: Float,
    h: Float,
    colors: EqColors,
    alpha: Float,
) {
    val green = colors.data.positive
    val gold = colors.data.warning
    repeat(4) { index ->
        val side = if (index % 2 == 0) 0.16f else 0.84f
        val baseY = h * 0.86f
        val lean = (if (index % 2 == 0) -1f else 1f) * w * 0.065f * (0.6f + alpha * 0.4f)
        val blade = Path().apply {
            moveTo(w * side, baseY)
            quadraticTo(w * side + lean * 0.4f, baseY - h * 0.08f, w * side + lean, baseY - h * (0.10f + 0.04f * alpha))
        }
        drawPath(
            blade,
            color = green.deep.copy(alpha = alpha * 0.85f),
            style = Stroke(w * 0.018f, cap = StrokeCap.Round),
        )
    }
    repeat(3) { index ->
        val angle = frame.timeSeconds * 0.8f + index * (2f * PI.toFloat() / 3f)
        val point = Offset(
            x = w * 0.5f + cos(angle) * w * (0.34f + 0.06f * (1f - alpha)),
            y = h * 0.27f + sin(angle) * h * (0.16f + 0.05f * (1f - alpha)),
        )
        drawPath(
            path = starShape(point, w * 0.038f, innerRatio = 0.34f, points = 4),
            color = gold.deep.copy(
                alpha =
                    alpha * 0.85f,
            ),
        )
    }
}
