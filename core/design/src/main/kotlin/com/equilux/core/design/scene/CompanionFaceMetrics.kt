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

internal data class CompanionFaceMetrics(
    val eyeY: Float,
    val cheekY: Float,
    val mouthY: Float,
    val eyeSpread: Float = 0.10f,
    val cheekSpread: Float = 0.20f,
)

internal fun companionFaceMetrics(style: EqCompanionStyle): CompanionFaceMetrics =
    when (style) {
        EqCompanionStyle.BLOB, EqCompanionStyle.CLOUD, EqCompanionStyle.MOON -> {
            CompanionFaceMetrics(eyeY = 0.48f, cheekY = 0.58f, mouthY = 0.61f)
        }

        EqCompanionStyle.SPROUT -> {
            CompanionFaceMetrics(eyeY = 0.58f, cheekY = 0.67f, mouthY = 0.71f)
        }

        EqCompanionStyle.STAR -> {
            CompanionFaceMetrics(eyeY = 0.49f, cheekY = 0.59f, mouthY = 0.63f)
        }

        EqCompanionStyle.BUNNY -> {
            CompanionFaceMetrics(eyeY = 0.59f, cheekY = 0.67f, mouthY = 0.72f)
        }

        EqCompanionStyle.DEWDROP -> {
            CompanionFaceMetrics(eyeY = 0.53f, cheekY = 0.63f, mouthY = 0.67f)
        }

        EqCompanionStyle.BAKHRI -> {
            CompanionFaceMetrics(
                eyeY = 0.53f,
                cheekY = 0.63f,
                mouthY = 0.715f,
                eyeSpread = 0.10f,
                cheekSpread = 0.235f,
            )
        }
    }

internal fun DrawScope.drawSproutBody(
    frame: LayerFrame,
    colors: EqColors,
) {
    val w = size.width
    val h = size.height
    val positive = colors.data.positive
    val sway = sin(frame.timeSeconds * 1.45f) * 7f + frame.kick * 12f
    drawSproutLeaf(
        pivot = Offset(w * 0.5f, h * 0.44f),
        path = sproutLeafPath(w, h, left = true),
        angle = sway,
        fill = positive.fill,
        stroke = positive.deep,
        w = w,
    )
    drawSproutLeaf(
        pivot = Offset(w * 0.5f, h * 0.44f),
        path = sproutLeafPath(w, h, left = false),
        angle = -sway * 0.85f,
        fill = positive.fill,
        stroke = positive.deep,
        w = w,
    )
    val body = Path().apply {
        moveTo(w * 0.50f, h * 0.40f)
        cubicTo(w * 0.72f, h * 0.40f, w * 0.78f, h * 0.60f, w * 0.75f, h * 0.75f)
        cubicTo(w * 0.71f, h * 0.88f, w * 0.29f, h * 0.88f, w * 0.25f, h * 0.75f)
        cubicTo(w * 0.22f, h * 0.60f, w * 0.28f, h * 0.40f, w * 0.50f, h * 0.40f)
        close()
    }
    drawPath(
        path = body,
        brush = Brush.verticalGradient(
            listOf(positive.fill, colors.accentContainer.copy(alpha = 0.95f)),
            startY = h * 0.40f,
            endY = h * 0.88f,
        ),
    )
    drawPath(path = body, color = positive.deep, style = Stroke(w * 0.022f, join = StrokeJoin.Round))
    drawOval(
        color = Color.White.copy(alpha = 0.36f),
        topLeft = Offset(w * 0.35f, h * 0.47f),
        size = Size(w * 0.10f, h * 0.08f),
    )
}

private fun DrawScope.drawSproutLeaf(
    pivot: Offset,
    path: Path,
    angle: Float,
    fill: Color,
    stroke: Color,
    w: Float,
) {
    rotate(degrees = angle, pivot = pivot) {
        drawPath(path, color = fill)
        drawPath(path, color = stroke, style = Stroke(w * 0.022f, join = StrokeJoin.Round))
    }
}

private fun sproutLeafPath(
    w: Float,
    h: Float,
    left: Boolean,
): Path {
    val dir = if (left) -1f else 1f
    val x0 = w * 0.50f
    val tipX = w * (0.50f + dir * 0.30f)
    val tipY = h * 0.10f
    return Path().apply {
        moveTo(x0, h * 0.43f)
        cubicTo(w * (0.50f + dir * 0.14f), h * 0.36f, w * (0.50f + dir * 0.30f), h * 0.24f, tipX, tipY)
        cubicTo(w * (0.50f + dir * 0.08f), h * 0.14f, w * (0.50f + dir * 0.02f), h * 0.28f, x0, h * 0.43f)
        close()
    }
}

