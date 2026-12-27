@file:Suppress("LongMethod")

package com.equilux.app.feature.today

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import kotlin.math.max

private data class Series(
    val labelRes: Int,
    val color: Color,
    val values: List<Float>,
)

@Composable
fun TodayWeekInfographic(
    state: TodayUiState,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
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
    val series = listOf(
        Series(
            R.string.today_week_steps,
            colors.accent,
            days.map { it.steps.toFloat() },
        ),
        Series(
            R.string.today_week_calories,
            Color(0xFFFF8A65),
            days.map { it.caloriesKcal.toFloat() },
        ),
        Series(
            R.string.today_week_sleep,
            Color(0xFF9B8CFF),
            days.map { it.sleepMinutes.toFloat() },
        ),
        Series(
            R.string.today_week_workout,
            Color(0xFF34D399),
            days.map { it.workoutMinutes.toFloat() },
        ),
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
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
            horizontalArrangement = Arrangement.spacedBy(EqSpacing.m),
        ) {
            series.forEach { item ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(Modifier.clip(CircleShape).background(item.color).padding(4.dp))
                    Text(
                        text = stringResource(item.labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondaryText,
                        maxLines = 1,
                    )
                }
            }
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(182.dp)
                .clip(RoundedCornerShape(18.dp))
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
            val n = days.size
            if (n == 0) return@Canvas
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF151329), Color(0xFF1D1738), Color(0xFF12111F)),
                ),
            )
            val topPad = 20.dp.toPx()
            val bottomPad = 12.dp.toPx()
            val sidePad = 8.dp.toPx()
            val chartHeight = size.height - topPad - bottomPad
            val baseline = size.height - bottomPad
            val chartWidth = size.width - sidePad * 2

            fun x(index: Int): Float = if (n == 1) size.width / 2f else sidePad + chartWidth * index / (n - 1)
            if (selectedIndex in days.indices) {
                val gx = x(selectedIndex)
                drawLine(
                    color = Color.White.copy(alpha = 0.16f),
                    start = Offset(gx, topPad * 0.6f),
                    end = Offset(gx, baseline),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            series.forEach { item ->
                val peak = max(1f, item.values.maxOrNull() ?: 1f)
                val points = item.values.mapIndexed { index, value ->
                    Offset(x(index), baseline - chartHeight * (value / peak).coerceIn(0f, 1f))
                }
                if (points.isEmpty()) return@forEach
                val line = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 0 until points.size - 1) {
                        val p0 = points[i]
                        val p1 = points[i + 1]
                        val midX = (p0.x + p1.x) / 2f
                        cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                    }
                }
                val fill = Path().apply {
                    addPath(line)
                    lineTo(points.last().x, baseline)
                    lineTo(points.first().x, baseline)
                    close()
                }
                drawPath(
                    path = fill,
                    brush = Brush.verticalGradient(
                        colors = listOf(item.color.copy(alpha = 0.26f), item.color.copy(alpha = 0.03f)),
                        startY = topPad,
                        endY = baseline,
                    ),
                )
                drawPath(
                    path = line,
                    color = item.color,
                    style = Stroke(width = 2.6.dp.toPx()),
                )
                points.forEachIndexed { index, p ->
                    val active = index == selectedIndex
                    drawCircle(color = Color.White, radius = if (active) 4.6.dp.toPx() else 2.2.dp.toPx(), center = p)
                    drawCircle(
                        color = item.color,
                        radius = if (active) 4.6.dp.toPx() else 2.2.dp.toPx(),
                        center = p,
                        style = Stroke(width = 1.6.dp.toPx()),
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            days.forEachIndexed { index, day ->
                val active = index == selectedIndex
                Text(
                    text = day.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    ),
                    color = if (active) colors.ink else colors.secondaryText,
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
