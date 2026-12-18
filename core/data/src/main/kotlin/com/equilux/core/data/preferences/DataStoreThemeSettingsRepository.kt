package com.equilux.core.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.equilux.core.domain.preferences.CompanionStyle
import com.equilux.core.domain.preferences.FontChoice
import com.equilux.core.domain.preferences.IconLook
import com.equilux.core.domain.preferences.MotionPreference
import com.equilux.core.domain.preferences.SurfaceStyle
import com.equilux.core.domain.preferences.ThemeMode
import com.equilux.core.domain.preferences.ThemePack
import com.equilux.core.domain.preferences.ThemeSettings
import com.equilux.core.domain.preferences.ThemeSettingsRepository
import com.equilux.core.domain.preferences.WallpaperKind
import com.equilux.core.domain.preferences.WallpaperSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

class DataStoreThemeSettingsRepository(
    private val dataStore: DataStore<Preferences>,
) : ThemeSettingsRepository {
    override val settings: Flow<ThemeSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }.map { prefs -> prefs.toThemeSettings() }

    override suspend fun update(transform: (ThemeSettings) -> ThemeSettings) {
        dataStore.edit { prefs ->
            val next = transform(prefs.toThemeSettings())
            prefs[Keys.THEME_MODE] = next.themeMode.name
            prefs[Keys.THEME_PACK] = next.themePack.name
            prefs[Keys.DYNAMIC_COLOR] = next.dynamicColor
            prefs[Keys.CUSTOM_SEED] = next.customSeedArgb
            prefs[Keys.FONT_FAMILY] = next.fontChoice.name
            prefs[Keys.SURFACE_STYLE] = next.surfaceStyle.name
            prefs[Keys.PURE_BLACK] = next.pureBlack
            prefs[Keys.CALM_MODE] = next.calmMode
            prefs[Keys.MOTION] = next.motion.name
            prefs[Keys.ICON_VARIANT] = next.iconLook.name
            prefs[Keys.COMPANION_ENABLED] = next.companionEnabled
            prefs[Keys.COMPANION_NAME] = next.companionName
            prefs[Keys.COMPANION_STYLE] = next.companionStyle.name
            prefs[Keys.WALLPAPER_KIND] = next.wallpaper.kind.name
            putOptional(prefs, Keys.WALLPAPER_PATH, next.wallpaper.localPath)
            putOptional(prefs, Keys.WALLPAPER_SOURCE, next.wallpaper.sourceUrl)
            putOptional(prefs, Keys.WALLPAPER_TITLE, next.wallpaper.title)
            putOptional(prefs, Keys.WALLPAPER_AUTHOR, next.wallpaper.author)
            prefs[Keys.DISPLAY_NAME] = next.displayName
        }
    }

    private fun Preferences.toThemeSettings(): ThemeSettings =
        ThemeSettings(
            themeMode = enumOrDefault(this[Keys.THEME_MODE], ThemeMode.LIGHT),
            themePack = enumOrDefault(this[Keys.THEME_PACK], ThemePack.CLOUD),
            dynamicColor = this[Keys.DYNAMIC_COLOR] ?: false,
            customSeedArgb = this[Keys.CUSTOM_SEED] ?: ThemeSettings.CLOUD_SEED,
            fontChoice = enumOrDefault(this[Keys.FONT_FAMILY], FontChoice.INTER),
            surfaceStyle = enumOrDefault(this[Keys.SURFACE_STYLE], SurfaceStyle.FROSTED),
            pureBlack = this[Keys.PURE_BLACK] ?: false,
            calmMode = this[Keys.CALM_MODE] ?: false,
            motion = enumOrDefault(this[Keys.MOTION], MotionPreference.FULL),
            iconLook = enumOrDefault(this[Keys.ICON_VARIANT], IconLook.DAYBREAK),
            companionEnabled = this[Keys.COMPANION_ENABLED] ?: true,
            companionName = this[Keys.COMPANION_NAME]?.trim()?.ifBlank { null }
                ?: ThemeSettings.DEFAULT_COMPANION_NAME,
            companionStyle = enumOrDefault(this[Keys.COMPANION_STYLE], CompanionStyle.BAKHRI),
            wallpaper = WallpaperSettings(
                kind = enumOrDefault(this[Keys.WALLPAPER_KIND], WallpaperKind.BUILT_IN),
                localPath = this[Keys.WALLPAPER_PATH],
                sourceUrl = this[Keys.WALLPAPER_SOURCE],
                title = this[Keys.WALLPAPER_TITLE],
                author = this[Keys.WALLPAPER_AUTHOR],
            ),
            displayName = this[Keys.DISPLAY_NAME] ?: "",
        )

    private fun putOptional(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        key: Preferences.Key<String>,
        value: String?,
    ) {
        if (value == null) prefs.remove(key) else prefs[key] = value
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(
        name: String?,
        default: T,
    ): T = name?.let { saved -> runCatching { enumValueOf<T>(saved) }.getOrNull() } ?: default

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val THEME_PACK = stringPreferencesKey("theme_pack")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val CUSTOM_SEED = longPreferencesKey("custom_seed_color")
        val FONT_FAMILY = stringPreferencesKey("font_family")
        val SURFACE_STYLE = stringPreferencesKey("surface_style")
        val PURE_BLACK = booleanPreferencesKey("pure_black")
        val CALM_MODE = booleanPreferencesKey("calm_mode")
        val MOTION = stringPreferencesKey("motion")
        val ICON_VARIANT = stringPreferencesKey("icon_variant")
        val COMPANION_ENABLED = booleanPreferencesKey("companion_enabled")
        val COMPANION_NAME = stringPreferencesKey("companion_name")
        val COMPANION_STYLE = stringPreferencesKey("companion_style")
        val WALLPAPER_KIND = stringPreferencesKey("wallpaper_kind")
        val WALLPAPER_PATH = stringPreferencesKey("wallpaper_path")
        val WALLPAPER_SOURCE = stringPreferencesKey("wallpaper_source")
        val WALLPAPER_TITLE = stringPreferencesKey("wallpaper_title")
        val WALLPAPER_AUTHOR = stringPreferencesKey("wallpaper_author")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
    }
}
