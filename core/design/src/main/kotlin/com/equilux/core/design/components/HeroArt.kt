package com.equilux.core.design.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun DrawScope.drawHeroBackdrop(accent: Color) {
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(
                lerp(accent, Color.White, 0.24f),
                accent,
                lerp(accent, Color.Black, 0.55f),
            ),
            start = Offset.Zero,
            end = Offset(size.width, size.height * 1.1f),
        ),
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
            center = Offset(size.width * 0.82f, size.height * 0.18f),
            radius = size.width * 0.55f,
        ),
        radius = size.width * 0.55f,
        center = Offset(size.width * 0.82f, size.height * 0.18f),
    )
    val orbitCenter = Offset(size.width * 0.80f, size.height * 0.46f)
    drawCircle(
        color = Color.White.copy(alpha = 0.12f),
        radius = size.height * 0.38f,
        center = orbitCenter,
        style = Stroke(1.5.dp.toPx()),
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.08f),
        radius = size.height * 0.48f,
        center = orbitCenter,
        style = Stroke(1.dp.toPx()),
    )
    drawRect(
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0f to Color.Transparent,
                0.42f to Color.White.copy(alpha = 0.10f),
                0.58f to Color.White.copy(alpha = 0.04f),
                1f to Color.Transparent,
            ),
            start = Offset.Zero,
            end = Offset(size.width, size.height),
        ),
    )
}

@Composable
internal fun HeroDumbbell(
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) { drawDumbbell(accent) }
}

internal fun DrawScope.drawDumbbell(accent: Color) {
    val w = size.width
    val h = size.height
    val center = Offset(w * 0.5f, h * 0.5f)
    val cream = Color(0xFFFFF6E8)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
            center = center,
            radius = w * 0.50f,
        ),
        radius = w * 0.50f,
        center = center,
    )
    rotate(degrees = -20f, pivot = center) {
        drawHandle(center, w, h, cream)
        drawOuterPlate(Offset(center.x - w * 0.27f, center.y), w, h, accent, cream)
        drawOuterPlate(Offset(center.x + w * 0.27f, center.y), w, h, accent, cream)
        drawInnerPlate(Offset(center.x - w * 0.17f, center.y), w, h, accent)
        drawInnerPlate(Offset(center.x + w * 0.17f, center.y), w, h, accent)
    }
    drawSparkles(center, w)
}

internal fun DrawScope.drawHandle(
    center: Offset,
    w: Float,
    h: Float,
    cream: Color,
) {
    val handleW = w * 0.34f
    val handleH = h * 0.10f
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(cream, lerp(cream, Color(0xFFB9B2C8), 0.45f), Color(0xFF7E7890)),
            startY = center.y - handleH / 2f,
            endY = center.y + handleH / 2f,
        ),
        topLeft = Offset(center.x - handleW / 2f, center.y - handleH / 2f),
        size = Size(handleW, handleH),
        cornerRadius = CornerRadius(handleH / 2f, handleH / 2f),
    )
    repeat(3) { index ->
        val x = center.x - handleW * 0.22f + index * handleW * 0.22f
        drawLine(
            color = Color.Black.copy(alpha = 0.16f),
            start = Offset(x, center.y - handleH * 0.30f),
            end = Offset(x, center.y + handleH * 0.30f),
            strokeWidth = 1.4.dp.toPx(),
        )
    }
}

internal fun DrawScope.drawOuterPlate(
    center: Offset,
    w: Float,
    h: Float,
    accent: Color,
    cream: Color,
) {
    val plateW = w * 0.16f
    val plateH = h * 0.56f
    val topLeft = Offset(center.x - plateW / 2f, center.y - plateH / 2f)
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                lerp(accent, Color.White, 0.62f),
                lerp(accent, Color.White, 0.28f),
                accent,
                lerp(accent, Color.Black, 0.30f),
            ),
            start = topLeft,
            end = Offset(topLeft.x + plateW, topLeft.y + plateH),
        ),
        topLeft = topLeft,
        size = Size(plateW, plateH),
        cornerRadius = CornerRadius(plateW * 0.42f, plateW * 0.42f),
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.55f),
        topLeft = Offset(topLeft.x + plateW * 0.20f, topLeft.y + plateH * 0.10f),
        size = Size(plateW * 0.24f, plateH * 0.46f),
        cornerRadius = CornerRadius(plateW * 0.12f, plateW * 0.12f),
    )
    drawRoundRect(
        color = cream.copy(alpha = 0.30f),
        topLeft = topLeft,
        size = Size(plateW, plateH),
        cornerRadius = CornerRadius(plateW * 0.42f, plateW * 0.42f),
        style = Stroke(1.5.dp.toPx()),
    )
}

internal fun DrawScope.drawInnerPlate(
    center: Offset,
    w: Float,
    h: Float,
    accent: Color,
) {
    val plateW = w * 0.105f
    val plateH = h * 0.40f
    val topLeft = Offset(center.x - plateW / 2f, center.y - plateH / 2f)
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(
                lerp(accent, Color.Black, 0.10f),
                lerp(accent, Color.Black, 0.42f),
            ),
            startY = topLeft.y,
            endY = topLeft.y + plateH,
        ),
        topLeft = topLeft,
        size = Size(plateW, plateH),
        cornerRadius = CornerRadius(plateW * 0.40f, plateW * 0.40f),
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.26f),
        topLeft = Offset(topLeft.x + plateW * 0.18f, topLeft.y + plateH * 0.12f),
        size = Size(plateW * 0.20f, plateH * 0.38f),
        cornerRadius = CornerRadius(plateW * 0.10f, plateW * 0.10f),
    )
}

internal fun DrawScope.drawSparkles(
    center: Offset,
    w: Float,
) {
    repeat(6) { index ->
        val angle = index * 60f * PI.toFloat() / 180f
        val radius = w * (0.36f + (index % 2) * 0.05f)
        val dot = Offset(center.x + cos(angle) * radius, center.y + sin(angle) * radius)
        drawCircle(
            color = Color.White.copy(alpha = 0.10f + (index % 3) * 0.05f),
            radius = (2.5f + (index % 2) * 1.5f).dp.toPx() * size.width / 148.dp.toPx() / 2f,
            center = dot,
        )
    }
}
