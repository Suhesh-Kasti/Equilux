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
            onDismiss = { sheetOpen = false },
            onSave = { bedtimeHour, wakeHour ->
                val entry = SleepEntry(
                    id = Ids.newId(),
                    localDate = today,
                    bedtimeMinutes = bedtimeHour * 60,
                    wakeMinutes = wakeHour * 60,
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
    onDismiss: () -> Unit,
    onSave: (Int, Int) -> Unit,
) {
    var bedtime by rememberSaveable { mutableIntStateOf(23) }
    var wake by rememberSaveable { mutableIntStateOf(7) }
    EqBottomSheet(
        visible = true,
        onDismiss = onDismiss,
        title = stringResource(R.string.sleep_log_title),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(EqSpacing.s)) {
            HourStepper(label = stringResource(R.string.sleep_log_bedtime), hour = bedtime, onChange = { bedtime = it })
            HourStepper(label = stringResource(R.string.sleep_log_wake), hour = wake, onChange = { wake = it })
            Text(
                text = stringResource(R.string.sleep_log_hours, sleepMinutes(bedtime * 60, wake * 60) / 60.0),
                style = MaterialTheme.typography.bodyMedium,
                color = LocalEqColors.current.secondaryText,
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
private fun HourStepper(
    label: String,
    hour: Int,
    onChange: (Int) -> Unit,
) {
    val colors = LocalEqColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = colors.ink)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(EqSpacing.s)) {
            StepCircle(EqIcons.Remove, { onChange((hour + 23) % 24) })
            Text(
                stringResource(R.string.sleep_log_hour_fmt, hour),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.ink,
            )
            StepCircle(EqIcons.Add, { onChange((hour + 1) % 24) })
        }
    }
}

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
