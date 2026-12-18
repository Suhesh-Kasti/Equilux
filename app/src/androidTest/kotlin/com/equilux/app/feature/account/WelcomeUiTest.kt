package com.equilux.app.feature.account

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.equilux.app.ui.toEqThemeConfig
import com.equilux.core.design.theme.EquiluxTheme
import com.equilux.core.domain.preferences.CompanionStyle
import com.equilux.core.domain.preferences.ThemeSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WelcomeUiTest {
    @get:Rule
    val rule = createComposeRule()

    private fun launch(
        onSignIn: (String, String) -> Unit = { _, _ -> },
        onSignUp: (String, String, String) -> Unit = { _, _, _ -> },
        onForgot: (String) -> Unit = {},
        onOffline: () -> Unit = {},
    ) {
        rule.setContent {
            EquiluxTheme(config = ThemeSettings().toEqThemeConfig()) {
                WelcomeScreen(
                    account = AccountUiState(initialized = true, welcomeDismissed = false),
                    appearance = WelcomeAppearance("Kamini", CompanionStyle.BLOB),
                    onSignIn = onSignIn,
                    onSignUp = onSignUp,
                    onGoogleToken = { _, _ -> },
                    onForgotPassword = onForgot,
                    onContinueOffline = onOffline,
                    onServerChange = {},
                    onGoogleError = {},
                    onClearFeedback = {},
                )
            }
        }
    }

    @Test
    fun welcomeShowsCompanionBubbleAndActions() {
        launch()
        rule.onNodeWithTag("welcome_screen").assertIsDisplayed()
        rule.onNodeWithTag("welcome_companion").assertIsDisplayed()
        rule.onNodeWithTag("welcome_bubble").assertIsDisplayed()
        rule.onNodeWithTag("welcome_sign_in").assertIsDisplayed()
        rule.onNodeWithTag("welcome_sign_up").assertIsDisplayed()
        rule.onNodeWithTag("welcome_offline").assertIsDisplayed()
        rule.onNodeWithTag("welcome_server").assertIsDisplayed()
    }

    @Test
    fun companionTapOpensAuthDrawer() {
        launch()
        rule.onNodeWithTag("welcome_companion").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("welcome_auth_sheet").assertIsDisplayed()
        rule.onNodeWithTag("welcome_auth_submit").assertIsNotEnabled()
    }

    @Test
    fun signInDrawerSubmitsEmailAndPassword() {
        var capturedEmail = ""
        var capturedPassword = ""
        launch(onSignIn = { email, password ->
            capturedEmail = email
            capturedPassword = password
        })
        rule.onNodeWithTag("welcome_sign_in").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("welcome_email").performTextInput("hello@equilux.test")
        rule.onNodeWithTag("welcome_password").performTextInput("secret-password")
        rule.onNodeWithTag("welcome_auth_submit").performClick()
        assertEquals("hello@equilux.test", capturedEmail)
        assertEquals("secret-password", capturedPassword)
    }

    @Test
    fun signUpDrawerCollectsConfirmationAndSubmits() {
        var capturedEmail = ""
        var capturedPassword = ""
        var capturedConfirm = ""
        launch(onSignUp = { email, password, confirm ->
            capturedEmail = email
            capturedPassword = password
            capturedConfirm = confirm
        })
        rule.onNodeWithTag("welcome_sign_up").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("welcome_confirm_password").assertIsDisplayed()
        rule.onNodeWithTag("welcome_email").performTextInput("new@equilux.test")
        rule.onNodeWithTag("welcome_password").performTextInput("longpassword")
        rule.onNodeWithTag("welcome_confirm_password").performTextInput("longpassword")
        rule.onNodeWithTag("welcome_auth_submit").performClick()
        assertEquals("new@equilux.test", capturedEmail)
        assertEquals("longpassword", capturedPassword)
        assertEquals("longpassword", capturedConfirm)
    }

    @Test
    fun forgotPasswordDialogValidatesAndSubmits() {
        var requested = ""
        launch(onForgot = { requested = it })
        rule.onNodeWithTag("welcome_sign_in").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("welcome_forgot").performClick()
        rule.onNodeWithTag("welcome_reset_email").assertIsDisplayed()
        rule.onNodeWithTag("welcome_reset_email").performTextInput("reset@equilux.test")
        rule.onNodeWithText("Send reset link").performClick()
        assertEquals("reset@equilux.test", requested)
    }

    @Test
    fun offlineActionInvokesCallback() {
        var offline = false
        launch(onOffline = { offline = true })
        rule.onNodeWithTag("welcome_offline").performClick()
        assertTrue(offline)
    }
}
