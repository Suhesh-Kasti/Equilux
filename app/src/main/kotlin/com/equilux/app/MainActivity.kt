package com.equilux.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.equilux.app.feature.account.AccountViewModel
import com.equilux.app.feature.account.AccountViewModel.Companion.toSummary
import com.equilux.app.feature.account.WelcomeAppearance
import com.equilux.app.feature.account.WelcomeScreen
import com.equilux.app.feature.companion.companionIdentity
import com.equilux.app.feature.onboarding.OnboardingScreen
import com.equilux.app.feature.settings.WallpaperViewModel
import com.equilux.app.steps.HealthSyncRunner
import com.equilux.app.ui.toEqThemeConfig
import com.equilux.app.update.UpdatePromptHost
import com.equilux.app.update.UpdateViewModel
import com.equilux.core.design.theme.EquiluxTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()
    private val updateViewModel: UpdateViewModel by viewModels()

    override fun onResume() {
        super.onResume()
        viewModel.refreshDate()
        updateViewModel.checkOnForeground()
        CoroutineScope(Dispatchers.IO).launch {
            runCatching { HealthSyncRunner.runIfPermitted(applicationContext) }
            runCatching {
                com.equilux.app.notifications.LivePillManager
                    .refresh(applicationContext)
            }
            runCatching {
                com.equilux.app.widgets.WidgetUpdater
                    .refresh(applicationContext)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        CoroutineScope(Dispatchers.IO).launch {
            HealthSyncRunner.runIfPermitted(applicationContext)
            com.equilux.app.notifications.LivePillManager
                .refresh(applicationContext)
            com.equilux.app.widgets.WidgetUpdater
                .refresh(applicationContext)
        }
        val openAiMeal = intent?.getBooleanExtra(
            com.equilux.app.notifications.EquiluxNotifications.EXTRA_OPEN_AI_MEAL,
            false,
        ) == true
        setContent { EquiluxRoot(openAiMealOnLaunch = openAiMeal) }
    }
}

@Composable
private fun EquiluxRoot(openAiMealOnLaunch: Boolean = false) {
    val viewModel: MainViewModel = hiltViewModel()
    val accountViewModel: AccountViewModel = hiltViewModel()
    val wallpaperViewModel: WallpaperViewModel = hiltViewModel()
    val updateViewModel: UpdateViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val accountState by accountViewModel.uiState.collectAsStateWithLifecycle()
    val identity = companionIdentity(
        style = uiState.settings.companionStyle,
        sex = uiState.profile?.sex,
        configuredName = uiState.settings.companionName,
    )
    var openAiMeal by remember { mutableStateOf(openAiMealOnLaunch) }
    val appearance = WelcomeAppearance(
        companionName = identity.displayName,
        companionStyle = uiState.settings.companionStyle,
        companionBeard = identity.showBeard,
    )
    EquiluxTheme(config = uiState.settings.toEqThemeConfig()) {
        UpdatePromptHost(updateViewModel)
        if (!uiState.loaded || !accountState.initialized) {
            Box(modifier = Modifier.fillMaxSize().background(Color(0xFFF6F3FF)))
        } else {
            val destination = when {
                !accountState.welcomeDismissed -> 0
                !accountState.onboardingDone -> 1
                else -> 2
            }
            AnimatedContent(
                targetState = destination,
                transitionSpec = {
                    fadeIn(tween(300, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(180, easing = FastOutSlowInEasing))
                },
                label = "authGate",
            ) { screen ->
                when (screen) {
                    0 -> WelcomeScreen(
                        account = accountState,
                        appearance = appearance,
                        onSignIn = accountViewModel::signInWithPassword,
                        onSignUp = accountViewModel::signUpWithPassword,
                        onGoogleToken = accountViewModel::signInWithGoogle,
                        onForgotPassword = accountViewModel::requestPasswordReset,
                        onContinueOffline = accountViewModel::continueOffline,
                        onServerChange = accountViewModel::updateServerUrl,
                        onGoogleError = accountViewModel::showError,
                        onClearFeedback = accountViewModel::clearFeedback,
                    )

                    1 -> OnboardingScreen(appearance = appearance)

                    else -> EquiluxApp(
                        settings = uiState.settings,
                        settingsLoaded = uiState.loaded,
                        profile = uiState.profile,
                        todayLayout = uiState.todayLayout,
                        onUpdateTodayLayout = viewModel::updateTodayLayout,
                        todaySteps = uiState.todaySteps,
                        stepStreak = uiState.stepStreak,
                        weekSteps = uiState.weekSteps,
                        monthSteps = uiState.monthSteps,
                        onUpdateStepGoal = viewModel::updateStepGoal,
                        wellness = uiState.wellness,
                        onUpdateWellness = viewModel::updateWellness,
                        openAiMealOnLaunch = openAiMeal,
                        onAiMealLaunchHandled = { openAiMeal = false },
                        updateViewModel = updateViewModel,
                        onUpdateSettings = viewModel::updateThemeSettings,
                        wallpaperViewModel = wallpaperViewModel,
                        account = accountState.toSummary(),
                        onOpenAuth = accountViewModel::openAuth,
                        onSyncNow = accountViewModel::syncNow,
                        onSignOut = accountViewModel::signOut,
                    )
                }
            }
        }
    }
}
