package com.equilux.app.feature.history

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.equilux.app.R
import com.equilux.core.design.components.CalendarMonth
import com.equilux.core.design.components.DayInfo
import com.equilux.core.design.components.EqBottomSheet
import com.equilux.core.design.components.EqTopBar
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.wellness.MoodEntry
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun CalendarHistoryScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CalendarHistoryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val locale = LocalConfiguration.current.locales[0]
    val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", locale)
    val dayFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale)
    var selectedDay by rememberSaveable { mutableStateOf<Int?>(null) }
    LaunchedEffect(state.month) { selectedDay = null }
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val horizontal = Modifier.padding(horizontal = EqSpacing.page)
    val month = state.month
    val loopMonth = state.month
    val dayInfos = monthDays(month, state)
    val summary = remember(state.stepDays, state.wellness, state.month, state.stepGoal) { state.monthSummary() }
    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("calendar_history_screen"),
        contentPadding = PaddingValues(bottom = EqSpacing.section + navBottom),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.m),
    ) {
        item { EqTopBar(title = stringResource(R.string.calendar_title), onBack = onBack) }
        item {
            MonthNavRow(
                monthLabel = month.format(monthFormatter),
                canGoNext = viewModel.canGoNext(),
                onPrev = viewModel::previousMonth,
                onNext = viewModel::nextMonth,
                modifier = horizontal,
            )
        }
        item { MonthSummarySection(summary = summary, modifier = horizontal) }
        item {
            Box(
                modifier = horizontal
                    .fillMaxWidth()
                    .eqPanelSurface(
                        shape = RoundedCornerShape(28.dp),
                    ).padding(EqSpacing.m),
            ) {
                CalendarMonth(
                    title = month.format(monthFormatter),
                    days = dayInfos,
                    leadingBlanks = month.atDay(1).dayOfWeek.value - 1,
                    onDayClick = { info -> selectedDay = info.day },
                )
            }
        }
        item {
            Text(
                text = stringResource(R.string.calendar_tap_hint),
                style = MaterialTheme.typography.bodySmall,
                color = LocalEqColors.current.secondaryText,
                textAlign = TextAlign.Center,
                modifier = horizontal.fillMaxWidth(),
            )
        }
    }
    selectedDay?.let { day ->
        val date = loopMonth.atDay(day.coerceIn(1, loopMonth.lengthOfMonth()))
        val daySummary = state.daySummary(date)
        DayHistorySheet(
            summary = daySummary,
            title = date.format(dayFormatter),
            waterGoalMl = 2500,
            onDismiss = { selectedDay = null },
        )
    }
}

private fun monthDays(
    month: YearMonth,
    state: CalendarHistoryUiState,
): List<DayInfo> {
    val today = LocalDate.now()
    val stepsByDate = state.stepDays.associateBy { it.localDate }
    val workoutDates = state.wellness.workouts
        .map { it.localDate }
        .toSet()
    val sleepDates = state.wellness.sleep
        .map { it.localDate }
        .toSet()
    val goal = state.stepGoal.coerceAtLeast(1)
    return (1..month.lengthOfMonth()).map { day ->
        val date = month.atDay(day)
        val steps = stepsByDate[date.toString()]?.steps ?: 0
        DayInfo(
            day = day,
            progress = (steps.toFloat() / goal).coerceIn(0f, 1f),
            isToday = date == today,
            hasWorkout = date.toString() in workoutDates,
            hasSleep = date.toString() in sleepDates,
        )
    }
}

@Composable
private fun MonthNavRow(
    monthLabel: String,
    canGoNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        PillChip(
            text = stringResource(R.string.calendar_prev_month),
            leadingIcon = EqIcons.ChevronLeft,
            onClick = onPrev,
            modifier = Modifier.testTag("calendar_prev"),
        )
        Text(
            text = monthLabel,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            color = colors.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        PillChip(
            text = stringResource(R.string.calendar_next_month),
            onClick = if (canGoNext) onNext else null,
            modifier = Modifier.testTag("calendar_next"),
        )
    }
}

