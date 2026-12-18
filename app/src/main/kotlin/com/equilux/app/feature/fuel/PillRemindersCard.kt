package com.equilux.app.feature.fuel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.app.notifications.PillReminderScheduler
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.ids.Ids
import com.equilux.core.domain.wellness.PillReminder
import com.equilux.core.domain.wellness.WellnessSnapshot
import java.util.Locale

@Composable
fun PillRemindersCard(
    wellness: WellnessSnapshot,
    onUpdateWellness: (((WellnessSnapshot) -> WellnessSnapshot) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = LocalEqColors.current
    var name by rememberSaveable { mutableStateOf("") }
    var hourText by rememberSaveable { mutableStateOf("8") }
    var minuteText by rememberSaveable { mutableStateOf("0") }
    var status by rememberSaveable { mutableStateOf("") }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .eqPanelSurface(
                shape = RoundedCornerShape(24.dp),
            ).padding(EqSpacing.m)
            .testTag("settings_pill_card"),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Text(
            stringResource(R.string.pill_reminders_title),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.ink,
        )
        Text(
            stringResource(R.string.pill_reminders_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(40) },
                label = { Text(stringResource(R.string.pill_name_label)) },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("pill_name"),
                shape = RoundedCornerShape(16.dp),
            )
            OutlinedTextField(
                value = hourText,
                onValueChange = { hourText = it.filter(Char::isDigit).take(2) },
                label = { Text(stringResource(R.string.pill_hour_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.width(70.dp),
                shape = RoundedCornerShape(16.dp),
            )
            OutlinedTextField(
                value = minuteText,
                onValueChange = { minuteText = it.filter(Char::isDigit).take(2) },
                label = { Text(stringResource(R.string.pill_minute_label)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.width(74.dp),
                shape = RoundedCornerShape(16.dp),
            )
        }
        if (status.isNotBlank()) Text(status, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
        PillChip(
            text = stringResource(R.string.pill_add_action),
            onClick = {
                val hour = hourText.toIntOrNull() ?: -1
                val minute = minuteText.toIntOrNull() ?: -1
                if (name.isBlank() || hour !in 0..23 || minute !in 0..59) {
                    status = "Enter a pill name and a valid time (00:00-23:59)."
                } else {
                    val reminder = PillReminder(Ids.newId(), name.trim(), hour, minute)
                    onUpdateWellness?.invoke { it.copy(pillReminders = it.pillReminders + reminder) }
                    PillReminderScheduler.schedule(context, reminder)
                    status = "Reminder set for ${String.format(Locale.US, "%02d:%02d", hour, minute)}"
                    name = ""
                }
            },
            modifier = Modifier.testTag("pill_add"),
        )
        wellness.pillReminders.forEach { reminder ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(EqSpacing.s),
            ) {
                Text(
                    text = String.format(Locale.US, "%02d:%02d", reminder.hour, reminder.minute) + "  " + reminder.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.ink,
                    modifier = Modifier.weight(1f),
                )
                PillChip(
                    text = stringResource(R.string.pill_remove),
                    onClick = {
                        onUpdateWellness?.invoke { snapshot ->
                            snapshot.copy(pillReminders = snapshot.pillReminders.filterNot { it.id == reminder.id })
                        }
                        PillReminderScheduler.cancel(context, reminder.id)
                    },
                )
            }
        }
    }
}
