package com.equilux.app.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.equilux.app.R
import com.equilux.app.feature.onboarding.BigStepperCard
import com.equilux.app.feature.onboarding.ChoiceChipsRow
import com.equilux.app.feature.onboarding.GoalChoiceCard
import com.equilux.app.feature.onboarding.OnboardingTextField
import com.equilux.app.feature.onboarding.activityLabelRes
import com.equilux.app.feature.onboarding.experienceLabelRes
import com.equilux.app.feature.onboarding.goalDescRes
import com.equilux.app.feature.onboarding.goalIcon
import com.equilux.app.feature.onboarding.goalTitleRes
import com.equilux.core.design.components.EqScaffold
import com.equilux.core.design.components.EqTopBar
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.components.PrimaryPillButton
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.data.TargetSnapshot
import com.equilux.core.domain.nutrition.ActivityLevel
import com.equilux.core.domain.nutrition.Experience
import com.equilux.core.domain.nutrition.Goal
import com.equilux.core.domain.nutrition.MacroTargets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ProfileEditScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileEditViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    LaunchedEffect(state.saved) {
        if (state.saved) onBack()
    }
    val horizontal = Modifier.padding(horizontal = EqSpacing.page)
    EqScaffold(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
            EqTopBar(title = stringResource(R.string.profile_edit_title), onBack = onBack)
            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("profile_edit_screen"),
                contentPadding = PaddingValues(bottom = EqSpacing.section),
                verticalArrangement = Arrangement.spacedBy(EqSpacing.m),
            ) {
                item { ProfileIdentitySection(state, viewModel, horizontal) }
                item {
                    TargetsPreviewCard(
                        targets = viewModel.targetsFor(state),
                        modifier = horizontal,
                    )
                }
                item { ProfileCustomTargetsSection(state, viewModel, horizontal) }
                item { ProfilePlanSection(state, viewModel, horizontal) }
                item { ProfileHistorySection(history = history, modifier = horizontal) }
                item {
                    PrimaryPillButton(
                        text = stringResource(R.string.profile_edit_save),
                        onClick = viewModel::save,
                        enabled = !state.saving,
                        modifier = horizontal.fillMaxWidth().testTag("profile_edit_save"),
                    )
                }
                state.error?.let { error ->
                    item {
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodySmall,
                            color = LocalEqColors.current.data.warning.deep,
                            modifier = horizontal,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileIdentitySection(
    state: ProfileEditUiState,
    viewModel: ProfileEditViewModel,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(EqSpacing.s)) {
        Text(
            text = stringResource(R.string.profile_edit_section_profile),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = LocalEqColors.current.ink,
        )
        OnboardingTextField(
            value = state.name,
            onValueChange = viewModel::onNameChange,
            placeholder = stringResource(R.string.onboarding_name_placeholder),
            testTag = "profile_edit_name",
        )
        BigStepperCard(
            label = stringResource(R.string.onboarding_height),
            value = state.heightCm.toString(),
            unit = "cm",
            onMinus = { viewModel.onHeightChange(-1) },
            onPlus = { viewModel.onHeightChange(1) },
            testTagPrefix = "profile_edit_height",
        )
        BigStepperCard(
            label = stringResource(R.string.onboarding_weight),
            value = state.weightKg.toString(),
            unit = "kg",
            onMinus = { viewModel.onWeightChange(-1) },
            onPlus = { viewModel.onWeightChange(1) },
            testTagPrefix = "profile_edit_weight",
        )
    }
}

@Composable
private fun TargetsPreviewCard(
    targets: MacroTargets,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier = modifier.fillMaxWidth().eqPanelSurface(shape = shape).padding(EqSpacing.m),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        Text(
            text = stringResource(R.string.profile_edit_targets_preview),
            style = MaterialTheme.typography.labelLarge,
            color = colors.secondaryText,
        )
        Text(
            text = stringResource(R.string.onboarding_kcal_value, targets.caloriesKcal.roundToInt()),
            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
            color = colors.accent,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            PreviewMacro(
                stringResource(R.string.onboarding_targets_protein),
                targets.proteinG.roundToInt(),
                colors.data.protein.deep,
            )
            PreviewMacro(
                stringResource(R.string.onboarding_targets_carbs),
                targets.carbsG.roundToInt(),
                colors.data.carbs.deep,
            )
            PreviewMacro(
                stringResource(R.string.onboarding_targets_fat),
                targets.fatG.roundToInt(),
                colors.data.fat.deep,
            )
            PreviewMacro(stringResource(R.string.onboarding_targets_water), targets.waterMl, colors.data.water.deep)
        }
        targets.safetyNote?.let { note ->
            Text(text = note, style = MaterialTheme.typography.bodySmall, color = colors.data.warning.deep)
        }
        Text(
            text = stringResource(R.string.onboarding_targets_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText,
        )
    }
}

@Composable
private fun PreviewMacro(
    label: String,
    value: Int,
    color: androidx.compose.ui.graphics.Color,
) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = LocalEqColors.current.secondaryText)
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = color,
        )
    }
}

