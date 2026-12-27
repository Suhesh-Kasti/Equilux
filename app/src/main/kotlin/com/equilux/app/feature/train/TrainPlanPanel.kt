package com.equilux.app.feature.train

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.design.components.EqBottomSheet
import com.equilux.core.design.components.EqDivider
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.components.PrimaryPillButton
import com.equilux.core.design.components.SettingRow
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.ids.Ids
import com.equilux.core.domain.wellness.WellnessSnapshot
import com.equilux.core.domain.wellness.WorkoutEntry
import com.equilux.core.domain.wellness.WorkoutPlan
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

private val muscleOptions = listOf("Chest", "Back", "Legs", "Shoulders", "Arms", "Core")
private val weekdays = (1..7).toList()

@Composable
fun TrainPlanPanel(
    wellness: WellnessSnapshot,
    onUpdateWellness: (((WellnessSnapshot) -> WellnessSnapshot) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    var editingWeekday by rememberSaveable { mutableStateOf<Int?>(null) }
    var showManual by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.m),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .eqPanelSurface(shape = RoundedCornerShape(24.dp))
                .padding(EqSpacing.m),
            verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(EqSpacing.s),
            ) {
                Text(
                    text = stringResource(R.string.train_plan_section_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.ink,
                    modifier = Modifier.weight(1f),
                )
                PillChip(
                    text = stringResource(R.string.train_manual_button),
                    onClick = { showManual = true },
                    modifier = Modifier.testTag("train_manual_button"),
                )
            }
            weekdays.forEach { weekday ->
                val saved = wellness.plans.lastOrNull { it.weekday == weekday }
                EqDivider()
                SettingRow(
                    title = weekdayName(weekday),
                    subtitle = when {
                        saved == null -> stringResource(R.string.train_plan_empty)
                        saved.restDay -> stringResource(R.string.train_plan_rest_day)
                        else -> saved.name
                    },
                    onClick = { editingWeekday = weekday },
                    modifier = Modifier.testTag("train_plan_day_$weekday"),
                )
            }
        }
        MuscleFrequencyCard(wellness = wellness)
    }
    editingWeekday?.let { weekday ->
        PlanEditorSheet(
            weekday = weekday,
            existing = wellness.plans.lastOrNull { it.weekday == weekday },
            onDismiss = { editingWeekday = null },
            onSave = { plan ->
                onUpdateWellness?.invoke { snapshot ->
                    snapshot.copy(
                        plans = snapshot.plans.filterNot { it.weekday == plan.weekday } + plan,
                    )
                }
                editingWeekday = null
            },
        )
    }
    if (showManual) {
        ManualWorkoutSheet(
            onDismiss = { showManual = false },
            onSave = { name, minutes, intensity, muscles ->
                val now = System.currentTimeMillis()
                val entry = WorkoutEntry(
                    id = Ids.newId(),
                    localDate = LocalDate.now().toString(),
                    name = name,
                    muscleGroups = muscles,
                    durationMinutes = minutes,
                    intensity = intensity,
                    kcalEstimate = (
                        minutes * 6 * when (intensity) {
                            "light" -> 0.8
                            "hard" -> 1.2
                            else -> 1.0
                        }
                    ).roundToInt(),
                    startedAt = now - minutes * 60_000L,
                    finishedAt = now,
                )
                onUpdateWellness?.invoke { it.copy(workouts = it.workouts + entry) }
                showManual = false
            },
        )
    }
}

@Composable
private fun MuscleFrequencyCard(wellness: WellnessSnapshot) {
    val colors = LocalEqColors.current
    val since = LocalDate.now().minusDays(6).toString()
    val counts = remember(wellness.workouts) {
        wellness.workouts
            .filter { it.localDate >= since }
            .flatMap { it.muscleGroups }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
    }
    Column(
        modifier = Modifier.fillMaxWidth().eqPanelSurface(shape = RoundedCornerShape(24.dp)).padding(EqSpacing.m),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        Text(
            text = stringResource(R.string.train_muscle_title),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.ink,
        )
        if (counts.isEmpty()) {
            Text(
                text = stringResource(R.string.train_muscle_empty),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
        } else {
            val format = stringResource(R.string.train_muscle_count)
            val summary = remember(counts, format) {
                counts.joinToString("  ·  ") { (muscle, count) ->
                    String.format(Locale.getDefault(), format, muscle, count)
                }
            }
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.ink,
                modifier = Modifier.testTag("train_muscle_frequency"),
            )
        }
    }
}

