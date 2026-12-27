package com.equilux.app.feature.train

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.design.components.DayInfo
import com.equilux.core.design.components.EqIcon
import com.equilux.core.design.components.EqTopBar
import com.equilux.core.design.components.HeroImageCard
import com.equilux.core.design.components.MuscleChip
import com.equilux.core.design.components.PrimaryPillButton
import com.equilux.core.design.components.SegmentedControl
import com.equilux.core.design.components.WeekStrip
import com.equilux.core.design.components.WeekStripLegend
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.theme.tabular
import com.equilux.core.design.tokens.EqSizes
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.data.StepDay
import com.equilux.core.domain.wellness.WellnessSnapshot
import java.time.LocalDate

@Composable
fun TrainScreen(
    modifier: Modifier = Modifier,
    wellness: WellnessSnapshot = WellnessSnapshot(),
    onUpdateWellness: (((WellnessSnapshot) -> WellnessSnapshot) -> Unit)? = null,
    weekSteps: List<StepDay> = emptyList(),
) {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var selectedDay by rememberSaveable { mutableIntStateOf(LocalDate.now().dayOfMonth) }
    var splitIndex by rememberSaveable { mutableIntStateOf(0) }
    var planIndex by rememberSaveable { mutableIntStateOf(0) }
    val horizontal = Modifier.padding(horizontal = EqSpacing.page)
    val days = trainDayInfos(weekSteps, wellness)
    val plans = if (splitIndex == 0) MuscleGroupPlans else PushPullLegsPlans
    val safePlanIndex = planIndex.coerceIn(0, plans.lastIndex)
    val plan = plans[safePlanIndex]
    val splitOptions = SplitLabels.map { stringResource(it) }
    val todayWeekday = LocalDate.now().dayOfWeek.value
    val todayCustomPlan = wellness.plans.firstOrNull { it.weekday == todayWeekday && !it.restDay }?.name
    val workoutPlanTitle = todayCustomPlan ?: stringResource(plan.titleRes)
    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("train_screen"),
        contentPadding = PaddingValues(bottom = EqSizes.bottomBarClearance + navBottom),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.m),
    ) {
        item { EqTopBar(title = stringResource(R.string.train_title)) }
        item { TrainWeekSection(days, selectedDay, { selectedDay = it }, horizontal) }
        item {
            TrainSplitSection(
                options = splitOptions,
                selectedIndex = splitIndex,
                onSelect = { index ->
                    splitIndex = index
                    planIndex = 0
                },
                modifier = horizontal,
            )
        }
        item { TrainGroupSection(plans, safePlanIndex, { planIndex = it }, horizontal) }
        item { TrainPlanHeroItem(plan = plan, modifier = horizontal) }
        item {
            TrainWorkoutItem(
                wellness = wellness,
                planTitle = workoutPlanTitle,
                onUpdateWellness = onUpdateWellness,
                modifier = horizontal,
            )
        }
        item { ExercisePlanTodayCard(wellness = wellness, modifier = horizontal) }
        item { TrainPlanPanel(wellness = wellness, onUpdateWellness = onUpdateWellness, modifier = horizontal) }
        item { TrainExercisesHeader(count = plan.exercises.size, modifier = horizontal) }
        items(plan.exercises.size, key = { index -> plan.exercises[index].nameRes }) { index ->
            ExerciseCard(
                index = index + 1,
                sample = plan.exercises[index],
                modifier = horizontal.fillMaxWidth().testTag("train_exercise_card").animateItem(),
            )
        }
        item { Spacer(modifier = Modifier.height(EqSpacing.xs)) }
    }
}

private fun trainDayInfos(
    weekSteps: List<StepDay>,
    wellness: WellnessSnapshot,
): List<DayInfo> {
    val today = LocalDate.now()
    val byDate = weekSteps.associateBy { it.localDate }
    val workoutDates = wellness.workouts.map { it.localDate }.toSet()
    val sleepDates = wellness.sleep.map { it.localDate }.toSet()
    val goal = 8000
    return (6 downTo 0).map { offset ->
        val date = today.minusDays(offset.toLong())
        val steps = byDate[date.toString()]?.steps ?: 0
        DayInfo(
            day = date.dayOfMonth,
            progress = (steps.toFloat() / goal).coerceIn(0f, 1f),
            isToday = offset == 0,
            hasWorkout = date.toString() in workoutDates,
            hasSleep = date.toString() in sleepDates,
        )
    }
}

@Composable
private fun TrainWeekSection(
    days: List<DayInfo>,
    selectedDay: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
        WeekStrip(days = days, selectedDay = selectedDay, onSelect = onSelect, modifier = modifier)
        WeekStripLegend(modifier = modifier.padding(start = 2.dp))
    }
}

@Composable
private fun TrainSplitSection(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier,
) {
    SegmentedControl(
        options = options,
        selectedIndex = selectedIndex,
        onSelect = onSelect,
        modifier = modifier.testTag("train_split_control"),
        glass = true,
    )
}

@Composable
private fun TrainGroupSection(
    plans: List<TrainPlan>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        plans.forEachIndexed { index, plan ->
            MuscleChip(
                label = stringResource(plan.labelRes),
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
                modifier = Modifier.testTag("train_group_${stringResource(plan.labelRes).lowercase()}"),
            )
        }
    }
}

@Composable
private fun TrainPlanHeroItem(
    plan: TrainPlan,
    modifier: Modifier,
) {
    AnimatedContent(
        targetState = plan,
        transitionSpec = {
            (
                fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                    slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 12 }
            ) togetherWith
                (
                    fadeOut(tween(160, easing = FastOutSlowInEasing)) +
                        slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { -it / 12 }
                )
        },
        label = "trainPlan",
    ) { targetPlan ->
        TrainHeroSection(plan = targetPlan, modifier = modifier)
    }
}

@Composable
private fun TrainHeroSection(
    plan: TrainPlan,
    modifier: Modifier,
) {
    val colors = LocalEqColors.current
    HeroImageCard(
        title = stringResource(plan.titleRes),
        subtitle = pluralStringResource(R.plurals.train_plan_meta, plan.exercises.size, plan.exercises.size),
        metricText = stringResource(plan.labelRes),
        progressText = stringResource(R.string.today_plan_progress),
        accent = colors.accent,
        modifier = modifier.testTag("train_plan_card"),
    )
}

@Composable
private fun TrainExercisesHeader(
    count: Int,
    modifier: Modifier,
) {
    val colors = LocalEqColors.current
    Row(
        modifier = modifier.fillMaxWidth().padding(top = EqSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.train_exercises_title),
            style = MaterialTheme.typography.titleLarge,
            color = colors.ink,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = pluralStringResource(R.plurals.train_exercises_count, count, count),
            style = MaterialTheme.typography.labelMedium,
            color = colors.secondaryText,
        )
    }
}

@Composable
private fun ExerciseCard(
    index: Int,
    sample: ExerciseSample,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier = modifier
            .eqPanelSurface(shape = shape)
            .clip(shape)
            .padding(horizontal = EqSpacing.m, vertical = EqSpacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(colors.accentContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = index.toString(),
                style = MaterialTheme.typography.labelLarge
                    .tabular()
                    .copy(fontWeight = FontWeight.Bold),
                color = colors.onAccentContainer,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(sample.nameRes),
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink,
            )
            Text(
                text = stringResource(R.string.train_sets_reps, sample.sets, sample.reps),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
        }
        EqIcon(icon = EqIcons.Train, contentDescription = null, tint = colors.secondaryText, size = 18.dp)
    }
}
