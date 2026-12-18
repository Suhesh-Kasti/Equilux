package com.equilux.core.design.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.PathParser
import com.equilux.core.design.tokens.EqSizes
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.design.tokens.LocalEqMotion
import kotlin.math.abs

@Composable
fun EqIcon(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalEqColors.current.ink,
    size: Dp = EqSizes.iconLarge,
) {
    Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier.size(size),
    )
}

fun svgToComposePath(pathData: String): Path = PathParser.createPathFromPathData(pathData)?.asComposePath() ?: Path()

@Composable
fun AnimatedEqIcon(
    icon: ImageVector,
    selectedIcon: ImageVector,
    outlinePath: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    tint: Color = LocalEqColors.current.ink,
    size: Dp = EqSizes.iconLarge,
) {
    val motion = LocalEqMotion.current
    val progress = androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = motion.snappy(),
        label = "iconReveal",
    )
    val path = remember(outlinePath) { svgToComposePath(outlinePath) }
    val measure = remember(path) {
        PathMeasure().also { it.setPath(path, false) }
    }
    val segment = remember { Path() }
    val shownIcon = if (selected) selectedIcon else icon
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Icon(
            imageVector = shownIcon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = if (selected) progress.value else 1f - progress.value
                },
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val p = progress.value
            val strokeAlpha = (1f - abs(2f * p - 1f)).coerceIn(0f, 1f)
            if (strokeAlpha > 0.01f) {
                val scaleFactor = this.size.minDimension / 960f
                scale(scale = scaleFactor, pivot = Offset.Zero) {
                    translate(left = 0f, top = 960f) {
                        segment.reset()
                        measure.getSegment(0f, measure.length * p.coerceIn(0f, 1f), segment, true)
                        drawPath(
                            path = segment,
                            color = tint,
                            alpha = strokeAlpha,
                            style = Stroke(width = 66f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )
                    }
                }
            }
        }
    }
}