@Composable
private fun PlanEditorSheet(
    weekday: Int,
    existing: WorkoutPlan?,
    onDismiss: () -> Unit,
    onSave: (WorkoutPlan) -> Unit,
) {
    var name by rememberSaveable(weekday) { mutableStateOf(existing?.name.orEmpty()) }
    var restDay by rememberSaveable(weekday) { mutableStateOf(existing?.restDay == true) }
    var musclesRaw by rememberSaveable(weekday) { mutableStateOf(existing?.muscles.orEmpty().joinToString(",")) }
    val selected = musclesRaw.split(",").filter { it.isNotBlank() }.toSet()
    EqBottomSheet(visible = true, onDismiss = onDismiss, title = stringResource(R.string.train_plan_dialog_title)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
        ) {
            Text(
                text = weekdayName(weekday),
                style = MaterialTheme.typography.labelLarge,
                color = LocalEqColors.current.accent,
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(40) },
                label = { Text(stringResource(R.string.train_plan_name_label)) },
                placeholder = { Text(stringResource(R.string.train_plan_name_hint)) },
                modifier = Modifier.fillMaxWidth().testTag("train_plan_name"),
                enabled = !restDay,
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
                PillChip(
                    text = stringResource(R.string.train_plan_rest_toggle),
                    selected = restDay,
                    onClick = { restDay = !restDay },
                    modifier = Modifier.testTag("train_plan_rest"),
                )
            }
            if (!restDay) {
                muscleOptions.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
                        row.forEach { muscle ->
                            val active = muscle in selected
                            PillChip(
                                text = muscle,
                                selected = active,
                                onClick = {
                                    val next = if (active) selected - muscle else selected + muscle
                                    musclesRaw = next.joinToString(",")
                                },
                            )
                        }
                    }
                }
            }
            PrimaryPillButton(
                text = stringResource(R.string.train_plan_save),
                enabled = restDay || name.isNotBlank(),
                onClick = {
                    val plan = WorkoutPlan(
                        id = existing?.id ?: Ids.newId(),
                        weekday = weekday,
                        name = if (restDay) "Rest day" else name.trim(),
                        muscles = if (restDay) emptyList() else selected.toList(),
                        restDay = restDay,
                    )
                    onSave(plan)
                },
                modifier = Modifier.fillMaxWidth().testTag("train_plan_save"),
            )
        }
    }
}

@Composable
private fun ManualWorkoutSheet(
    onDismiss: () -> Unit,
    onSave: (String, Int, String, List<String>) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var durationText by rememberSaveable { mutableStateOf("30") }
    var intensity by rememberSaveable { mutableStateOf("moderate") }
    var musclesRaw by rememberSaveable { mutableStateOf("") }
    val selected = musclesRaw.split(",").filter { it.isNotBlank() }.toSet()
    val minutes = durationText.toIntOrNull()?.coerceIn(1, 600)
    EqBottomSheet(visible = true, onDismiss = onDismiss, title = stringResource(R.string.train_manual_dialog_title)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(40) },
                label = { Text(stringResource(R.string.train_manual_name_label)) },
                modifier = Modifier.fillMaxWidth().testTag("train_manual_name"),
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
            )
            OutlinedTextField(
                value = durationText,
                onValueChange = { value -> durationText = value.filter { it.isDigit() }.take(3) },
                label = { Text(stringResource(R.string.train_manual_duration_label)) },
                modifier = Modifier.fillMaxWidth().testTag("train_manual_duration"),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(18.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
                listOf("light", "moderate", "hard").forEach { option ->
                    PillChip(
                        text = option.replaceFirstChar { it.uppercase() },
                        selected = intensity == option,
                        onClick = { intensity = option },
                    )
                }
            }
            muscleOptions.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
                    row.forEach { muscle ->
                        val active = muscle in selected
                        PillChip(
                            text = muscle,
                            selected = active,
                            onClick = {
                                val next = if (active) selected - muscle else selected + muscle
                                musclesRaw = next.joinToString(",")
                            },
                        )
                    }
                }
            }
            PrimaryPillButton(
                text = stringResource(R.string.train_manual_save),
                enabled = name.isNotBlank() && minutes != null,
                onClick = { onSave(name.trim(), minutes ?: 1, intensity, selected.toList()) },
                modifier = Modifier.fillMaxWidth().testTag("train_manual_save"),
            )
        }
    }
}

private fun weekdayName(weekday: Int): String =
    DayOfWeek.of(weekday).getDisplayName(TextStyle.SHORT, Locale.getDefault())
