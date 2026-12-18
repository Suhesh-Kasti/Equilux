package com.equilux.core.design.surface

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.equilux.core.design.theme.EqSurfaceStyle
import com.equilux.core.design.tokens.LocalEqColors

@Composable
fun Modifier.eqPanelSurface(
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(28.dp),
    glass: Boolean = true,
    elevated: Boolean = true,
    elevation: Dp = 10.dp,
    tint: androidx.compose.ui.graphics.Color? = null,
    lens: Boolean = true,
): Modifier {
    val colors = LocalEqColors.current
    val style = LocalEffectiveSurfaceStyle.current
    if (glass && style != EqSurfaceStyle.MATERIAL) {
        return eqGlassSurface(
            shape = shape,
            lens = lens,
            elevated = false,
            tint = tint ?: colors.card,
        )
    }
    val shadowModifier = if (elevated && !colors.isDark) {
        Modifier.shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = colors.ink.copy(alpha = 0.08f),
            spotColor = colors.ink.copy(alpha = 0.12f),
        )
    } else {
        Modifier
    }
    val border = if (colors.isDark) Modifier.border(1.dp, colors.hairline.copy(alpha = 0.75f), shape) else Modifier
    return this
        .then(shadowModifier)
        .background(tint ?: colors.card, shape)
        .then(border)
}