internal fun DrawScope.drawStarBody(
    frame: LayerFrame,
    colors: EqColors,
) {
    val w = size.width
    val h = size.height
    val center = Offset(w * 0.5f, h * 0.5f)
    val pair = colors.data.carbs
    drawStarOrbit(frame, w, h, colors)
    val tilt = sin(frame.timeSeconds * 0.95f) * 4f + frame.kick * 9f
    rotate(degrees = tilt, pivot = center) {
        val star = starShape(center = center, radius = w * 0.34f, innerRatio = 0.52f, points = 5)
        drawPath(
            path = star,
            brush = Brush.radialGradient(
                listOf(pair.fill, pair.deep.copy(alpha = 0.86f)),
                center = center,
                radius = w * 0.36f,
            ),
        )
        drawPath(path = star, color = pair.deep, style = Stroke(w * 0.022f, join = StrokeJoin.Round))
        drawOval(
            color = Color.White.copy(alpha = 0.42f),
            topLeft = Offset(w * 0.39f, h * 0.37f),
            size = Size(w * 0.10f, h * 0.07f),
        )
    }
}

private fun DrawScope.drawStarOrbit(
    frame: LayerFrame,
    w: Float,
    h: Float,
    colors: EqColors,
) {
    val center = Offset(w * 0.5f, h * 0.5f)
    repeat(3) { index ->
        val angle = frame.timeSeconds * 0.78f + index * (2f * PI.toFloat() / 3f)
        val point = Offset(
            x = center.x + cos(angle) * w * 0.43f,
            y = center.y + sin(angle) * h * 0.39f,
        )
        val twinkle = (0.45f + 0.35f * sin(frame.timeSeconds * 2.1f + index * 1.7f)).coerceIn(0.15f, 0.85f)
        val color = when (index % 3) {
            0 -> colors.accent
            1 -> colors.data.warning.deep
            else -> colors.data.sleep.deep
        }
        drawPath(
            path = starShape(point, w * 0.045f, innerRatio = 0.32f, points = 4),
            color = color.copy(alpha = twinkle),
        )
    }
}

internal fun DrawScope.drawBunnyBody(
    frame: LayerFrame,
    colors: EqColors,
) {
    val w = size.width
    val h = size.height
    val pink = colors.data.fat
    val sway = sin(frame.timeSeconds * 1.95f) * 5f + frame.kick * 12f
    drawBunnyEar(
        pivot = Offset(w * 0.40f, h * 0.48f),
        path = bunnyEarPath(w, h, left = true),
        angle = -sway,
        colors = colors,
        pink = pink,
        w = w,
    )
    drawBunnyEar(
        pivot = Offset(w * 0.60f, h * 0.48f),
        path = bunnyEarPath(w, h, left = false),
        angle = sway * 0.9f,
        colors = colors,
        pink = pink,
        w = w,
    )
    val body = Path().apply {
        moveTo(w * 0.50f, h * 0.42f)
        cubicTo(w * 0.74f, h * 0.42f, w * 0.82f, h * 0.58f, w * 0.78f, h * 0.73f)
        cubicTo(w * 0.74f, h * 0.87f, w * 0.26f, h * 0.87f, w * 0.22f, h * 0.73f)
        cubicTo(w * 0.18f, h * 0.58f, w * 0.26f, h * 0.42f, w * 0.50f, h * 0.42f)
        close()
    }
    drawPath(
        path = body,
        brush = Brush.verticalGradient(
            listOf(colors.card, colors.accentContainer.copy(alpha = 0.95f)),
            startY = h * 0.42f,
            endY = h * 0.88f,
        ),
    )
    drawPath(path = body, color = colors.accent, style = Stroke(w * 0.022f, join = StrokeJoin.Round))
    drawBunnyDetails(w, h, colors, pink)
    drawBoolTail(w, h, colors)
}

private fun DrawScope.drawBunnyEar(
    pivot: Offset,
    path: Path,
    angle: Float,
    colors: EqColors,
    pink: com.equilux.core.design.tokens.EqColorPair,
    w: Float,
) {
    rotate(degrees = angle, pivot = pivot) {
        drawPath(path, color = colors.card)
        drawPath(path, color = colors.accent, style = Stroke(w * 0.022f, join = StrokeJoin.Round))
    }
    rotate(degrees = angle * 0.7f, pivot = pivot) {
        val inner = Path().apply {
            moveTo(path.getBounds().center.x, path.getBounds().top + path.getBounds().height * 0.18f)
            cubicTo(
                path.getBounds().left + path.getBounds().width * 0.62f,
                path.getBounds().top + path.getBounds().height * 0.32f,
                path.getBounds().left + path.getBounds().width * 0.60f,
                path.getBounds().bottom - path.getBounds().height * 0.24f,
                path.getBounds().center.x,
                path.getBounds().bottom - path.getBounds().height * 0.10f,
            )
            cubicTo(
                path.getBounds().left + path.getBounds().width * 0.36f,
                path.getBounds().bottom - path.getBounds().height * 0.24f,
                path.getBounds().left + path.getBounds().width * 0.40f,
                path.getBounds().top + path.getBounds().height * 0.32f,
                path.getBounds().center.x,
                path.getBounds().top + path.getBounds().height * 0.18f,
            )
            close()
        }
        drawPath(inner, color = pink.fill.copy(alpha = 0.85f))
    }
}

