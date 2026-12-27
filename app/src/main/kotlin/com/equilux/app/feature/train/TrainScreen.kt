package com.equilux.app.feature.train

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.design.components.DayInfo
import com.equilux.core.design.components.EqTopBar
import com.equilux.core.design.components.WeekStrip
import com.equilux.core.design.components.WeekStripLegend
import com.equilux.core.design.tokens.EqSizes
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.data.StepDay
import com.equilux.core.domain.data.UserProfile
import com.equilux.core.domain.wellness.WellnessSnapshot
import java.time.LocalDate

@Composable
fun TrainScreen(
    modifier: Modifier = Modifier,
    wellness: WellnessSnapshot = WellnessSnapshot(),
    onUpdateWellness: (((WellnessSnapshot) -> WellnessSnapshot) -> Unit)? = null,
    weekSteps: List<StepDay> = emptyList(),
    profile: UserProfile? = null,
) {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var selectedDay by rememberSaveable { mutableIntStateOf(LocalDate.now().dayOfMonth) }
    val horizontal = Modifier.padding(horizontal = EqSpacing.page)
    val days = trainDayInfos(weekSteps, wellness)
    val todayWeekday = LocalDate.now().dayOfWeek.value
    val todayPlan = wellness.plans.firstOrNull { it.weekday == todayWeekday && !it.restDay }?.name
    val workoutTitle = todayPlan ?: stringResource(R.string.train_workout_default)
    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("train_screen"),
        contentPadding = PaddingValues(bottom = EqSizes.bottomBarClearance + navBottom),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.m),
    ) {
        item { EqTopBar(title = stringResource(R.string.train_title)) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
                WeekStrip(
                    days = days,
                    selectedDay = selectedDay,
                    onSelect = { selectedDay = it },
                    modifier = horizontal,
                )
                WeekStripLegend(modifier = horizontal.padding(start = 2.dp))
            }
        }
        item {
            TrainWorkoutItem(
                wellness = wellness,
                planTitle = workoutTitle,
                onUpdateWellness = onUpdateWellness,
                modifier = horizontal,
            )
        }
        item { ExercisePlanTodayCard(wellness = wellness, modifier = horizontal) }
        item {
            WorkoutCoachCard(
                wellness = wellness,
                onUpdateWellness = onUpdateWellness,
                profile = profile,
                modifier = horizontal,
            )
        }
        item {
            Text(
                text = stringResource(R.string.train_plan_settings_hint),
                style = MaterialTheme.typography.bodySmall,
                color = LocalEqColors.current.secondaryText,
                modifier = horizontal,
            )
        }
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
    return (6 downTo 0).map { offset ->
        val date = today.minusDays(offset.toLong())
        val steps = byDate[date.toString()]?.steps ?: 0
        DayInfo(
            day = date.dayOfMonth,
            progress = (steps.toFloat() / 8000).coerceIn(0f, 1f),
            isToday = offset == 0,
            hasWorkout = date.toString() in workoutDates,
            hasSleep = date.toString() in sleepDates,
        )
    }
}
