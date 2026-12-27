@file:Suppress("LongMethod")

package com.equilux.app.feature.today

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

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
    val selectedIndex = days.indexOfLast { it.localDate == selectedDate }.coerceAtLeast(days.lastIndex)
    val selected = days.getOrNull(selectedIndex)
    val values = days.map { day -> metricValue(day, metric) }
    val peak = max(1f, values.maxOrNull() ?: 1f)
    val lineColor =
        metricColor(metric, colors.accent, colors.data.carbs.deep, colors.data.sleep.deep, colors.data.protein.deep)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .eqPanelSurface(shape = RoundedCornerShape(28.dp))
            .padding(EqSpacing.m)
            .testTag("today_week_infographic"),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.today_week_infographic_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.ink,
                modifier = Modifier.weight(1f),
            )
            selected?.let { day ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(lineColor.copy(alpha = 0.18f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "${day.label} · ${metricValueText(day, metric)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = lineColor,
                    )
                }
            }
        }
        MetricTabs(selected = metric, onSelect = { metric = it })
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp)
                .testTag("today_week_chart")
                .pointerInput(days) {
                    detectTapGestures { tap ->
                        if (days.isNotEmpty()) {
                            val index = ((tap.x / size.width) * days.size).toInt().coerceIn(0, days.lastIndex)
                            selectedDate = days[index].localDate
                        }
                    }
                },
        ) {
            val n = values.size
            if (n == 0) return@Canvas
            val topPad = 18.dp.toPx()
            val bottomPad = 12.dp.toPx()
            val sidePad = 10.dp.toPx()
            val chartWidth = size.width - sidePad * 2
            val chartHeight = size.height - topPad - bottomPad
            val baseline = size.height - bottomPad

            fun point(index: Int): Offset {
                val x = if (n == 1) size.width / 2f else sidePad + chartWidth * index / (n - 1)
                val fraction = (values[index] / peak).coerceIn(0f, 1f)
                return Offset(x, baseline - chartHeight * fraction)
            }
            val pts = (0 until n).map(::point)
            val linePath = Path().apply {
                moveTo(pts.first().x, pts.first().y)
                for (i in 0 until n - 1) {
                    val p0 = pts[i]
                    val p1 = pts[i + 1]
                    val midX = (p0.x + p1.x) / 2f
                    cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                }
            }
            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(pts.last().x, baseline)
                lineTo(pts.first().x, baseline)
                close()
            }
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(lineColor.copy(alpha = 0.10f), Color.Transparent),
                    startY = 0f,
                    endY = size.height,
                ),
            )
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        lineColor.copy(alpha = 0.72f),
                        lineColor.copy(alpha = 0.28f),
                        lineColor.copy(alpha = 0.03f),
                    ),
                    startY = topPad,
                    endY = baseline,
                ),
            )
            drawPath(
                path = linePath,
                brush = Brush.horizontalGradient(
                    listOf(lineColor.copy(alpha = 0.55f), lineColor, Color.White.copy(alpha = 0.85f)),
                ),
                style = Stroke(width = 3.5.dp.toPx()),
            )
            pts.forEachIndexed { index, p ->
                val isSelected = index == selectedIndex
                if (isSelected) {
                    drawLine(
                        color = lineColor.copy(alpha = 0.35f),
                        start = Offset(p.x, topPad * 0.5f),
                        end = Offset(p.x, baseline),
                        strokeWidth = 1.dp.toPx(),
                    )
                    drawCircle(color = lineColor.copy(alpha = 0.25f), radius = 10.dp.toPx(), center = p)
                }
                drawCircle(color = Color.White, radius = if (isSelected) 5.5.dp.toPx() else 3.5.dp.toPx(), center = p)
                drawCircle(
                    color = lineColor,
                    radius = if (isSelected) 4.dp.toPx() else 2.dp.toPx(),
                    center = p,
                    style = Stroke(width = 1.8.dp.toPx()),
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            days.forEachIndexed { index, day ->
                val isSelected = index == selectedIndex
                Text(
                    text = day.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    ),
                    color = if (isSelected) lineColor else colors.secondaryText,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { selectedDate = day.localDate }
                        .padding(vertical = 2.dp)
                        .testTag("today_week_day_${day.localDate}"),
                )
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
                color = colors.secondaryText,
                modifier = Modifier.testTag("today_week_selected_detail"),
            )
        }
    }
}

@Composable
private fun MetricTabs(
    selected: String,
    onSelect: (String) -> Unit,
) {
    val colors = LocalEqColors.current
    val options = listOf(
        METRIC_STEPS to R.string.today_week_steps,
        METRIC_CALORIES to R.string.today_week_calories,
        METRIC_SLEEP to R.string.today_week_sleep,
        METRIC_WORKOUT to R.string.today_week_workout,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(colors.chip)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEach { (key, label) ->
            val active = selected == key
            val tint =
                metricColor(
                    key,
                    colors.accent,
                    colors.data.carbs.deep,
                    colors.data.sleep.deep,
                    colors.data.protein.deep,
                )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(if (active) tint.copy(alpha = 0.22f) else Color.Transparent)
                    .clickable { onSelect(key) }
                    .padding(vertical = 7.dp)
                    .testTag("today_week_metric_${key.lowercase()}"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(label),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (active) tint else colors.secondaryText,
                    maxLines = 1,
                )
            }
        }
    }
}

private fun metricColor(
    metric: String,
    steps: Color,
    calories: Color,
    sleep: Color,
    workout: Color,
): Color =
    when (metric) {
        METRIC_CALORIES -> calories
        METRIC_SLEEP -> sleep
        METRIC_WORKOUT -> workout
        else -> steps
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

private fun metricValueText(
    day: TodayDayMetrics,
    metric: String,
): String =
    when (metric) {
        METRIC_CALORIES -> "${day.caloriesKcal} kcal"
        METRIC_SLEEP -> "${day.sleepMinutes / 60}h ${day.sleepMinutes % 60}m"
        METRIC_WORKOUT -> "${day.workoutMinutes} min"
        else -> String.format(Locale.US, "%,d steps", day.steps)
    }

@Suppress("unused")
private fun formatMetric(value: Float): String = String.format(Locale.US, "%.0f", value)
