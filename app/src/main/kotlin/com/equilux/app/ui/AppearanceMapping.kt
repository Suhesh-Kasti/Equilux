package com.equilux.app.ui

import com.equilux.core.design.theme.EqFont
import com.equilux.core.design.theme.EqMotionMode
import com.equilux.core.design.theme.EqSurfaceStyle
import com.equilux.core.design.theme.EqThemeConfig
import com.equilux.core.design.theme.EqThemeMode
import com.equilux.core.design.theme.EqThemePack
import com.equilux.core.domain.preferences.ThemeSettings

fun ThemeSettings.toEqThemeConfig(): EqThemeConfig =
    EqThemeConfig(
        mode = EqThemeMode.valueOf(themeMode.name),
        pack = EqThemePack.valueOf(themePack.name),
        dynamicColor = dynamicColor,
        customSeedArgb = customSeedArgb,
        font = EqFont.valueOf(fontChoice.name),
        surfaceStyle = EqSurfaceStyle.valueOf(surfaceStyle.name),
        pureBlack = pureBlack,
        calmMode = calmMode,
        motion = EqMotionMode.valueOf(motion.name),
    )
