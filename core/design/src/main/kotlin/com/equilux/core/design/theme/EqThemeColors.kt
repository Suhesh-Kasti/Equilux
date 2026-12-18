package com.equilux.core.design.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.equilux.core.design.tokens.EqColors
import com.equilux.core.design.tokens.eqDataColors
import com.equilux.core.design.tokens.shiftColor
import com.materialkolor.dynamiccolor.DynamicScheme
import com.materialkolor.ktx.onTone
import com.materialkolor.ktx.toneColor
import com.materialkolor.material3.toColorScheme

private val InkLight = Color(0xFF1D1C1B)
private val InkDark = Color(0xFFF4F3F0)
private val SecondaryLight = Color(0xFF6B6A66)
private val SecondaryDark = Color(0xFFA9A8A3)
private val HairlineLight = Color(0xFFE7E5DF)
private val HairlineDark = Color(0xFF2C2B28)
private val CardDarkPure = Color(0xFF0D0D12)
private val ElevatedDarkPure = Color(0xFF131318)
private val ChipDarkPure = Color(0xFF18181D)

internal fun buildEqColors(
    scheme: DynamicScheme,
    seedColor: Color,
    isDark: Boolean,
    pureBlack: Boolean,
    dynamicBase: ColorScheme?,
    monochrome: Boolean,
): EqColors {
    if (dynamicBase != null) return dynamicEqColors(dynamicBase, isDark, pureBlack)
    val accent = scheme.primaryPalette.toneColor(if (isDark) 80 else 40)
    val containerTone = if (isDark) 30 else 92
    val accentContainer = scheme.primaryPalette.toneColor(containerTone)
    val ink = packInk(seedColor, isDark)
    return EqColors(
        isDark = isDark,
        isPureBlack = pureBlack,
        background = packBackground(seedColor, isDark, pureBlack),
        card = packCard(seedColor, isDark, pureBlack),
        ink = ink,
        secondaryText = packSecondary(seedColor, isDark),
        hairline = packHairline(seedColor, isDark),
        accent = accent,
        onAccent = readableOn(accent, ink),
        accentContainer = accentContainer,
        onAccentContainer = scheme.primaryPalette.onTone(containerTone),
        chip = packChip(seedColor, isDark, pureBlack),
        surfaceElevated = packElevated(seedColor, isDark, pureBlack),
        data = eqDataColors(isDark, accent, accentContainer),
        ambient = packAmbient(seedColor, isDark, monochrome),
    )
}

private fun dynamicEqColors(
    scheme: ColorScheme,
    isDark: Boolean,
    pureBlack: Boolean,
): EqColors {
    val accent = scheme.primary
    val accentContainer = scheme.primaryContainer
    return EqColors(
        isDark = isDark,
        isPureBlack = pureBlack,
        background = if (isDark && pureBlack) Color.Black else scheme.background,
        card = when {
            isDark && pureBlack -> CardDarkPure
            else -> scheme.surfaceContainerLow
        },
        ink = scheme.onSurface,
        secondaryText = scheme.onSurfaceVariant,
        hairline = scheme.outlineVariant,
        accent = accent,
        onAccent = scheme.onPrimary,
        accentContainer = accentContainer,
        onAccentContainer = scheme.onPrimaryContainer,
        chip = when {
            isDark && pureBlack -> ChipDarkPure
            else -> scheme.surfaceContainerHigh
        },
        surfaceElevated = when {
            isDark && pureBlack -> ElevatedDarkPure
            else -> scheme.surfaceContainerHighest
        },
        data = eqDataColors(isDark, accent, accentContainer),
        ambient = listOf(
            scheme.primaryContainer,
            scheme.secondaryContainer,
            scheme.tertiaryContainer,
            tinted(scheme.surfaceContainerHighest, accent, 0.10f),
        ),
    )
}

private fun tinted(
    base: Color,
    tint: Color,
    amount: Float,
): Color = lerp(base, tint, amount.coerceIn(0f, 1f))

private fun packInk(
    seed: Color,
    isDark: Boolean,
): Color = if (isDark) tinted(InkDark, seed, 0.02f) else tinted(InkLight, seed, 0.04f)

private fun packSecondary(
    seed: Color,
    isDark: Boolean,
): Color = if (isDark) tinted(SecondaryDark, seed, 0.05f) else tinted(SecondaryLight, seed, 0.10f)