@Composable
private fun MonthSummarySection(
    summary: MonthHistorySummary,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
        Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
            HistoryStatCard(
                label = stringResource(R.string.calendar_summary_steps),
                value = formatCount(summary.totalSteps),
                caption = stringResource(R.string.calendar_summary_avg_steps, formatCount(summary.averageSteps)),
                modifier = Modifier.weight(1f),
            )
            HistoryStatCard(
                label = stringResource(R.string.calendar_summary_calories),
                value = stringResource(R.string.onboarding_kcal_value, summary.totalCaloriesKcal),
                caption = stringResource(R.string.calendar_summary_avg_calories, summary.averageCaloriesKcal),
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
            HistoryStatCard(
                label = stringResource(R.string.calendar_summary_workouts),
                value = summary.workoutCount.toString(),
                caption = stringResource(R.string.calendar_summary_sessions),
                modifier = Modifier.weight(1f),
            )
            HistoryStatCard(
                label = stringResource(R.string.calendar_summary_sleep),
                value = String.format(Locale.US, "%.1f h", summary.averageSleepHours),
                caption = stringResource(R.string.calendar_summary_avg_sleep),
                modifier = Modifier.weight(1f),
            )
            HistoryStatCard(
                label = stringResource(R.string.calendar_summary_water),
                value = String.format(Locale.US, "%.1f L", summary.averageWaterMl / 1000f),
                caption = stringResource(R.string.calendar_summary_avg_water),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun HistoryStatCard(
    label: String,
    value: String,
    caption: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    Column(
        modifier = modifier.eqPanelSurface(shape = RoundedCornerShape(20.dp)).padding(EqSpacing.s),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText, maxLines = 1)
        Text(
            value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.ink,
            maxLines = 1,
        )
        Text(caption, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText, maxLines = 1)
    }
}

@Composable
private fun DayHistorySheet(
    summary: DayHistorySummary,
    title: String,
    waterGoalMl: Int,
    onDismiss: () -> Unit,
) {
    val colors = LocalEqColors.current
    val locale = LocalConfiguration.current.locales[0]
    val stepsText = String.format(locale, "%,d", summary.steps)
    val goalText = String.format(locale, "%,d", summary.stepGoal)
    val distanceKm = (summary.distanceM.takeIf { it > 0.0 } ?: (summary.steps * 0.762)) / 1000.0
    val activeKcal = summary.activeKcal.takeIf { it > 0.0 } ?: (summary.steps * 0.04)
    EqBottomSheet(visible = true, onDismiss = onDismiss, title = title) {
        Column(verticalArrangement = Arrangement.spacedBy(EqSpacing.s)) {
            DetailSectionTitle(stringResource(R.string.move_segment_steps))
            Text(
                stringResource(R.string.calendar_step_line, stepsText, goalText, summary.stepPercent),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.ink,
            )
            Text(
                stringResource(R.string.calendar_step_subline, distanceKm, activeKcal.roundToInt()),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
            DetailSectionTitle(stringResource(R.string.fuel_calories_title))
            Text(
                stringResource(
                    R.string.calendar_nutrition_line,
                    summary.caloriesKcal,
                    summary.proteinG.roundToInt(),
                    summary.carbsG.roundToInt(),
                    summary.fatG.roundToInt(),
                    summary.fiberG.roundToInt(),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.ink,
            )
            if (summary.meals.isEmpty()) {
                EmptyDetailText(stringResource(R.string.calendar_no_meals))
            } else {
                summary.meals.forEach { meal ->
                    Text(
                        text = "${meal.title} - ${meal.kcal} kcal",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.ink,
                    )
                }
            }
            DetailSectionTitle(stringResource(R.string.fuel_water_title))
            Text(
                stringResource(R.string.calendar_water_line, summary.waterMl, waterGoalMl),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.ink,
            )
            DetailSectionTitle(stringResource(R.string.move_segment_sleep))
            val sleep = summary.sleep
            if (sleep == null) {
                EmptyDetailText(stringResource(R.string.move_sleep_empty))
            } else {
                val hours = summary.sleepMinutes / 60.0
                val bedtime = String.format(locale, "%02d:%02d", sleep.bedtimeMinutes / 60, sleep.bedtimeMinutes % 60)
                val wake = String.format(locale, "%02d:%02d", sleep.wakeMinutes / 60, sleep.wakeMinutes % 60)
                Text(
                    text = stringResource(R.string.calendar_sleep_line, hours, bedtime, wake, summary.sleepScore ?: 0),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.ink,
                )
                if (sleep.deepMinutes + sleep.remMinutes > 0) {
                    Text(
                        stringResource(R.string.calendar_sleep_stages, sleep.deepMinutes, sleep.remMinutes),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                    )
                }
            }
            DetailSectionTitle(stringResource(R.string.train_title))
            if (summary.workouts.isEmpty()) {
                EmptyDetailText(stringResource(R.string.calendar_no_workouts))
            } else {
                summary.workouts.forEach { workout ->
                    Text(
                        text = stringResource(
                            R.string.calendar_workout_line,
                            workout.name,
                            workout.durationMinutes,
                            workout.intensity,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.ink,
                    )
                    if (workout.muscleGroups.isNotEmpty()) {
                        Text(
                            workout.muscleGroups.joinToString(", "),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText,
                        )
                    }
                }
            }
            summary.mood?.let { mood ->
                DetailSectionTitle(stringResource(R.string.mood_title))
                Text(moodLabel(mood), style = MaterialTheme.typography.bodyMedium, color = colors.ink)
            }
            Spacer(Modifier.height(EqSpacing.xs))
        }
    }
}

@Composable
private fun DetailSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        color = LocalEqColors.current.ink,
    )
}

@Composable
private fun EmptyDetailText(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = LocalEqColors.current.secondaryText)
}

private fun moodLabel(mood: MoodEntry): String =
    when (mood.mood) {
        1 -> "Low"
        2 -> "Okay"
        3 -> "Good"
        else -> "Great"
    }

private fun formatCount(value: Int): String = String.format(Locale.US, "%,d", value)
