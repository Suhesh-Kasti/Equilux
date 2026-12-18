package com.equilux.app.feature.move

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.design.components.EqIcon
import com.equilux.core.design.components.WeeklyBarChart
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.surface.LocalEffectiveSurfaceStyle
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.theme.EqSurfaceStyle
import com.equilux.core.design.theme.tabular
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.data.StepDay
import com.equilux.core.domain.wellness.WellnessSnapshot
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun MoveStepsContent(
    modifier: Modifier = Modifier,
    stepGoal: Int = 8000,
    todaySteps: Int = 0,
    weekSteps: List<StepDay> = emptyList(),
    monthSteps: List<StepDay> = emptyList(),
    wellness: WellnessSnapshot = WellnessSnapshot(),
    onOpenCalendar: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.m),
    ) {
        StepsSummaryRow(todaySteps, stepGoal)
        StepsChartCard(stepGoal, weekSteps)
        StepsTodayPanel(stepGoal, todaySteps, Modifier.testTag("move_steps_card"))
        HourlyStepsCard(todaySteps)
        StepsMonthDeckCard(stepGoal, monthSteps, wellness, onOpenCalendar)
    }
}

private fun formatCount(value: Int): String = String.format(Locale.US, "%,d", value)

private fun goalPercent(
    todaySteps: Int,
    stepGoal: Int,
): Int = if (stepGoal > 0) ((todaySteps * 100f) / stepGoal).roundToInt().coerceAtLeast(0) else 0

@Composable
private fun StepsSummaryRow(
    todaySteps: Int,
    stepGoal: Int,
) {
    val colors = LocalEqColors.current
    val toGoal = (stepGoal - todaySteps).coerceAtLeast(0)
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        StepsStatCard(
            formatCount(toGoal),
            stringResource(R.string.move_steps_to_goal_label),
            EqIcons.StepsRun,
            colors.accent,
            colors.accentContainer,
            Modifier.weight(1f).fillMaxHeight(),
        )
        StepsStatCard(
            "${goalPercent(todaySteps, stepGoal)}%",
            stringResource(R.string.move_steps_goal_percent_label),
            EqIcons.Fire,
            colors.accent,
            colors.accentContainer,
            Modifier.weight(1f).fillMaxHeight(),
        )
    }
}

@Composable
private fun StepsStatCard(
    value: String,
    label: String,
    icon: ImageVector,
    iconTint: Color,
    iconFill: Color,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    Row(
        modifier = modifier
            .eqPanelSurface(
                shape = RoundedCornerShape(24.dp),
            ).padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Box(Modifier.size(38.dp).clip(CircleShape).background(iconFill), contentAlignment = Alignment.Center) {
            EqIcon(icon = icon, contentDescription = null, tint = iconTint, size = 20.dp)
        }
        Column {
            Text(
                value,
                style = MaterialTheme.typography.titleLarge
                    .tabular()
                    .copy(fontWeight = FontWeight.Bold),
                color = colors.ink,
                maxLines = 1,
            )
            Text(label, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText, maxLines = 1)
        }
    }
}

@Composable
private fun StepsChartCard(
    stepGoal: Int,
    weekSteps: List<StepDay>,
) {
    val colors = LocalEqColors.current
    val today = LocalDate.now()
    val byDate = weekSteps.associateBy { it.localDate }
    val formatter = DateTimeFormatter.ofPattern("EEE", LocalConfiguration.current.locales[0])
    val days = (6 downTo 0).map { today.minusDays(it.toLong()) }
    val labels = days.map { it.format(formatter) }
    val values = days.map { date -> (byDate[date.toString()]?.steps ?: 0).toFloat() }
    val average = if (values.isEmpty()) 0 else (values.sum() / values.size).roundToInt()
    Column(
        modifier = Modifier.fillMaxWidth().eqPanelSurface(shape = RoundedCornerShape(28.dp)).padding(EqSpacing.m),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.move_week_title),
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink,
                modifier = Modifier.weight(1f),
            )
            Text(
                stringResource(R.string.move_steps_avg_fmt, formatCount(average)),
                style = MaterialTheme.typography.labelSmall,
                color = colors.secondaryText,
            )
        }
        Spacer(Modifier.height(EqSpacing.s))
        WeeklyBarChart(
            values = values,
            labels = labels,
            color = colors.accent,
            goal = stepGoal.toFloat(),
            highlightedIndex = 6,
            chartHeight = 164.dp,
        )
        Spacer(Modifier.height(EqSpacing.xs))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(colors.accent))
            Text(
                stringResource(R.string.move_steps_goal_legend_fmt, formatCount(stepGoal)),
                style = MaterialTheme.typography.labelSmall,
                color = colors.secondaryText,
            )
        }
        if (values.all { it == 0f }) {
            Text(
                stringResource(R.string.move_no_week_data),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
                modifier = Modifier.padding(top = EqSpacing.xs),
            )
        }
    }
}

@Composable
private fun StepsTodayPanel(
    stepGoal: Int,
    todaySteps: Int,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val style = LocalEffectiveSurfaceStyle.current
    val shape = RoundedCornerShape(32.dp)
    val cardAccent = if (colors.isDark) {
        lerp(
            colors.accent,
            Color(0xFF0E1311),
            0.62f,
        )
    } else {
        lerp(colors.accent, Color.Black, 0.12f)
    }
    val glass = style != EqSurfaceStyle.MATERIAL
    Box(
        modifier = modifier.fillMaxWidth().clip(shape).then(
            if (glass) {
                Modifier.eqPanelSurface(shape = shape, glass = true, tint = cardAccent)
            } else {
                Modifier.background(
                    Brush.linearGradient(
                        listOf(lerp(cardAccent, Color.White, 0.16f), cardAccent, lerp(cardAccent, Color.Black, 0.18f)),
                    ),
                    shape,
                )
            },
        ),
    ) {
        if (glass) {
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(listOf(cardAccent.copy(alpha = 0.34f), cardAccent.copy(alpha = 0.52f))),
                ),
            )
        }
        Column(Modifier.fillMaxWidth().padding(EqSpacing.m), verticalArrangement = Arrangement.spacedBy(EqSpacing.s)) {
            Text(
                stringResource(R.string.today_today_label),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
            )
            Text(
                stringResource(R.string.move_steps_title),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f),
            )
            Text(
                formatCount(todaySteps),
                style = MaterialTheme.typography.displayMedium
                    .tabular()
                    .copy(fontWeight = FontWeight.Bold),
                color = Color.White,
            )
            Text(
                stringResource(
                    R.string.move_steps_today_subtitle_fmt,
                    goalPercent(todaySteps, stepGoal),
                    formatCount(stepGoal),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.78f),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(
                        RoundedCornerShape(20.dp),
                    ).background(Color.White.copy(alpha = 0.14f))
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                TodayStat(
                    String.format(Locale.US, "%.1f km", todaySteps * 0.762 / 1000.0),
                    stringResource(R.string.move_steps_distance_label),
                    Modifier.weight(1f),
                )
                TodayStat(
                    stringResource(R.string.onboarding_kcal_value, (todaySteps * 0.04).roundToInt()),
                    stringResource(R.string.move_steps_energy_label),
                    Modifier.weight(1f),
                )
                TodayStat(
                    "${goalPercent(todaySteps, stepGoal)}%",
                    stringResource(R.string.move_steps_goal_percent_label),
                    Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun TodayStat(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            style = MaterialTheme.typography.titleMedium
                .tabular()
                .copy(fontWeight = FontWeight.Bold),
            color = Color.White,
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f), maxLines = 1)
    }
}
