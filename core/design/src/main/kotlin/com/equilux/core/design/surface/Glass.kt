package com.equilux.core.design.surface

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.equilux.core.design.theme.EqSurfaceStyle
import com.equilux.core.design.tokens.EqColors
import com.equilux.core.design.tokens.LocalEqColors
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow

val LocalEqBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }
val LocalEffectiveSurfaceStyle = staticCompositionLocalOf { EqSurfaceStyle.MATERIAL }
val LocalSurfaceDecision = staticCompositionLocalOf { SurfaceDecision(EqSurfaceStyle.MATERIAL, null) }

@Composable
fun Modifier.eqGlassSurface(
    shape: Shape,
    lens: Boolean = false,
    elevated: Boolean = false,
    tint: Color? = null,
): Modifier {
    val style = LocalEffectiveSurfaceStyle.current
    val backdrop = LocalEqBackdrop.current
    val colors = LocalEqColors.current
    val baseTint = tint ?: colors.card
    val frostedTint = baseTint.copy(alpha = if (colors.isDark) 0.50f else 0.66f)
    val liquidTint = baseTint.copy(alpha = if (colors.isDark) 0.22f else 0.34f)
    val surfaceColor = when (style) {
        EqSurfaceStyle.MATERIAL -> baseTint
        EqSurfaceStyle.FROSTED -> frostedTint
        EqSurfaceStyle.LIQUID -> liquidTint
    }
    if (style == EqSurfaceStyle.MATERIAL || backdrop == null) {
        return materialGlassSurface(shape, surfaceColor, elevated, colors)
    }
    val useLens = style == EqSurfaceStyle.LIQUID && lens
    return drawGlassBackdrop(backdrop, shape, surfaceColor, colors, elevated, useLens, style == EqSurfaceStyle.FROSTED)
}

@Composable
private fun Modifier.materialGlassSurface(
    shape: Shape,
    surfaceColor: Color,
    elevated: Boolean,
    colors: EqColors,
): Modifier {
    val shadowModifier = if (elevated && !colors.isDark) {
        Modifier.shadow(
            elevation = 12.dp,
            shape = shape,
            clip = false,
            ambientColor = colors.ink.copy(alpha = 0.08f),
            spotColor = colors.ink.copy(alpha = 0.12f),
        )
    } else {
        Modifier
    }
    val borderColor = colors.hairline.copy(alpha = if (colors.isDark) 0.9f else 0.6f)
    return this
        .then(shadowModifier)
        .background(surfaceColor, shape)
        .border(1.dp, borderColor, shape)
}

private fun Modifier.drawGlassBackdrop(
    backdrop: LayerBackdrop,
    shape: Shape,
    surfaceColor: Color,
    colors: EqColors,
    elevated: Boolean,
    useLens: Boolean,
    frosted: Boolean,
): Modifier {
    val blurRadius = blurRadiusFor(useLens, frosted)
    val shadowProvider: (() -> Shadow?)? = glassShadow(elevated, colors)
    val glassModifier = drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            blur(radius = blurRadius.toPx())
            if (useLens) {
                lens(
                    refractionHeight = 18.dp.toPx(),
                    refractionAmount = 24.dp.toPx(),
                    depthEffect = false,
                    chromaticAberration = false,
                )
            }
        },
        highlight = { glassHighlight(useLens, colors) },
        shadow = shadowProvider,
        onDrawSurface = {
            drawRect(surfaceColor)
            if (useLens) drawLiquidSheen(colors)
            if (frosted) drawFrostGrain(colors)
        },
    )
    return glassModifier
}

private fun blurRadiusFor(
    useLens: Boolean,
    frosted: Boolean,
): Dp =
    when {
        useLens -> 4.dp
        frosted -> 20.dp
        else -> 8.dp
    }

private fun glassShadow(
    elevated: Boolean,
    colors: EqColors,
): (() -> Shadow?)? =
    if (elevated && !colors.isDark) {
        {
            Shadow(
                radius = 24.dp,
                offset = DpOffset(0.dp, 8.dp),
                color = colors.ink.copy(alpha = 0.10f),
            )
        }
    } else {
        null
    }

private fun glassHighlight(
    useLens: Boolean,
    colors: EqColors,
): Highlight =
    Highlight(
        width = 1.dp,
        blurRadius = if (useLens) 1.4.dp else 0.5.dp,
        alpha = when {
            useLens && colors.isDark -> 0.26f
            useLens -> 0.42f
            colors.isDark -> 0.30f
            else -> 0.50f
        },
    )

internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawLiquidSheen(colors: EqColors) {
    val light = colors.isDark
    drawRect(
        brush = Brush.linearGradient(
            colorStops = arrayOf(
                0f to Color.White.copy(alpha = if (light) 0.20f else 0.32f),
                0.22f to Color.White.copy(alpha = if (light) 0.05f else 0.10f),
                0.45f to Color.Transparent,
                0.64f to Color.White.copy(alpha = if (light) 0.04f else 0.08f),
                0.76f to Color.Transparent,
                1f to Color.Transparent,
            ),
            start = Offset.Zero,
            end = Offset(size.width, size.height),
        ),
    )
    drawRect(
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0f to Color.White.copy(alpha = if (light) 0.12f else 0.16f),
                0.18f to Color.Transparent,
                0.84f to Color.Transparent,
                1f to Color.White.copy(alpha = if (light) 0.06f else 0.08f),
            ),
            startY = 0f,
            endY = size.height,
        ),
    )
}

internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFrostGrain(colors: EqColors) {
    val spacing = 32.dp.toPx()
    val cols = (size.width / spacing).toInt() + 1
    val rows = (size.height / spacing).toInt() + 1
    repeat(rows * cols) { index ->
        val row = index / cols
        val col = index % cols
        val seed = (row * 17 + col * 31) % 23
        if (seed % 4 == 0) {
            val r = if (seed % 8 == 0) 1.2.dp.toPx() else 0.8.dp.toPx()
            drawCircle(
                color = Color.White.copy(alpha = if (colors.isDark) 0.14f else 0.34f),
                radius = r,
                center = Offset((col + 0.5f) * spacing, (row + 0.6f) * spacing),
            )
        }
    }
}
