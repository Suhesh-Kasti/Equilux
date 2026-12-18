package com.equilux.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.equilux.app.ui.toEqThemeConfig
import com.equilux.core.design.theme.EquiluxTheme
import com.equilux.core.domain.preferences.ThemeSettings
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ShellUiTest {
    @get:Rule
    val rule = createComposeRule()

    private fun launchShell() {
        rule.setContent {
            var settings by remember { mutableStateOf(ThemeSettings()) }
            EquiluxTheme(config = settings.toEqThemeConfig()) {
                EquiluxApp(
                    settings = settings,
                    settingsLoaded = false,
                    onUpdateSettings = { transform -> settings = transform(settings) },
                )
            }
        }
    }

    @Test
    fun todayShowsCardsAndTabsNavigate() {
        launchShell()
        rule.onNodeWithTag("today_screen").assertIsDisplayed()
        rule.onNodeWithTag("today_steps_card").assertExists()
        rule.onNodeWithTag("today_sleep_card").assertExists()
        rule.onNodeWithTag("today_screen").performScrollToNode(hasTestTag("today_plan_card"))
        rule.onNodeWithTag("today_plan_card").assertExists()
        rule.onNodeWithTag("today_screen").performScrollToNode(hasTestTag("today_insight_card"))
        rule.onNodeWithTag("today_insight_card").assertExists()

        rule.onNodeWithTag("bottom_tab_1").performClick()
        rule.onNodeWithTag("move_screen").assertIsDisplayed()
        rule.onNodeWithTag("move_segment_control").assertExists()

        rule.onNodeWithTag("bottom_tab_2").performClick()
        rule.onNodeWithTag("fuel_screen").assertIsDisplayed()

        rule.onNodeWithTag("bottom_tab_3").performClick()
        rule.onNodeWithTag("train_screen").assertIsDisplayed()

        rule.onNodeWithTag("bottom_tab_0").performClick()
        rule.onNodeWithTag("today_screen").assertIsDisplayed()
    }

    @Test
    fun horizontalSwipeMovesBetweenTabs() {
        launchShell()
        rule.onNodeWithTag("tab_swipe_area").performTouchInput { swipeLeft() }
        rule.onNodeWithTag("move_screen").assertIsDisplayed()
        rule.onNodeWithTag("tab_swipe_area").performTouchInput { swipeLeft() }
        rule.onNodeWithTag("fuel_screen").assertIsDisplayed()
        rule.onNodeWithTag("tab_swipe_area").performTouchInput { swipeLeft() }
        rule.onNodeWithTag("train_screen").assertIsDisplayed()
        rule.onNodeWithTag("tab_swipe_area").performTouchInput { swipeRight() }
        rule.onNodeWithTag("fuel_screen").assertIsDisplayed()
        rule.onNodeWithTag("tab_swipe_area").performTouchInput { swipeRight() }
        rule.onNodeWithTag("move_screen").assertIsDisplayed()
        rule.onNodeWithTag("tab_swipe_area").performTouchInput { swipeRight() }
        rule.onNodeWithTag("today_screen").assertIsDisplayed()
    }

    @Test
    fun quickLogSheetOpensAndCloses() {
        launchShell()
        rule.onNodeWithTag("quick_log_button").performClick()
        rule.onNodeWithTag("quick_log_content").assertExists()
        rule.onNodeWithContentDescription("Close quick log").performClick()
        rule.onNodeWithTag("quick_log_content").assertDoesNotExist()
    }

    @Test
    fun settingsOpensFromTodayAvatarAndThemePackChanges() {
        launchShell()
        rule.onNodeWithTag("today_avatar").performClick()
        rule.onNodeWithTag("settings_screen").assertIsDisplayed()
        rule.onNodeWithTag("settings_theme_mode").assertExists()
        rule.onNodeWithTag("settings_pack_rose").performClick()
        rule.onNodeWithTag("settings_pack_rose").assertIsSelected()
    }

    @Test
    fun designLabOpensInDebugFromSettings() {
        launchShell()
        rule.onNodeWithTag("today_avatar").performClick()
        rule.onNodeWithTag("settings_screen").assertIsDisplayed()
        rule.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("settings_design_lab"))
        rule.onNodeWithTag("settings_design_lab").performClick()
        rule.onNodeWithTag("design_lab_screen").assertIsDisplayed()
        rule.onNodeWithTag("design_lab_surface_style").assertExists()
    }
}
