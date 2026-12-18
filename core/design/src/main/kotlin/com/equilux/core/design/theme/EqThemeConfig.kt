package com.equilux.core.design.theme

import androidx.compose.runtime.Immutable

enum class EqThemeMode { SYSTEM, LIGHT, DARK }

enum class EqThemePack(
    val seedArgb: Long,
) {
    CLOUD(0xFF2E9E6B),
    PEACH(0xFFFF9E80),
    MINT(0xFF5FD3B0),
    BUTTER(0xFFFFC21A),
    SKY(0xFF6CB6FF),
    ROSE(0xFFFF7DAB),
    MIDNIGHT(0xFF6E7BFF),
    MONO(0xFF6B7280),
    DYNAMIC(0xFF9C8CFF),
    CUSTOM(0xFF9C8CFF),
}

enum class EqFont(
    val label: String,
) {
    INTER("Inter"),
    POPPINS("Poppins"),
    NUNITO("Nunito"),
    QUICKSAND("Quicksand"),
    DM_SANS("DM Sans"),
    MANROPE("Manrope"),
    OUTFIT("Outfit"),
    PLUS_JAKARTA_SANS("Plus Jakarta Sans"),
    SORA("Sora"),
    LORA("Lora"),
}

enum class EqSurfaceStyle { MATERIAL, FROSTED, LIQUID }

enum class EqMotionMode { FULL, REDUCED }

@Immutable
data class EqThemeConfig(
    val mode: EqThemeMode = EqThemeMode.SYSTEM,
    val pack: EqThemePack = EqThemePack.CLOUD,
    val dynamicColor: Boolean = false,
    val customSeedArgb: Long = 0xFF9C8CFF,
    val font: EqFont = EqFont.INTER,
    val surfaceStyle: EqSurfaceStyle = EqSurfaceStyle.MATERIAL,
    val pureBlack: Boolean = false,
    val calmMode: Boolean = false,
    val motion: EqMotionMode = EqMotionMode.FULL,
)
