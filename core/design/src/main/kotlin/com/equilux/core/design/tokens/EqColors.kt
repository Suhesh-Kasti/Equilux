package com.equilux.core.design.tokens

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class EqColorPair(
    val fill: Color,
    val deep: Color,
)

@Immutable
data class EqDataColors(
    val protein: EqColorPair,
    val carbs: EqColorPair,
    val fat: EqColorPair,
    val fiber: EqColorPair,
    val water: EqColorPair,
    val calories: EqColorPair,
    val gym: EqColorPair,
    val sleep: EqColorPair,
    val steps: EqColorPair,
    val warning: EqColorPair,
    val positive: EqColorPair,
)

@Immutable
data class EqColors(
    val isDark: Boolean,
    val isPureBlack: Boolean,
    val background: Color,
    val card: Color,
    val ink: Color,
    val secondaryText: Color,
    val hairline: Color,
    val accent: Color,
    val onAccent: Color,
    val accentContainer: Color,
    val onAccentContainer: Color,
    val chip: Color,
    val surfaceElevated: Color,
    val data: EqDataColors,
    val ambient: List<Color>,
)

val LocalEqColors = staticCompositionLocalOf<EqColors> {
    error("EqColors not provided. Wrap content in EquiluxTheme.")
}

private fun dataPair(
    lightFill: Long,
    lightDeep: Long,
    darkDeep: Long,
    isDark: Boolean,
): EqColorPair =
    if (isDark) {
        EqColorPair(Color(darkDeep).copy(alpha = 0.2f), Color(darkDeep))
    } else {
        EqColorPair(Color(lightFill), Color(lightDeep))
    }

fun eqDataColors(
    isDark: Boolean,
    accent: Color,
    accentContainer: Color,
): EqDataColors =
    EqDataColors(
        protein = dataPair(0xFFECE6FF, 0xFF5B47D6, 0xFFA99BFF, isDark),
        carbs = dataPair(0xFFFFF3C9, 0xFFA87A00, 0xFFFFD266, isDark),
        fat = dataPair(0xFFFFE3EE, 0xFFD1457C, 0xFFFF8FB8, isDark),
        fiber = dataPair(0xFFDDF6EA, 0xFF1E8F63, 0xFF6FE0B0, isDark),
        water = dataPair(0xFFDFEFFF, 0xFF2A74C9, 0xFF7CC0FF, isDark),
        calories = dataPair(0xFFFFE6DC, 0xFFD9602F, 0xFFFF9C70, isDark),
        gym = dataPair(0xFFF1E3FB, 0xFF7B3FB3, 0xFFC795F2, isDark),
        sleep = dataPair(0xFFE3E7FF, 0xFF4B5BD6, 0xFF93A0FF, isDark),
        warning = dataPair(0xFFFFF0D6, 0xFFC77700, 0xFFFFB84D, isDark),
        positive = dataPair(0xFFDDF6EA, 0xFF1E8F63, 0xFF6FE0B0, isDark),
        steps = if (isDark) {
            EqColorPair(accent.copy(alpha = 0.2f), accent)
        } else {
            EqColorPair(accentContainer, accent)
        },
    )
