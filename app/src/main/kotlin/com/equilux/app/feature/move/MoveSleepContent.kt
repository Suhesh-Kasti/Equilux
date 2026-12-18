package com.equilux.app.feature.move

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.design.components.EstimateBadge
import com.equilux.core.design.components.RingGauge
import com.equilux.core.design.scene.MoonStarsScene
import com.equilux.core.design.scene.rememberLayerSceneState
import com.equilux.core.design.theme.tabular
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.domain.sleep.sleepScore
import com.equilux.core.domain.wellness.SleepEntry
import com.equilux.core.domain.wellness.WellnessSnapshot
import com.equilux.core.domain.wellness.bedtimeStdDevMinutes
import com.equilux.core.domain.wellness.sleepMinutes
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun MoveSleepContent(
    wellness: WellnessSnapshot,
    modifier: Modifier = Modifier,
) {
    val night = rememberSleepPalette()
    val today = LocalDate.now()
    val byDate = wellness.sleep.associateBy { it.localDate }
    val latest = byDate[today.toString()] ?: wellness.sleep.maxByOrNull { it.localDate }
    val goal = wellness.sleepGoalHours.coerceAtLeast(1f)
    val minutes = latest?.let { sleepMinutes(it.bedtimeMinutes, it.wakeMinutes) } ?: 0
    val hours = minutes / 60f
    val weekSleep = (0..6).mapNotNull { byDate[today.minusDays(it.toLong()).toString()] }
    val consistency = bedtimeStdDevMinutes(weekSleep)
    val score = if (latest != null) {
        sleepScore(
            totalHours = hours.toDouble(),
            goalHours = goal.toDouble(),
            bedtimeStdDevMinutes = consistency,
            nightsWithBedtimes = weekSleep.size,
            stagesKnown = latest.deepMinutes + latest.remMinutes > 0,
            awakeShare = 0.05,
        )
    } else {
        0
    }
    val shape = RoundedCornerShape(32.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(
                shape,
            ).background(Brush.linearGradient(listOf(night.top, night.mid, night.bottom))),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                Color.White.copy(alpha = 0.06f),
                radius = size.minDimension * 0.55f,
                center = Offset(size.width * 0.85f, size.height * 0.12f),
            )
        }
        Column(Modifier.fillMaxWidth().padding(EqSpacing.m), verticalArrangement = Arrangement.spacedBy(EqSpacing.m)) {
            SleepHeader()
            Box(Modifier.fillMaxWidth().height(232.dp), contentAlignment = Alignment.Center) {
                RingGauge(
                    progress = if (goal > 0) (hours / goal).coerceIn(0f, 1f) else 0f,
                    size = 200.dp,
                    stroke = 15.dp,
                    color = night.accent,
                    trackColor = Color.White.copy(alpha = 0.10f),
                    content = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (latest !=
                                    null
                                ) {
                                    stringResource(R.string.move_sleep_summary_fmt, hours)
                                } else {
                                    stringResource(R.string.today_sleep_none)
                                },
                                style = MaterialTheme.typography.headlineMedium.tabular().copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = Color.White,
                            )
                            if (latest != null) {
                                Text(
                                    text = "${latest.bedtimeMinutes / 60}:${"%02d".format(
                                        Locale.US,
                                        latest.bedtimeMinutes % 60,
                                    )} - ${latest.wakeMinutes / 60}:${"%02d".format(
                                        Locale.US,
                                        latest.wakeMinutes % 60,
                                    )}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.68f),
                                )
                                Text(
                                    text = stringResource(R.string.sleep_log_score, score),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = night.soft,
                                )
                            }
                        }
                    },
                )
            }
            if (latest == null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(EqSpacing.s),
                ) {
                    MoonStarsScene(state = rememberLayerSceneState(), modifier = Modifier.size(58.dp))
                    Text(
                        text = stringResource(R.string.move_sleep_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                    )
                }
            }
            SleepWeekRow(night, byDate, goal, today)
            SleepOverviewRow(byDate, goal)
        }
    }
}

@Composable
private fun SleepHeader() {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                stringResource(R.string.move_segment_sleep),
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
            )
            Text(
                stringResource(R.string.move_sleep_title),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.58f),
            )
        }
        Box(
            modifier = Modifier
                .clip(
                    RoundedCornerShape(50),
                ).background(
                    Color.White.copy(alpha = 0.10f),
                ).border(
                    1.dp,
                    Color.White.copy(alpha = 0.14f),
                    RoundedCornerShape(50),
                ).padding(horizontal = EqSpacing.s, vertical = 5.dp),
        ) { EstimateBadge() }
    }
}

@Composable
private fun SleepWeekRow(
    night: SleepPalette,
    byDate: Map<String, SleepEntry>,
    goal: Float,
    today: LocalDate,
) {
    val formatter = DateTimeFormatter.ofPattern("EEEEE", LocalConfiguration.current.locales[0])
    Column(verticalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
        Text(
            stringResource(R.string.move_sleep_week_title),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.72f),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            for (offset in 6 downTo 0) {
                val date = today.minusDays(offset.toLong())
                val entry = byDate[date.toString()]
                val hours = entry?.let { sleepMinutes(it.bedtimeMinutes, it.wakeMinutes) / 60f } ?: 0f
                val fraction = if (goal > 0) (hours / goal).coerceIn(0f, 1f) else 0f
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier.size(30.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.10f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size((10 + 18 * fraction).dp)
                                .clip(CircleShape)
                                .background(if (entry != null) night.accent else Color.White.copy(alpha = 0.12f)),
                        )
                    }
                    Text(
                        date.format(formatter),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.66f),
                    )
                }
            }
        }
    }
}

@Composable
private fun SleepOverviewRow(
    byDate: Map<String, SleepEntry>,
    goal: Float,
) {
    val week = (0..6).mapNotNull { byDate[LocalDate.now().minusDays(it.toLong()).toString()] }
    val avg = if (week.isEmpty()) {
        0f
    } else {
        week.sumOf { sleepMinutes(it.bedtimeMinutes, it.wakeMinutes) } / week.size /
            60f
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
        SleepOverviewCard(
            stringResource(R.string.move_sleep_week_avg),
            stringResource(R.string.move_sleep_week_avg_fmt, avg),
            Modifier.weight(1f),
        )
        SleepOverviewCard(
            stringResource(R.string.move_sleep_goal),
            stringResource(R.string.move_sleep_goal_fmt, goal),
            Modifier.weight(1f),
        )
    }
}

@Composable
private fun SleepOverviewCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(
                RoundedCornerShape(20.dp),
            ).background(Color.White.copy(alpha = 0.08f))
            .padding(EqSpacing.s),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f))
        Text(
            value,
            style = MaterialTheme.typography.titleMedium
                .tabular()
                .copy(fontWeight = FontWeight.Bold),
            color = Color.White,
        )
    }
}