private fun packHairline(
    seed: Color,
    isDark: Boolean,
): Color = if (isDark) tinted(HairlineDark, seed, 0.10f) else tinted(HairlineLight, seed, 0.18f)

private fun packBackground(
    seed: Color,
    isDark: Boolean,
    pureBlack: Boolean,
): Color =
    when {
        !isDark -> tinted(Color(0xFFF7F5F0), seed, 0.08f)
        pureBlack -> Color.Black
        else -> tinted(Color(0xFF111214), seed, 0.09f)
    }

private fun packCard(
    seed: Color,
    isDark: Boolean,
    pureBlack: Boolean,
): Color =
    when {
        !isDark -> tinted(Color.White, seed, 0.10f)
        pureBlack -> CardDarkPure
        else -> tinted(Color(0xFF181A1D), seed, 0.12f)
    }

private fun packChip(
    seed: Color,
    isDark: Boolean,
    pureBlack: Boolean,
): Color =
    when {
        !isDark -> tinted(Color(0xFFF0EEE9), seed, 0.20f)
        pureBlack -> ChipDarkPure
        else -> tinted(Color(0xFF24262A), seed, 0.18f)
    }

private fun packElevated(
    seed: Color,
    isDark: Boolean,
    pureBlack: Boolean,
): Color =
    when {
        !isDark -> tinted(Color.White, seed, 0.14f)
        pureBlack -> ElevatedDarkPure
        else -> tinted(Color(0xFF202226), seed, 0.15f)
    }

private fun packAmbient(
    seed: Color,
    isDark: Boolean,
    monochrome: Boolean,
): List<Color> {
    if (monochrome) return monochromeAmbient(isDark)
    val saturation = if (isDark) 0.42f else 0.30f
    val value = if (isDark) 0.40f else 0.97f
    return listOf(-36f, -16f, 18f, 36f).map { delta ->
        shiftColor(seed, hueDelta = delta, saturation = saturation, value = value)
    }
}

private fun monochromeAmbient(isDark: Boolean): List<Color> =
    if (isDark) {
        listOf(Color(0xFF343434), Color(0xFF2C2C2C), Color(0xFF3C3C3C), Color(0xFF282828))
    } else {
        listOf(Color(0xFFEDEDEB), Color(0xFFE5E5E2), Color(0xFFF2F2EF), Color(0xFFDEDEDA))
    }

internal fun buildColorScheme(
    scheme: DynamicScheme,
    colors: EqColors,
    isDark: Boolean,
    pureBlack: Boolean,
    dynamicBase: ColorScheme?,
): ColorScheme {
    val base = dynamicBase ?: scheme.toColorScheme(isAmoled = pureBlack)
    return base.copy(
        primary = colors.accent,
        onPrimary = colors.onAccent,
        primaryContainer = colors.accentContainer,
        onPrimaryContainer = colors.onAccentContainer,
        secondaryContainer = colors.chip,
        onSecondaryContainer = colors.ink,
        background = colors.background,
        onBackground = colors.ink,
        surface = colors.card,
        onSurface = colors.ink,
        surfaceVariant = colors.chip,
        onSurfaceVariant = colors.secondaryText,
        surfaceTint = colors.accent,
        outline = colors.secondaryText,
        outlineVariant = colors.hairline,
        surfaceContainerLowest = if (isDark) colors.background else colors.card,
        surfaceContainerLow = colors.background,
        surfaceContainer = colors.card,
        surfaceContainerHigh = colors.surfaceElevated,
        surfaceContainerHighest = colors.chip,
        scrim = Color.Black,
    )
}

private fun readableOn(
    background: Color,
    ink: Color,
): Color {
    val whiteContrast = contrastRatio(background, Color.White)
    val inkContrast = contrastRatio(background, ink)
    return if (whiteContrast >= inkContrast && whiteContrast >= 4.5f) Color.White else ink
}

internal fun contrastRatio(
    first: Color,
    second: Color,
): Float {
    val l1 = first.luminance() + 0.05f
    val l2 = second.luminance() + 0.05f
    return if (l1 > l2) l1 / l2 else l2 / l1
}

internal fun tintedSurface(
    base: Color,
    tint: Color,
    amount: Float,
): Color = tinted(base, tint, amount)

internal fun themeSeedArgb(color: Color): Int = color.toArgb()
