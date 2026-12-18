package com.equilux.app.feature.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.equilux.app.R
import com.equilux.app.feature.account.WelcomeAppearance
import com.equilux.core.design.components.EqScaffold
import com.equilux.core.design.components.PrimaryPillButton
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalCalmMode
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.design.tokens.LocalEqMotion

@Composable
fun OnboardingScreen(
    appearance: WelcomeAppearance,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val reduced = LocalEqMotion.current.reduced || LocalCalmMode.current
    EqScaffold(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = EqSpacing.page)
                .testTag("onboarding_screen"),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            OnboardingProgress(step = state.step)
            AnimatedContent(
                targetState = state.step,
                transitionSpec = {
                    if (reduced) {
                        fadeIn(tween(120)) togetherWith fadeOut(tween(100))
                    } else {
                        fadeIn(tween(200, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(tween(120, easing = FastOutSlowInEasing))
                    }
                },
                modifier = Modifier.weight(1f).fillMaxWidth(),
                label = "onboardingStep",
            ) { step ->
                OnboardingStepBody(
                    step = step,
                    state = state,
                    appearance = appearance,
                    viewModel = viewModel,
                )
            }
            OnboardingError(message = state.error)
            OnboardingBottomBar(
                step = state.step,
                saving = state.saving,
                onBack = viewModel::backStep,
                onNext = viewModel::nextStep,
            )
            Spacer(modifier = Modifier.height(EqSpacing.s))
        }
    }
}

@Composable
private fun OnboardingStepBody(
    step: Int,
    state: OnboardingUiState,
    appearance: WelcomeAppearance,
    viewModel: OnboardingViewModel,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = EqSpacing.m),
        verticalArrangement = Arrangement.Center,
    ) {
        when (step) {
            0 -> StepName(state = state, appearance = appearance, onNameChange = viewModel::onNameChange)

            1 -> StepBirthday(
                state = state,
                age = viewModel.ageFor(state),
                onBirthDateChange = viewModel::onBirthDateChange,
            )

            2 -> StepBody(
                state = state,
                onSexChange = viewModel::onSexChange,
                onHeightChange = viewModel::onHeightChange,
                onWeightChange = viewModel::onWeightChange,
            )

            3 -> StepGoal(
                state = state,
                onGoalChange = viewModel::onGoalChange,
                onActivityChange = viewModel::onActivityChange,
                onExperienceChange = viewModel::onExperienceChange,
                onPaceChange = viewModel::onPaceChange,
            )

            else -> StepTargets(
                state = state,
                targets = viewModel.targetsFor(state),
                age = viewModel.ageFor(state),
                onStepGoalChange = viewModel::onStepGoalChange,
            )
        }
        Spacer(modifier = Modifier.height(EqSpacing.m))
    }
}

@Composable
private fun OnboardingProgress(step: Int) {
    val colors = LocalEqColors.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = EqSpacing.s),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.onboarding_setup),
                style = MaterialTheme.typography.labelMedium,
                color = colors.secondaryText,
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = stringResource(
                    R.string.onboarding_step_of,
                    step + 1,
                    OnboardingViewModel.LAST_STEP + 1,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = colors.secondaryText,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            repeat(OnboardingViewModel.LAST_STEP + 1) { index ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (index <= step) colors.accent else colors.hairline),
                )
            }
        }
    }
}

@Composable
private fun OnboardingError(message: String?) {
    val colors = LocalEqColors.current
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn(tween(160)),
        exit = fadeOut(tween(120)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = EqSpacing.xs)
                .clip(RoundedCornerShape(18.dp))
                .background(colors.data.warning.fill)
                .padding(horizontal = EqSpacing.m, vertical = EqSpacing.xs)
                .testTag("onboarding_error"),
        ) {
            Text(
                text = message.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = colors.data.warning.deep,
            )
        }
    }
}

@Composable
private fun OnboardingBottomBar(
    step: Int,
    saving: Boolean,
    onBack: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (step > 0) {
            SecondaryPillButtonForOnboarding(
                text = stringResource(R.string.onboarding_back),
                onClick = onBack,
                enabled = !saving,
                modifier = Modifier.weight(1f).testTag("onboarding_back"),
            )
        }
        PrimaryPillButton(
            text = stringResource(
                if (step ==
                    OnboardingViewModel.LAST_STEP
                ) {
                    R.string.onboarding_start_day
                } else {
                    R.string.onboarding_continue
                },
            ),
            onClick = onNext,
            enabled = !saving,
            modifier = Modifier.weight(if (step > 0) 1.5f else 1f).testTag("onboarding_continue"),
        )
    }
}

@Composable
private fun SecondaryPillButtonForOnboarding(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    com.equilux.app.feature.account.SecondaryPillButton(
        text = text,
        onClick = onClick,
        testTag = "onboarding_back_inner",
        modifier = modifier,
        enabled = enabled,
    )
}
