package com.equilux.app.feature.move

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun NightSkyCanvas(
    palette: SleepPalette,
    modifier: Modifier = Modifier,
) {
    val stars = androidx.compose.runtime.remember {
        List(46) { index ->
            val x = ((index * 37 + 13) % 100) / 100f
            val y = ((index * 53 + 7) % 100) / 100f
            val radius = 0.6f + ((index * 29) % 5) * 0.25f
            Triple(x, y, radius)
        }
    }
    Canvas(modifier = modifier) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.accent.copy(alpha = 0.30f), Color.Transparent),
                center = Offset(size.width * 0.18f, size.height * 0.10f),
                radius = size.width * 0.62f,
            ),
            radius = size.width * 0.62f,
            center = Offset(size.width * 0.18f, size.height * 0.10f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.secondary.copy(alpha = 0.20f), Color.Transparent),
                center = Offset(size.width * 0.86f, size.height * 0.64f),
                radius = size.width * 0.55f,
            ),
            radius = size.width * 0.55f,
            center = Offset(size.width * 0.86f, size.height * 0.64f),
        )
        stars.forEach { (x, y, r) ->
            drawCircle(
                color = Color.White.copy(alpha = 0.22f + (r * 0.10f)),
                radius = r.dp.toPx(),
                center = Offset(size.width * x, size.height * y),
            )
        }
    }
}

internal fun DrawScope.drawCrescent(
    center: Offset,
    radius: Float,
    color: Color,
) {
    val outer = Path().apply {
        addOval(Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius))
    }
    val cutoutRadius = radius * 0.86f
    val cutoutCenter = Offset(center.x + radius * 0.42f, center.y - radius * 0.16f)
    val cutout = Path().apply {
        addOval(
            Rect(
                cutoutCenter.x - cutoutRadius,
                cutoutCenter.y - cutoutRadius,
                cutoutCenter.x + cutoutRadius,
                cutoutCenter.y + cutoutRadius,
            ),
        )
    }
    outer.op(outer, cutout, PathOperation.Difference)
    drawPath(outer, color.copy(alpha = 0.92f))
}

internal fun DrawScope.drawStar(
    center: Offset,
    radius: Float,
    color: Color,
) {
    val points = 4
    repeat(points) { index ->
        val angle = (index * 90f - 90f) * PI.toFloat() / 180f
        drawLine(
            color = color,
            start = center,
            end = Offset(center.x + cos(angle) * radius, center.y + sin(angle) * radius),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}
