package com.equilux.app.feature.move

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.equilux.core.design.tokens.EqColors
import com.equilux.core.design.tokens.LocalEqColors

internal data class SleepPalette(
    val top: Color,
    val mid: Color,
    val bottom: Color,
    val accent: Color,
    val soft: Color,
    val secondary: Color,
)

@Composable
internal fun rememberSleepPalette(): SleepPalette {
    val colors = LocalEqColors.current
    return remember(colors) { sleepPalette(colors) }
}

private fun sleepPalette(colors: EqColors): SleepPalette {
    val seed = colors.accent
    var accent = if (colors.isDark) lerp(seed, Color.White, 0.10f) else lerp(seed, Color.White, 0.46f)
    if (accent.luminance() < 0.42f) accent = lerp(accent, Color.White, 0.32f)
    val soft = lerp(accent, Color.White, 0.55f)
    val secondary = lerp(accent, Color(0xFF7AA2FF), 0.35f)
    val nightBase = Color(0xFF070910)
    return SleepPalette(
        top = lerp(nightBase, seed, 0.10f),
        mid = lerp(Color(0xFF0D1020), seed, 0.24f),
        bottom = lerp(Color(0xFF06070D), seed, 0.08f),
        accent = accent,
        soft = soft,
        secondary = secondary,
    )
}
