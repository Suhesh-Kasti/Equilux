package com.equilux.app.ui

import com.equilux.core.design.theme.EqFont
import com.equilux.core.design.theme.EqMotionMode
import com.equilux.core.design.theme.EqSurfaceStyle
import com.equilux.core.design.theme.EqThemeMode
import com.equilux.core.design.theme.EqThemePack
import com.equilux.core.domain.preferences.CompanionStyle
import com.equilux.core.domain.preferences.FontChoice
import com.equilux.core.domain.preferences.IconLook
import com.equilux.core.domain.preferences.MotionPreference
import com.equilux.core.domain.preferences.SurfaceStyle
import com.equilux.core.domain.preferences.ThemeMode
import com.equilux.core.domain.preferences.ThemePack
import com.equilux.core.domain.preferences.ThemeSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearanceMappingTest {
    @Test
    fun mapsEverySettingsFieldToThemeConfig() {
        val settings = ThemeSettings(
            themeMode = ThemeMode.DARK,
            themePack = ThemePack.ROSE,
            dynamicColor = true,
            customSeedArgb = 0xFF336699,
            fontChoice = FontChoice.LORA,
            surfaceStyle = SurfaceStyle.LIQUID,
            pureBlack = true,
            calmMode = true,
            motion = MotionPreference.REDUCED,
            iconLook = IconLook.MIDNIGHT,
            companionEnabled = false,
            companionStyle = CompanionStyle.MOON,
        )
        val config = settings.toEqThemeConfig()
        assertEquals(EqThemeMode.DARK, config.mode)
        assertEquals(EqThemePack.ROSE, config.pack)
        assertTrue(config.dynamicColor)
        assertEquals(0xFF336699, config.customSeedArgb)
        assertEquals(EqFont.LORA, config.font)
        assertEquals(EqSurfaceStyle.LIQUID, config.surfaceStyle)
        assertTrue(config.pureBlack)
        assertTrue(config.calmMode)
        assertEquals(EqMotionMode.REDUCED, config.motion)
    }

    @Test
    fun defaultSettingsMapToCloudMaterialSystem() {
        val config = ThemeSettings().toEqThemeConfig()
        assertEquals(EqThemeMode.LIGHT, config.mode)
        assertEquals(EqThemePack.CLOUD, config.pack)
        assertEquals(EqFont.INTER, config.font)
        assertEquals(EqSurfaceStyle.FROSTED, config.surfaceStyle)
        assertEquals(EqMotionMode.FULL, config.motion)
    }
}
