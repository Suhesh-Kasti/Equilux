package com.equilux.app.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.design.components.EqIcon
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.nutrition.ActivityLevel
import com.equilux.core.domain.nutrition.Experience
import com.equilux.core.domain.nutrition.Goal
import com.equilux.core.domain.nutrition.MacroTargets
import java.util.Locale
import kotlin.math.roundToInt

@Composable
internal fun StepGoal(
    state: OnboardingUiState,
    onGoalChange: (Goal) -> Unit,
    onActivityChange: (ActivityLevel) -> Unit,
    onExperienceChange: (Experience) -> Unit,
    onPaceChange: (Float) -> Unit,
) {
    val colors = LocalEqColors.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        OnboardingHeadline(
            title = stringResource(R.string.onboarding_goal_title),
            subtitle = stringResource(R.string.onboarding_goal_subtitle),
        )
        Goal.entries.forEach { goal ->
            GoalChoiceCard(
                title = stringResource(goalTitleRes(goal)),
                subtitle = stringResource(goalDescRes(goal)),
                icon = goalIcon(goal),
                selected = state.goal == goal,
                onClick = { onGoalChange(goal) },
                testTag = "onboarding_goal_${goal.name.lowercase()}",
            )
        }
        if (state.goal != Goal.MAINTAIN) {
            BigStepperCard(
                label = stringResource(R.string.onboarding_pace),
                value = String.format(Locale.US, "%.2f", state.weeklyRateKg),
                unit = stringResource(R.string.onboarding_pace_unit),
                onMinus = { onPaceChange(-0.05f) },
                onPlus = { onPaceChange(0.05f) },
                testTagPrefix = "onboarding_pace",
                modifier = Modifier.padding(top = EqSpacing.xs),
            )
        }
        SectionLabel(stringResource(R.string.onboarding_activity))
        ChoiceChipsRow(
            labels = ActivityLevel.entries.map { stringResource(activityLabelRes(it)) },
            selectedIndex = state.activity.ordinal,
            onSelect = { index -> onActivityChange(ActivityLevel.entries[index]) },
            tagPrefix = "onboarding_activity",
        )
        SectionLabel(stringResource(R.string.onboarding_experience))
        ChoiceChipsRow(
            labels = Experience.entries.map { stringResource(experienceLabelRes(it)) },
            selectedIndex = state.experience.ordinal,
            onSelect = { index -> onExperienceChange(Experience.entries[index]) },
            tagPrefix = "onboarding_experience",
        )
        Text(
            text = stringResource(R.string.onboarding_targets_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = EqSpacing.xs),
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = LocalEqColors.current.secondaryText,
        modifier = Modifier.padding(top = EqSpacing.xs),
    )
}

internal fun goalTitleRes(goal: Goal): Int =
    when (goal) {
        Goal.LOSE -> R.string.onboarding_goal_lose
        Goal.MAINTAIN -> R.string.onboarding_goal_maintain
        Goal.GAIN -> R.string.onboarding_goal_gain
    }

internal fun goalDescRes(goal: Goal): Int =
    when (goal) {
        Goal.LOSE -> R.string.onboarding_goal_lose_desc
        Goal.MAINTAIN -> R.string.onboarding_goal_maintain_desc
        Goal.GAIN -> R.string.onboarding_goal_gain_desc
    }

internal fun goalIcon(goal: Goal): ImageVector =
    when (goal) {
        Goal.LOSE -> EqIcons.Fire
        Goal.MAINTAIN -> EqIcons.Favorite
        Goal.GAIN -> EqIcons.Bolt
    }

internal fun activityLabelRes(activity: ActivityLevel): Int =
    when (activity) {
        ActivityLevel.SEDENTARY -> R.string.onboarding_activity_sedentary
        ActivityLevel.LIGHT -> R.string.onboarding_activity_light
        ActivityLevel.MODERATE -> R.string.onboarding_activity_moderate
        ActivityLevel.VERY_ACTIVE -> R.string.onboarding_activity_very_active
    }

