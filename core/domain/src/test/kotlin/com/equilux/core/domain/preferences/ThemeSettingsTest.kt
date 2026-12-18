package com.equilux.core.domain.preferences

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeSettingsTest {
    @Test
    fun defaultsMatchCloudLightFriendlyLook() {
        val settings = ThemeSettings()
        assertEquals(ThemeMode.LIGHT, settings.themeMode)
        assertEquals(ThemePack.CLOUD, settings.themePack)
        assertEquals(FontChoice.INTER, settings.fontChoice)
        assertEquals(SurfaceStyle.FROSTED, settings.surfaceStyle)
        assertEquals(MotionPreference.FULL, settings.motion)
        assertEquals(IconLook.DAYBREAK, settings.iconLook)
        assertFalse(settings.dynamicColor)
        assertFalse(settings.pureBlack)
        assertFalse(settings.calmMode)
        assertTrue(settings.companionEnabled)
        assertEquals("Kamini", settings.companionName)
    }
}