@Composable
private fun ProfileCustomTargetsSection(
    state: ProfileEditUiState,
    viewModel: ProfileEditViewModel,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(EqSpacing.s)) {
        PillChip(
            text = stringResource(R.string.profile_custom_targets_toggle),
            selected = state.customTargets,
            onClick = { viewModel.onCustomTargetsChange(!state.customTargets) },
            modifier = Modifier.testTag("profile_custom_toggle"),
        )
        if (state.customTargets) {
            Text(
                text = stringResource(R.string.profile_custom_targets_hint),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
            CustomTargetField(
                label = stringResource(R.string.profile_custom_kcal),
                value = state.customKcal,
                onChange = { viewModel.onCustomFieldChange("kcal", it) },
                tag = "profile_custom_kcal",
            )
            CustomTargetField(
                label = stringResource(R.string.profile_custom_protein),
                value = state.customProtein,
                onChange = { viewModel.onCustomFieldChange("protein", it) },
                tag = "profile_custom_protein",
            )
            CustomTargetField(
                label = stringResource(R.string.profile_custom_carbs),
                value = state.customCarbs,
                onChange = { viewModel.onCustomFieldChange("carbs", it) },
                tag = "profile_custom_carbs",
            )
            CustomTargetField(
                label = stringResource(R.string.profile_custom_fat),
                value = state.customFat,
                onChange = { viewModel.onCustomFieldChange("fat", it) },
                tag = "profile_custom_fat",
            )
            CustomTargetField(
                label = stringResource(R.string.profile_custom_water),
                value = state.customWater,
                onChange = { viewModel.onCustomFieldChange("water", it) },
                tag = "profile_custom_water",
            )
        }
    }
}

@Composable
private fun CustomTargetField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    tag: String,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag(tag),
        shape = RoundedCornerShape(18.dp),
    )
}

@Composable
private fun ProfilePlanSection(
    state: ProfileEditUiState,
    viewModel: ProfileEditViewModel,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(EqSpacing.s)) {
        Text(
            text = stringResource(R.string.profile_edit_section_plan),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.ink,
        )
        Goal.entries.forEach { goal ->
            GoalChoiceCard(
                title = stringResource(goalTitleRes(goal)),
                subtitle = stringResource(goalDescRes(goal)),
                icon = goalIcon(goal),
                selected = state.goal == goal,
                onClick = { viewModel.onGoalChange(goal) },
                testTag = "profile_goal_${goal.name.lowercase()}",
            )
        }
        if (state.goal != Goal.MAINTAIN) {
            BigStepperCard(
                label = stringResource(R.string.onboarding_pace),
                value = String.format(Locale.US, "%.2f", state.weeklyRateKg),
                unit = stringResource(R.string.onboarding_pace_unit),
                onMinus = { viewModel.onPaceChange(-0.05f) },
                onPlus = { viewModel.onPaceChange(0.05f) },
                testTagPrefix = "profile_edit_pace",
            )
        }
        ChoiceChipsRow(
            labels = ActivityLevel.entries.map { stringResource(activityLabelRes(it)) },
            selectedIndex = state.activity.ordinal,
            onSelect = { index -> viewModel.onActivityChange(ActivityLevel.entries[index]) },
            tagPrefix = "profile_activity",
        )
        ChoiceChipsRow(
            labels = Experience.entries.map { stringResource(experienceLabelRes(it)) },
            selectedIndex = state.experience.ordinal,
            onSelect = { index -> viewModel.onExperienceChange(Experience.entries[index]) },
            tagPrefix = "profile_experience",
        )
        BigStepperCard(
            label = stringResource(R.string.onboarding_targets_steps),
            value = state.stepGoal.toString(),
            unit = stringResource(R.string.onboarding_steps_unit),
            onMinus = { viewModel.onStepGoalChange(-500) },
            onPlus = { viewModel.onStepGoalChange(500) },
            testTagPrefix = "profile_edit_steps",
        )
    }
}

@Composable
private fun ProfileHistorySection(
    history: List<TargetSnapshot>,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
        Text(
            text = stringResource(R.string.profile_edit_history),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.ink,
        )
        if (history.isEmpty()) {
            Text(
                text = stringResource(R.string.profile_edit_history_empty),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
        } else {
            val locale = LocalConfiguration.current.locales[0]
            val format = SimpleDateFormat("MMM d, HH:mm", locale)
            history.take(4).forEach { snapshot ->
                val goalLabel = runCatching { Goal.valueOf(snapshot.goal) }
                    .map { stringResource(goalTitleRes(it)) }
                    .getOrDefault(snapshot.goal)
                Column {
                    Text(
                        text = stringResource(
                            R.string.profile_edit_history_item,
                            snapshot.kcal,
                            snapshot.stepGoal,
                            goalLabel,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.ink,
                    )
                    Text(
                        text = format.format(Date(snapshot.recordedAt)),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText,
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
            }
        }
    }
}
