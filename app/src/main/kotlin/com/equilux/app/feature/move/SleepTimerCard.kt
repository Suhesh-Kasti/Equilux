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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.components.PrimaryPillButton
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.ids.Ids
import com.equilux.core.domain.wellness.SleepEntry
import com.equilux.core.domain.wellness.WellnessSnapshot
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

@Composable
fun SleepTimerCard(
    wellness: WellnessSnapshot,
    onUpdateWellness: (((WellnessSnapshot) -> WellnessSnapshot) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val startedAt = wellness.sleepStartedAt
    Column(
        modifier = modifier
            .fillMaxWidth()
            .eqPanelSurface(
                shape = RoundedCornerShape(24.dp),
            ).padding(EqSpacing.m)
            .testTag("sleep_timer_card"),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Text(
            text = stringResource(R.string.sleep_timer_title),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.ink,
        )
        if (startedAt == null) {
            Text(
                stringResource(R.string.sleep_timer_idle),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
            PrimaryPillButton(
                text = stringResource(R.string.sleep_timer_start),
                onClick = { onUpdateWellness?.invoke { it.copy(sleepStartedAt = System.currentTimeMillis()) } },
                enabled = onUpdateWellness != null,
                modifier = Modifier.fillMaxWidth().testTag("sleep_timer_start"),
            )
        } else {
            Text(
                stringResource(R.string.sleep_timer_running),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.ink,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PrimaryPillButton(
                    text = stringResource(R.string.sleep_timer_wake),
                    onClick = {
                        onUpdateWellness?.invoke { snapshot ->
                            val start = Instant.ofEpochMilli(startedAt).atZone(ZoneId.systemDefault())
                            val end = Instant.now().atZone(ZoneId.systemDefault())
                            val entry = SleepEntry(
                                id = Ids.newId(),
                                localDate = LocalDate.now().toString(),
                                bedtimeMinutes = start.hour * 60 + start.minute,
                                wakeMinutes = end.hour * 60 + end.minute,
                                source = "timer",
                            )
                            snapshot.copy(
                                sleep = snapshot.sleep.filterNot { it.localDate == entry.localDate } + entry,
                                sleepStartedAt = null,
                            )
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("sleep_timer_wake"),
                )
                PillChip(
                    text = stringResource(R.string.common_cancel),
                    onClick = { onUpdateWellness?.invoke { it.copy(sleepStartedAt = null) } },
                )
            }
        }
    }
}
