package com.equilux.core.design.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.equilux.core.design.platform.rememberSystemAnimationsDisabled
import com.equilux.core.design.surface.LocalSurfaceStyle
import com.equilux.core.design.tokens.EqMotion
import com.equilux.core.design.tokens.EqShapes
import com.equilux.core.design.tokens.LocalCalmMode
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.design.tokens.LocalEqMotion
import com.equilux.core.design.tokens.eqDataColors
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.DynamicScheme
import com.materialkolor.ktx.rememberDynamicScheme

@Composable
fun EquiluxTheme(
    config: EqThemeConfig,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val isDark = when (config.mode) {
        EqThemeMode.SYSTEM -> systemDark
        EqThemeMode.LIGHT -> false
        EqThemeMode.DARK -> true
    }
    val palette = rememberEqPalette(context, config, isDark)
    val colors = palette.colors
    val colorScheme = palette.colorScheme
    val typography = remember(config.font) { eqTypography(config.font) }
    val systemAnimationsDisabled = rememberSystemAnimationsDisabled()
    val reducedMotion = config.calmMode || config.motion == EqMotionMode.REDUCED || systemAnimationsDisabled
    val motion = remember(reducedMotion) { EqMotion(reduced = reducedMotion) }
    CompositionLocalProvider(
        LocalEqColors provides colors,
        LocalEqMotion provides motion,
        LocalCalmMode provides config.calmMode,
        LocalSurfaceStyle provides config.surfaceStyle,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = EqShapes,
        ) {
            CompositionLocalProvider(LocalContentColor provides colors.ink, content = content)
        }
    }
}

private data class EqPalette(
    val colors: com.equilux.core.design.tokens.EqColors,
    val colorScheme: ColorScheme,
)

@Composable
private fun rememberEqPalette(
    context: android.content.Context,
    config: EqThemeConfig,
    isDark: Boolean,
): EqPalette {
    val useDynamic = config.dynamicColor || config.pack == EqThemePack.DYNAMIC
    val dynamicBase: ColorScheme? = if (useDynamic) {
        if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        null
    }
    val seedColor = seedColorFor(config, dynamicBase)
    val monochrome = config.pack == EqThemePack.MONO && !useDynamic
    val paletteStyle = if (monochrome) PaletteStyle.Monochrome else PaletteStyle.TonalSpot
    val scheme = rememberDynamicScheme(seedColor = seedColor, isDark = isDark, style = paletteStyle)
    val colors = remember(scheme, seedColor, dynamicBase, isDark, config.pureBlack, monochrome) {
        buildEqColors(
            scheme = scheme,
            seedColor = seedColor,
            isDark = isDark,
            pureBlack = config.pureBlack,
            dynamicBase = dynamicBase,
            monochrome = monochrome,
        )
    }
    val colorScheme = remember(scheme, colors, isDark, config.pureBlack, dynamicBase) {
        buildColorScheme(
            scheme = scheme,
            colors = colors,
            isDark = isDark,
            pureBlack = config.pureBlack,
            dynamicBase = dynamicBase,
        )
    }
    return EqPalette(colors, colorScheme)
}

private fun seedColorFor(
    config: EqThemeConfig,
    dynamicBase: ColorScheme?,
): Color =
    when {
        dynamicBase != null -> dynamicBase.primary
        config.pack == EqThemePack.CUSTOM -> Color(config.customSeedArgb)
        else -> Color(config.pack.seedArgb)
    }
