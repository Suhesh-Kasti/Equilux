package com.equilux.app.feature.today

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.theme.tabular
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

private const val METRIC_STEPS = "STEPS"
private const val METRIC_CALORIES = "CALORIES"
private const val METRIC_SLEEP = "SLEEP"
private const val METRIC_WORKOUT = "WORKOUT"

@Composable
fun TodayWeekInfographic(
    state: TodayUiState,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    var metric by rememberSaveable { mutableStateOf(METRIC_STEPS) }
    var selectedDate by rememberSaveable {
        mutableStateOf(
            state.weekMetrics
                .lastOrNull()
                ?.localDate
                .orEmpty(),
        )
    }
    val days = state.weekMetrics
    val values = days.map { day -> metricValue(day, metric) }
    val peak = max(1f, values.maxOrNull() ?: 1f)
    val barColor = when (metric) {
        METRIC_CALORIES -> colors.data.carbs.deep
        METRIC_SLEEP -> colors.data.sleep.deep
        METRIC_WORKOUT -> colors.data.protein.deep
        else -> colors.accent
    }
    val selected = days.lastOrNull { it.localDate == selectedDate } ?: days.lastOrNull()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .eqPanelSurface(shape = RoundedCornerShape(28.dp))
            .padding(EqSpacing.m)
            .testTag("today_week_infographic"),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Text(
            text = stringResource(R.string.today_week_infographic_title),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.ink,
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
        ) {
            listOf(
                METRIC_STEPS to R.string.today_week_steps,
                METRIC_CALORIES to R.string.today_week_calories,
                METRIC_SLEEP to R.string.today_week_sleep,
                METRIC_WORKOUT to R.string.today_week_workout,
            ).forEach { (key, label) ->
                PillChip(
                    text = stringResource(label),
                    selected = metric == key,
                    onClick = { metric = key },
                    modifier = Modifier.testTag("today_week_metric_${key.lowercase()}"),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().height(132.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            days.forEachIndexed { index, day ->
                val value = values.getOrElse(index) { 0f }
                val fraction = (value / peak).coerceIn(0.04f, 1f)
                val isSelected = day.localDate == selected?.localDate
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clickable { selectedDate = day.localDate }
                        .testTag("today_week_day_${day.localDate}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 3.dp)
                            .height((92 * fraction).dp)
                            .clip(
                                RoundedCornerShape(
                                    topStart = 10.dp,
                                    topEnd = 10.dp,
                                    bottomStart = 4.dp,
                                    bottomEnd = 4.dp,
                                ),
                            ).background(
                                Brush.verticalGradient(
                                    listOf(
                                        barColor.copy(alpha = if (isSelected) 0.95f else 0.65f),
                                        barColor.copy(alpha = if (isSelected) 0.75f else 0.42f),
                                    ),
                                ),
                            ),
                    )
                    Text(
                        text = day.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        ),
                        color = if (isSelected) barColor else colors.secondaryText,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
        selected?.let { day ->
            Text(
                text = stringResource(
                    R.string.today_week_selected_detail,
                    day.label,
                    day.steps,
                    day.caloriesKcal,
                    day.sleepMinutes / 60,
                    day.sleepMinutes % 60,
                    day.workoutMinutes,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.ink,
                modifier = Modifier.testTag("today_week_selected_detail"),
            )
        }
    }
}

private fun metricValue(
    day: TodayDayMetrics,
    metric: String,
): Float =
    when (metric) {
        METRIC_CALORIES -> day.caloriesKcal.toFloat()
        METRIC_SLEEP -> day.sleepMinutes.toFloat()
        METRIC_WORKOUT -> day.workoutMinutes.toFloat()
        else -> day.steps.toFloat()
    }

@Suppress("unused")
private fun formatMetric(value: Float): String = String.format(Locale.US, "%.0f", value)
