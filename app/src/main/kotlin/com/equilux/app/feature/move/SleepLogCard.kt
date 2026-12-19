package com.equilux.app.feature.move

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.design.components.EqBottomSheet
import com.equilux.core.design.components.EqIcon
import com.equilux.core.design.components.EstimateBadge
import com.equilux.core.design.components.PrimaryPillButton
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.ids.Ids
import com.equilux.core.domain.sleep.sleepScore
import com.equilux.core.domain.wellness.SleepEntry
import com.equilux.core.domain.wellness.WellnessSnapshot
import com.equilux.core.domain.wellness.sleepMinutes
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun SleepLogCard(
    wellness: WellnessSnapshot,
    onUpdateWellness: (((WellnessSnapshot) -> WellnessSnapshot) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val today = LocalDate.now().toString()
    val latest = wellness.sleep.lastOrNull { it.localDate == today } ?: wellness.sleep.lastOrNull()
    var sheetOpen by rememberSaveable { mutableStateOf(false) }
    SleepLogCardBody(
        latest = latest,
        enabled = onUpdateWellness != null,
        onLog = { sheetOpen = true },
        modifier = modifier,
    )
    if (sheetOpen && onUpdateWellness != null) {
        SleepLogSheet(
            initialBedtime = latest?.bedtimeMinutes ?: (23 * 60),
            initialWake = latest?.wakeMinutes ?: (7 * 60),
            onDismiss = { sheetOpen = false },
            onSave = { bedtimeMinutes, wakeMinutes ->
                val entry = SleepEntry(
                    id = Ids.newId(),
                    localDate = today,
                    bedtimeMinutes = bedtimeMinutes,
                    wakeMinutes = wakeMinutes,
                    source = "manual",
                )
                onUpdateWellness.invoke { snapshot ->
                    snapshot.copy(sleep = snapshot.sleep.filterNot { it.localDate == today } + entry)
                }
                sheetOpen = false
            },
        )
    }
}

@Composable
private fun SleepLogCardBody(
    latest: SleepEntry?,
    enabled: Boolean,
    onLog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .eqPanelSurface(shape = shape)
            .padding(EqSpacing.m)
            .testTag("sleep_log_card"),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.sleep_log_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.ink,
                modifier = Modifier.weight(1f),
            )
            EstimateBadge()
        }
        if (latest != null) {
            val minutes = sleepMinutes(latest.bedtimeMinutes, latest.wakeMinutes)
            val hours = minutes / 60.0
            val score = sleepScore(hours, 8.0, null, 0, stagesKnown = false, awakeShare = 0.05)
            Text(
                text = stringResource(
                    R.string.sleep_log_summary,
                    hours,
                    latest.bedtimeMinutes / 60,
                    latest.bedtimeMinutes % 60,
                    latest.wakeMinutes / 60,
                    latest.wakeMinutes % 60,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.ink,
            )
            Text(
                text = stringResource(R.string.sleep_log_score, score),
                style = MaterialTheme.typography.labelLarge,
                color = colors.accent,
            )
        } else {
            Text(
                text = stringResource(R.string.sleep_log_empty),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
        }
        PrimaryPillButton(
            text = stringResource(R.string.sleep_log_action),
            onClick = onLog,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().testTag("sleep_log_button"),
        )
    }
}

@Composable
private fun SleepLogSheet(
    initialBedtime: Int,
    initialWake: Int,
    onDismiss: () -> Unit,
    onSave: (Int, Int) -> Unit,
) {
    var bedtime by rememberSaveable { mutableIntStateOf(snapToQuarterHour(initialBedtime)) }
    var wake by rememberSaveable { mutableIntStateOf(snapToQuarterHour(initialWake)) }
    EqBottomSheet(
        visible = true,
        onDismiss = onDismiss,
        title = stringResource(R.string.sleep_log_title),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(EqSpacing.s)) {
            TimeStepper(
                label = stringResource(R.string.sleep_log_bedtime),
                minutes = bedtime,
                onChange = { bedtime = it },
                testTag = "sleep_bedtime_stepper",
            )
            TimeStepper(
                label = stringResource(R.string.sleep_log_wake),
                minutes = wake,
                onChange = { wake = it },
                testTag = "sleep_wake_stepper",
            )
            Text(
                text = stringResource(R.string.sleep_log_interval_hint),
                style = MaterialTheme.typography.labelSmall,
                color = LocalEqColors.current.secondaryText,
            )
            Text(
                text = stringResource(R.string.sleep_log_hours, sleepMinutes(bedtime, wake) / 60.0),
                style = MaterialTheme.typography.bodyMedium,
                color = LocalEqColors.current.secondaryText,
                modifier = Modifier.testTag("sleep_log_hours_preview"),
            )
            PrimaryPillButton(
                text = stringResource(R.string.sleep_log_save),
                onClick = { onSave(bedtime, wake) },
                modifier = Modifier.fillMaxWidth().testTag("sleep_log_save"),
            )
        }
    }
}

@Composable
private fun TimeStepper(
    label: String,
    minutes: Int,
    onChange: (Int) -> Unit,
    testTag: String,
) {
    val colors = LocalEqColors.current
    Row(
        modifier = Modifier.fillMaxWidth().testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = colors.ink)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(EqSpacing.s)) {
            StepCircle(EqIcons.Remove, { onChange((minutes - STEP_MINUTES + MINUTES_PER_DAY) % MINUTES_PER_DAY) })
            Text(
                stringResource(R.string.sleep_log_time_fmt, minutes / 60, minutes % 60),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.ink,
            )
            StepCircle(EqIcons.Add, { onChange((minutes + STEP_MINUTES) % MINUTES_PER_DAY) })
        }
    }
}

private fun snapToQuarterHour(minutes: Int): Int {
    val normalized = ((minutes % MINUTES_PER_DAY) + MINUTES_PER_DAY) % MINUTES_PER_DAY
    return (((normalized + STEP_MINUTES / 2) / STEP_MINUTES) * STEP_MINUTES) % MINUTES_PER_DAY
}

private const val STEP_MINUTES = 15
private const val MINUTES_PER_DAY = 24 * 60

@Composable
private fun StepCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    val colors = LocalEqColors.current
    androidx.compose.material3.IconButton(onClick = onClick) {
        EqIcon(icon = icon, contentDescription = null, tint = colors.accent, size = 20.dp)
    }
}
