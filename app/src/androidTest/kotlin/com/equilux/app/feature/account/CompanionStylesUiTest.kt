package com.equilux.app.feature.account

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.equilux.app.ui.toEqThemeConfig
import com.equilux.core.design.scene.Companion
import com.equilux.core.design.scene.EqCompanionStyle
import com.equilux.core.design.scene.LumiMood
import com.equilux.core.design.theme.EquiluxTheme
import com.equilux.core.domain.preferences.ThemeSettings
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CompanionStylesUiTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun everyCompanionStyleRenders() {
        rule.setContent {
            EquiluxTheme(config = ThemeSettings().toEqThemeConfig()) {
                Column {
                    EqCompanionStyle.entries.forEach { style ->
                        Box(modifier = Modifier.size(72.dp).testTag("companion_style_${style.name.lowercase()}")) {
                            Companion(style = style, mood = LumiMood.HAPPY)
                        }
                        Text(text = style.name)
                    }
                }
            }
        }
        rule.waitForIdle()
        EqCompanionStyle.entries.forEach { style ->
            rule.onNodeWithTag("companion_style_${style.name.lowercase()}").assertExists()
        }
    }
}