private fun bunnyEarPath(
    w: Float,
    h: Float,
    left: Boolean,
): Path {
    val dir = if (left) -1f else 1f

    fun x(offset: Float): Float = w * (0.50f + dir * offset)
    return Path().apply {
        moveTo(x(0.10f), h * 0.52f)
        cubicTo(x(0.22f), h * 0.32f, x(0.20f), h * 0.10f, x(0.12f), h * 0.06f)
        cubicTo(x(0.02f), h * 0.09f, x(0.0f), h * 0.30f, x(0.03f), h * 0.52f)
        close()
    }
}

private fun DrawScope.drawBunnyDetails(
    w: Float,
    h: Float,
    colors: EqColors,
    pink: com.equilux.core.design.tokens.EqColorPair,
) {
    drawOval(
        color = pink.deep.copy(alpha = 0.7f),
        topLeft = Offset(w * 0.455f, h * 0.655f),
        size = Size(w * 0.09f, h * 0.05f),
    )
    val whisker = colors.secondaryText.copy(alpha = 0.5f)
    val stroke = w * 0.012f
    drawLine(whisker, Offset(w * 0.30f, h * 0.67f), Offset(w * 0.38f, h * 0.69f), stroke, StrokeCap.Round)
    drawLine(whisker, Offset(w * 0.30f, h * 0.71f), Offset(w * 0.38f, h * 0.71f), stroke, StrokeCap.Round)
    drawLine(whisker, Offset(w * 0.70f, h * 0.67f), Offset(w * 0.62f, h * 0.69f), stroke, StrokeCap.Round)
    drawLine(whisker, Offset(w * 0.70f, h * 0.71f), Offset(w * 0.62f, h * 0.71f), stroke, StrokeCap.Round)
    drawOval(
        color = Color.White.copy(alpha = 0.35f),
        topLeft = Offset(w * 0.34f, h * 0.49f),
        size = Size(w * 0.10f, h * 0.07f),
    )
}

private fun DrawScope.drawBoolTail(
    w: Float,
    h: Float,
    colors: EqColors,
) {
    drawCircle(
        color = colors.accentContainer,
        radius = w * 0.055f,
        center = Offset(w * 0.80f, h * 0.78f),
    )
    drawCircle(
        color = colors.accent.copy(alpha = 0.65f),
        radius = w * 0.055f,
        center = Offset(w * 0.80f, h * 0.78f),
        style = Stroke(w * 0.016f),
    )
}

internal fun DrawScope.drawDewdropBody(
    frame: LayerFrame,
    colors: EqColors,
) {
    val w = size.width
    val h = size.height
    val water = colors.data.water
    drawDewBubbles(frame, w, h, colors)
    val drop = dropShape(w * 0.92f, h * 0.92f)
    translate(left = w * 0.04f, top = h * 0.03f) {
        drawPath(
            path = drop,
            brush = Brush.verticalGradient(
                listOf(water.fill, water.deep.copy(alpha = 0.86f)),
                startY = h * 0.12f,
                endY = h * 0.86f,
            ),
        )
        drawPath(path = drop, color = water.deep, style = Stroke(w * 0.022f, join = StrokeJoin.Round))
        drawOval(
            color = Color.White.copy(alpha = 0.44f),
            topLeft = Offset(w * 0.34f, h * 0.34f),
            size = Size(w * 0.09f, h * 0.16f),
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.22f),
            radius = w * 0.03f,
            center = Offset(w * 0.44f, h * 0.61f),
        )
    }
}

private fun DrawScope.drawDewBubbles(
    frame: LayerFrame,
    w: Float,
    h: Float,
    colors: EqColors,
) {
    val water = colors.data.water
    repeat(3) { index ->
        val loop = (((frame.timeSeconds * 0.19f + index * 0.34f) % 1f) + 1f) % 1f
        val side = if (index % 2 == 0) 0.18f else 0.82f
        val x = w * side + sin((frame.timeSeconds + index) * 1.55f) * w * 0.025f
        val y = h * (0.72f - loop * 0.56f)
        val radius = w * (0.026f + 0.012f * (index % 2))
        val alpha = (sin(loop * PI.toFloat()).coerceAtLeast(0f) * 0.75f)
        drawCircle(color = water.deep.copy(alpha = alpha * 0.28f), radius = radius * 1.15f, center = Offset(x, y))
        drawCircle(
            color = Color.White.copy(alpha = alpha * 0.72f),
            radius = radius,
            center = Offset(x, y),
            style = Stroke(w * 0.012f),
        )
    }
}

