package com.equilux.core.design.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.equilux.core.design.surface.LocalBackgroundImage
import com.equilux.core.design.surface.LocalEffectiveSurfaceStyle
import com.equilux.core.design.theme.EqSurfaceStyle
import com.equilux.core.design.tokens.LocalCalmMode
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.design.tokens.LocalEqMotion
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

private data class GlassScenePalette(
    val base: List<Color>,
    val blobs: List<Color>,
)

@Composable
fun AmbientBackground(modifier: Modifier = Modifier) {
    val colors = LocalEqColors.current
    val motion = LocalEqMotion.current
    val calm = LocalCalmMode.current
    val style = LocalEffectiveSurfaceStyle.current
    val glass = style != EqSurfaceStyle.MATERIAL
    val animate = !calm && !motion.reduced && !glass
    val phase = remember { mutableFloatStateOf(0f) }
    val blobs = colors.ambient
    val scene = remember(colors) { glassScene(colors) }
    val wallpaper = LocalBackgroundImage.current
    val wallpaperAlpha by animateFloatAsState(
        targetValue = if (wallpaper != null) 1f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "wallpaperFade",
    )

    LaunchedEffect(animate) {
        if (!animate) return@LaunchedEffect
        var last = withInfiniteAnimationFrameNanos { it }
        var elapsed = 0f
        var published = 0f
        while (isActive) {
            withInfiniteAnimationFrameNanos { now ->
                elapsed += ((now - last) / 1_000_000_000f).coerceAtMost(0.1f)
                last = now
                if (elapsed - published >= 0.08f) {
                    published = elapsed
                    phase.floatValue = (elapsed / 52f) % 1f
                }
            }
        }
    }

    Canvas(modifier.fillMaxSize()) {
        val showBuiltIn = wallpaper == null || wallpaperAlpha < 0.995f
        if (showBuiltIn) {
            if (glass) {
                drawGlassScene(scene, colors.isDark)
            } else {
                drawMaterialAmbient(phase.floatValue, blobs, colors.isDark)
            }
        }
        if (wallpaper != null && wallpaperAlpha > 0.005f) {
            drawWallpaper(wallpaper, colors.background, colors.isDark, glass, wallpaperAlpha)
        }
    }
}

private fun glassScene(colors: com.equilux.core.design.tokens.EqColors): GlassScenePalette {
    val accent = colors.accent
    val dark = colors.isDark
    val base = colors.background
    val baseTop = lerp(base, accent, if (dark) 0.08f else 0.03f)
    val baseBottom = lerp(base, accent, if (dark) 0.11f else 0.05f)
    return GlassScenePalette(
        base = listOf(baseTop, base, baseBottom),
        blobs = colors.ambient,
    )
}

private fun DrawScope.drawWallpaper(
    image: ImageBitmap,
    background: Color,
    dark: Boolean,
    glass: Boolean,
    fade: Float,
) {
    val viewRatio = size.width / size.height
    val imageRatio = image.width.toFloat() / image.height.toFloat()
    val srcW: Int
    val srcH: Int
    val srcX: Int
    val srcY: Int
    if (imageRatio > viewRatio) {
        srcH = image.height
        srcW = (image.height * viewRatio).toInt().coerceAtLeast(1)
        srcX = ((image.width - srcW) / 2).coerceAtLeast(0)
        srcY = 0
    } else {
        srcW = image.width
        srcH = (image.width / viewRatio).toInt().coerceAtLeast(1)
        srcX = 0
        srcY = ((image.height - srcH) / 2).coerceAtLeast(0)
    }
    drawImage(
        image = image,
        srcOffset = IntOffset(srcX, srcY),
        srcSize = IntSize(srcW, srcH),
        dstOffset = IntOffset.Zero,
        dstSize = IntSize(size.width.toInt(), size.height.toInt()),
        alpha = fade,
        filterQuality = FilterQuality.Medium,
    )
    val topAlpha = if (glass) {
        if (dark) 0.52f else 0.54f
    } else {
        if (dark) 0.62f else 0.68f
    }
    val midAlpha = if (glass) {
        if (dark) 0.46f else 0.48f
    } else {
        if (dark) 0.54f else 0.60f
    }
    val bottomAlpha = if (glass) {
        if (dark) 0.58f else 0.60f
    } else {
        if (dark) 0.66f else 0.70f
    }
    drawRect(
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0f to background.copy(alpha = topAlpha * fade),
                0.45f to background.copy(alpha = midAlpha * fade),
                1f to background.copy(alpha = bottomAlpha * fade),
            ),
            startY = 0f,
            endY = size.height,
        ),
    )
}

private fun DrawScope.drawGlassScene(
    scene: GlassScenePalette,
    dark: Boolean,
) {
    drawRect(
        brush = Brush.linearGradient(
            colors = scene.base,
            start = Offset.Zero,
            end = Offset(size.width * 0.65f, size.height),
        ),
    )
    drawSceneBlobs(scene, dark)
}

private fun DrawScope.drawSceneBlobs(
    scene: GlassScenePalette,
    dark: Boolean,
) {
    val intensity = if (dark) 0.20f else 0.16f
    val radius = max(size.width, size.height) * 0.54f
    val positions = listOf(
        Offset(size.width * 0.12f, size.height * 0.10f),
        Offset(size.width * 0.94f, size.height * 0.20f),
        Offset(size.width * 0.08f, size.height * 0.56f),
        Offset(size.width * 0.82f, size.height * 0.78f),
    )
    scene.blobs.forEachIndexed { index, color ->
        val center = positions[index % positions.size]
        val blobRadius = radius * (0.8f + 0.1f * (index % 3))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = intensity), color.copy(alpha = 0f)),
                center = center,
                radius = blobRadius,
            ),
            radius = blobRadius,
            center = center,
        )
    }
}

private fun DrawScope.drawMaterialAmbient(
    phase: Float,
    blobs: List<Color>,
    dark: Boolean,
) {
    val intensity = if (dark) 0.07f else 0.08f
    val cycle = phase * 2f * PI.toFloat()
    val radius = max(size.width, size.height) * 0.58f
    blobs.forEachIndexed { index, color ->
        val angle = cycle + index * 1.7f
        val cx = size.width * (0.2f + 0.6f * (index % 2)) + cos(angle + index) * size.width * 0.14f
        val cy = size.height * (0.16f + 0.30f * ((index + 1) % 3)) +
            sin(angle * 0.8f + index * 1.3f) * size.height * 0.09f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = intensity), color.copy(alpha = 0f)),
                center = Offset(cx, cy),
                radius = radius * (0.72f + 0.1f * index),
            ),
            radius = radius * (0.72f + 0.1f * index),
            center = Offset(cx, cy),
        )
    }
}
