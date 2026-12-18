package com.equilux.core.design.tokens

import android.graphics.Color.HSVToColor
import android.graphics.Color.colorToHSV
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

fun shiftColor(
    color: Color,
    hueDelta: Float,
    saturation: Float,
    value: Float,
): Color {
    val hsv = FloatArray(3)
    colorToHSV(color.toArgb(), hsv)
    hsv[0] = ((hsv[0] + hueDelta) % 360f + 360f) % 360f
    hsv[1] = saturation.coerceIn(0f, 1f)
    hsv[2] = value.coerceIn(0f, 1f)
    return Color(HSVToColor(hsv))
}

fun secondaryAccent(colors: EqColors): Color =
    shiftColor(
        color = colors.accent,
        hueDelta = 118f,
        saturation = if (colors.isDark) 0.46f else 0.50f,
        value = if (colors.isDark) 0.96f else 0.62f,
    )