internal fun DrawScope.drawCompanionStyleExtras(
    frame: LayerFrame,
    style: EqCompanionStyle,
    colors: EqColors,
) {
    val k = frame.kick
    if (k <= 0.02f) return
    val w = size.width
    val h = size.height
    val alpha = k.coerceIn(0f, 1f)
    when (style) {
        EqCompanionStyle.SPROUT -> drawSproutExtras(frame, w, h, colors, alpha)
        EqCompanionStyle.STAR -> drawStarExtras(w, h, colors, alpha)
        EqCompanionStyle.BUNNY -> drawBunnyExtras(w, h, colors, alpha)
        EqCompanionStyle.DEWDROP -> drawDewExtras(w, h, colors, alpha)
        EqCompanionStyle.BAKHRI -> drawBakhriExtras(frame, w, h, colors, alpha)
        else -> Unit
    }
}

private fun DrawScope.drawSproutExtras(
    frame: LayerFrame,
    w: Float,
    h: Float,
    colors: EqColors,
    alpha: Float,
) {
    val spread = 0.36f + 0.10f * (1f - alpha)
    val color = colors.data.positive.deep
    for (index in 0 until 4) {
        val angle = frame.timeSeconds * 1.25f + index * (PI.toFloat() / 2f)
        val point = Offset(
            w * 0.5f + cos(angle) * w * spread,
            h * 0.42f + sin(angle) * h * spread * 0.55f,
        )
        drawCircle(color = color.copy(alpha = alpha * 0.65f), radius = w * 0.026f, center = point)
        drawCircle(color = Color.White.copy(alpha = alpha * 0.35f), radius = w * 0.010f, center = point)
    }
}

private fun DrawScope.drawStarExtras(
    w: Float,
    h: Float,
    colors: EqColors,
    alpha: Float,
) {
    val center = Offset(w * 0.5f, h * 0.5f)
    repeat(5) { index ->
        val angle = index * (2f * PI.toFloat() / 5f) - PI.toFloat() / 2f
        val distance = w * (0.34f + 0.14f * (1f - alpha))
        val point = Offset(center.x + cos(angle) * distance, center.y + sin(angle) * distance)
        drawPath(
            path = starShape(point, w * 0.045f, innerRatio = 0.32f, points = 4),
            color = colors.data.carbs.deep
                .copy(alpha = alpha * 0.8f),
        )
    }
}

private fun DrawScope.drawBunnyExtras(
    w: Float,
    h: Float,
    colors: EqColors,
    alpha: Float,
) {
    val color = colors.data.fat.deep
    val hearts = listOf(Offset(w * 0.24f, h * 0.28f), Offset(w * 0.78f, h * 0.24f), Offset(w * 0.82f, h * 0.48f))
    hearts.forEachIndexed { index, point ->
        val radius = w * (0.05f - 0.008f * index)
        val cx = point.x
        val cy = point.y - (1f - alpha) * h * 0.12f
        val path = Path().apply {
            moveTo(cx, cy + radius)
            cubicTo(cx - radius * 1.4f, cy + radius * 0.2f, cx - radius * 0.8f, cy - radius, cx, cy - radius * 0.25f)
            cubicTo(cx + radius * 0.8f, cy - radius, cx + radius * 1.4f, cy + radius * 0.2f, cx, cy + radius)
            close()
        }
        drawPath(path, color = color.copy(alpha = alpha * 0.75f))
    }
}

private fun DrawScope.drawDewExtras(
    w: Float,
    h: Float,
    colors: EqColors,
    alpha: Float,
) {
    val water = colors.data.water
    drawCircle(
        color = water.deep.copy(alpha = alpha * 0.45f),
        radius = w * (0.30f + 0.18f * (1f - alpha)),
        center = Offset(w * 0.5f, h * 0.58f),
        style = Stroke(w * 0.018f),
    )
    repeat(3) { index ->
        val angle = index * (2f * PI.toFloat() / 3f) - PI.toFloat() / 2f
        val point = Offset(
            w * 0.5f + cos(angle) * w * (0.30f + 0.12f * (1f - alpha)),
            h * 0.52f + sin(angle) * h * (0.26f + 0.10f * (1f - alpha)),
        )
        drawCircle(color = water.fill.copy(alpha = alpha * 0.85f), radius = w * 0.03f, center = point)
        drawCircle(
            color = water.deep.copy(alpha = alpha * 0.7f),
            radius = w * 0.03f,
            center = point,
            style = Stroke(w * 0.012f),
        )
    }
}
