package com.equilux.core.domain.preferences

import kotlinx.coroutines.flow.Flow

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class ThemePack { CLOUD, PEACH, MINT, BUTTER, SKY, ROSE, MIDNIGHT, MONO, DYNAMIC, CUSTOM }

enum class FontChoice { INTER, POPPINS, NUNITO, QUICKSAND, DM_SANS, MANROPE, OUTFIT, PLUS_JAKARTA_SANS, SORA, LORA }

enum class SurfaceStyle { MATERIAL, FROSTED, LIQUID }

enum class MotionPreference { FULL, REDUCED }

enum class IconLook { DAYBREAK, TWILIGHT, MINT_DEW, ROSE_QUARTZ, BUTTER, SKY, MIDNIGHT, MONO }

enum class CompanionStyle { BLOB, CLOUD, MOON, SPROUT, STAR, BUNNY, DEWDROP, BAKHRI }

enum class WallpaperKind { BUILT_IN, LOCAL, ONLINE }

data class WallpaperSettings(
    val kind: WallpaperKind = WallpaperKind.BUILT_IN,
    val localPath: String? = null,
    val sourceUrl: String? = null,
    val title: String? = null,
    val author: String? = null,
)

data class ThemeSettings(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val themePack: ThemePack = ThemePack.CLOUD,
    val dynamicColor: Boolean = false,
    val customSeedArgb: Long = CLOUD_SEED,
    val fontChoice: FontChoice = FontChoice.INTER,
    val surfaceStyle: SurfaceStyle = SurfaceStyle.FROSTED,
    val pureBlack: Boolean = false,
    val calmMode: Boolean = false,
    val motion: MotionPreference = MotionPreference.FULL,
    val iconLook: IconLook = IconLook.DAYBREAK,
    val companionEnabled: Boolean = true,
    val companionName: String = DEFAULT_COMPANION_NAME,
    val companionStyle: CompanionStyle = CompanionStyle.BAKHRI,
    val wallpaper: WallpaperSettings = WallpaperSettings(),
    val displayName: String = "",
) {
    companion object {
        const val CLOUD_SEED: Long = 0xFF2E9E6B
        const val DEFAULT_COMPANION_NAME: String = "Kamini"
    }
}

interface ThemeSettingsRepository {
    val settings: Flow<ThemeSettings>

    suspend fun update(transform: (ThemeSettings) -> ThemeSettings)
}