internal fun experienceLabelRes(experience: Experience): Int =
    when (experience) {
        Experience.BEGINNER -> R.string.onboarding_experience_beginner
        Experience.INTERMEDIATE -> R.string.onboarding_experience_intermediate
        Experience.ADVANCED -> R.string.onboarding_experience_advanced
    }

@Composable
internal fun StepTargets(
    state: OnboardingUiState,
    targets: MacroTargets,
    age: Int,
    onStepGoalChange: (Int) -> Unit,
) {
    val colors = LocalEqColors.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        OnboardingHeadline(
            title = stringResource(R.string.onboarding_targets_title),
            subtitle = stringResource(R.string.onboarding_targets_steps_hint) + " " + age,
        )
        TargetsCaloriesCard(targets = targets, colors = colors)
        TargetsWaterCard(waterMl = targets.waterMl)
        BigStepperCard(
            label = stringResource(R.string.onboarding_targets_steps),
            value = state.stepGoal.toString(),
            unit = stringResource(R.string.onboarding_steps_unit),
            onMinus = { onStepGoalChange(-500) },
            onPlus = { onStepGoalChange(500) },
            testTagPrefix = "onboarding_steps",
        )
        targets.safetyNote?.let { note ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onboardingPanel(
                        shape = RoundedCornerShape(18.dp),
                        tint = colors.data.warning.fill,
                    ).padding(horizontal = EqSpacing.m, vertical = EqSpacing.s),
            ) {
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.data.warning.deep,
                )
            }
        }
        Text(
            text = stringResource(R.string.onboarding_targets_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(EqSpacing.xs))
    }
}

@Composable
private fun TargetsCaloriesCard(
    targets: MacroTargets,
    colors: com.equilux.core.design.tokens.EqColors,
) {
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .onboardingPanel(shape = shape)
            .padding(EqSpacing.m),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        Text(
            text = stringResource(R.string.onboarding_targets_kcal),
            style = MaterialTheme.typography.labelLarge,
            color = colors.secondaryText,
        )
        Text(
            text = stringResource(R.string.onboarding_kcal_value, targets.caloriesKcal.roundToInt()),
            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
            color = colors.accent,
        )
        Text(
            text = stringResource(R.string.onboarding_targets_kcal_hint),
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText,
        )
        Spacer(modifier = Modifier.height(EqSpacing.xs))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            MacroCell(
                label = stringResource(R.string.onboarding_targets_protein),
                value = stringResource(R.string.onboarding_grams, targets.proteinG.roundToInt()),
                color = colors.data.protein.deep,
                modifier = Modifier.weight(1f),
            )
            MacroCell(
                label = stringResource(R.string.onboarding_targets_carbs),
                value = stringResource(R.string.onboarding_grams, targets.carbsG.roundToInt()),
                color = colors.data.carbs.deep,
                modifier = Modifier.weight(1f),
            )
            MacroCell(
                label = stringResource(R.string.onboarding_targets_fat),
                value = stringResource(R.string.onboarding_grams, targets.fatG.roundToInt()),
                color = colors.data.fat.deep,
                modifier = Modifier.weight(1f),
            )
        }
        Text(
            text = stringResource(R.string.onboarding_targets_macros_hint),
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText,
        )
    }
}

@Composable
private fun MacroCell(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = LocalEqColors.current.secondaryText)
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = color,
        )
    }
}

@Composable
private fun TargetsWaterCard(waterMl: Int) {
    val colors = LocalEqColors.current
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier = Modifier.fillMaxWidth().onboardingPanel(shape = shape).padding(EqSpacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Box(
            modifier = Modifier
                .size(
                    40.dp,
                ).clip(CircleShape)
                .onboardingPanel(shape = CircleShape, tint = colors.data.water.fill),
            contentAlignment = Alignment.Center,
        ) {
            EqIcon(icon = EqIcons.WaterDrop, contentDescription = null, tint = colors.data.water.deep, size = 20.dp)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.onboarding_targets_water),
                style = MaterialTheme.typography.labelLarge,
                color = colors.secondaryText,
            )
            Text(
                text = stringResource(R.string.onboarding_ml_value, waterMl),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.ink,
            )
        }
        Text(
            text = stringResource(R.string.onboarding_targets_water_hint),
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}
