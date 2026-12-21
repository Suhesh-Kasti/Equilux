package com.equilux.app.feature.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import com.equilux.app.R
import com.equilux.app.notifications.LivePillManager
import com.equilux.core.design.components.EqIcon
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.wellness.LivePillSettings
import com.equilux.core.domain.wellness.WellnessSnapshot
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LivePillCard(
    wellness: WellnessSnapshot,
    onUpdateWellness: (((WellnessSnapshot) -> WellnessSnapshot) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = LocalEqColors.current
    val current = wellness.livePill
    var enabled by rememberSaveable(current.enabled) { mutableStateOf(current.enabled) }
    var draft by remember(current) { mutableStateOf(current) }
    var status by rememberSaveable { mutableStateOf("") }
    val notificationsOn = remember {
        runCatching { NotificationManagerCompat.from(context).areNotificationsEnabled() }.getOrDefault(false)
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .eqPanelSurface(shape = RoundedCornerShape(24.dp))
            .padding(EqSpacing.m)
            .testTag("settings_live_pill_card"),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.s), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.settings_live_pill_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.ink,
                modifier = Modifier.weight(1f),
            )
            PillChip(
                text = stringResource(if (enabled) R.string.common_on else R.string.common_off),
                selected = enabled,
                onClick = {
                    enabled = !enabled
                    if (enabled) {
                        com.equilux.app.notifications.LivePillDismissReceiver
                            .resetDismissed(context)
                    }
                    onUpdateWellness?.invoke { snapshot ->
                        snapshot.copy(livePill = snapshot.livePill.copy(enabled = enabled))
                    }
                    scope.launch {
                        delay(180)
                        LivePillManager.refresh(context)
                        status = if (enabled) "Live pill turned on" else "Live pill turned off"
                    }
                },
                modifier = Modifier.testTag("settings_live_pill_toggle"),
            )
        }
        Text(
            text = stringResource(R.string.settings_live_pill_automatic_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText,
        )
        PillScheduleEditor(settings = draft, onChange = { draft = it })
        if (status.isNotBlank()) {
            Text(status, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
            PillChip(
                text = stringResource(R.string.settings_live_pill_save),
                selected = true,
                onClick = {
                    if (enabled) {
                        com.equilux.app.notifications.LivePillDismissReceiver
                            .resetDismissed(context)
                    }
                    val saved = draft.copy(enabled = enabled)
                    onUpdateWellness?.invoke { snapshot -> snapshot.copy(livePill = saved) }
                    scope.launch {
                        delay(180)
                        LivePillManager.refresh(context)
                        status = when {
                            !enabled -> "Live pill turned off"
                            !notificationsOn -> "Enable notifications for Equilux to see the live pill"
                            else -> "Live pill schedule saved"
                        }
                    }
                },
                modifier = Modifier.testTag("settings_live_pill_save"),
            )
            PillChip(
                text = stringResource(R.string.settings_live_pill_system),
                onClick = {
                    if (android.os.Build.VERSION.SDK_INT >= 36) {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS)
                                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                            )
                        }.onFailure { status = "Open system settings > Notifications > Live Updates" }
                    } else {
                        status = "Live Updates require Android 16 or newer"
                    }
                },
                modifier = Modifier.testTag("settings_live_pill_system"),
            )
        }
    }
}

@Composable
private fun PillScheduleEditor(
    settings: LivePillSettings,
    onChange: (LivePillSettings) -> Unit,
) {
    val colors = LocalEqColors.current
    Column(
        modifier = Modifier.fillMaxWidth().testTag("live_pill_schedule_editor"),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        Text(
            text = stringResource(R.string.live_pill_schedule_title),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = colors.ink,
        )
        Text(
            text = stringResource(R.string.live_pill_calories_window),
            style = MaterialTheme.typography.labelMedium,
            color = colors.secondaryText,
        )
        WindowRow(
            start = settings.calorieStartMinute,
            end = settings.calorieEndMinute,
            onStart = { onChange(settings.copy(calorieStartMinute = it)) },
            onEnd = { onChange(settings.copy(calorieEndMinute = it)) },
            tag = "live_pill_calories",
        )
        Text(
            text = stringResource(R.string.live_pill_steps_window),
            style = MaterialTheme.typography.labelMedium,
            color = colors.secondaryText,
        )
        WindowRow(
            start = settings.stepsStartMinute,
            end = settings.stepsEndMinute,
            onStart = { onChange(settings.copy(stepsStartMinute = it)) },
            onEnd = { onChange(settings.copy(stepsEndMinute = it)) },
            tag = "live_pill_steps",
        )
        Text(
            text = stringResource(R.string.live_pill_default_mode),
            style = MaterialTheme.typography.labelMedium,
            color = colors.secondaryText,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
            PillChip(
                text = stringResource(R.string.live_pill_mode_calories),
                selected = settings.defaultMode != "STEPS",
                onClick = { onChange(settings.copy(defaultMode = "CALORIES")) },
                modifier = Modifier.testTag("live_pill_default_calories"),
            )
            PillChip(
                text = stringResource(R.string.live_pill_mode_steps),
                selected = settings.defaultMode == "STEPS",
                onClick = { onChange(settings.copy(defaultMode = "STEPS")) },
                modifier = Modifier.testTag("live_pill_default_steps"),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
            PillChip(
                text = stringResource(R.string.live_pill_show_sleep),
                selected = settings.showSleepTimer,
                onClick = { onChange(settings.copy(showSleepTimer = !settings.showSleepTimer)) },
                modifier = Modifier.testTag("live_pill_show_sleep"),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
            PillChip(
                text = stringResource(R.string.live_pill_show_workout),
                selected = settings.showWorkoutTimer,
                onClick = { onChange(settings.copy(showWorkoutTimer = !settings.showWorkoutTimer)) },
                modifier = Modifier.testTag("live_pill_show_workout"),
            )
        }
    }
}

@Composable
private fun WindowRow(
    start: Int,
    end: Int,
    onStart: (Int) -> Unit,
    onEnd: (Int) -> Unit,
    tag: String,
) {
    val colors = LocalEqColors.current
    Row(
        modifier = Modifier.fillMaxWidth().testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        Text(
            stringResource(R.string.live_pill_from),
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText,
        )
        TimeStepper(minutes = start, onChange = onStart, modifier = Modifier.weight(1f))
        Text(
            stringResource(R.string.live_pill_to),
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText,
        )
        TimeStepper(minutes = end, onChange = onEnd, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun TimeStepper(
    minutes: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onChange((minutes - 15 + 1440) % 1440) }) {
            EqIcon(icon = EqIcons.Remove, contentDescription = null, tint = colors.accent, size = 18.dp)
        }
        Text(
            text = String.format(java.util.Locale.US, "%02d:%02d", minutes / 60, minutes % 60),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.ink,
            maxLines = 1,
        )
        IconButton(onClick = { onChange((minutes + 15) % 1440) }) {
            EqIcon(icon = EqIcons.Add, contentDescription = null, tint = colors.accent, size = 18.dp)
        }
    }
}
