package com.equilux.app.feature.settings

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.design.components.EqBottomSheet
import com.equilux.core.design.components.EqDivider
import com.equilux.core.design.components.GroupedList
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.components.PrimaryPillButton
import com.equilux.core.design.components.SettingRow
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.ids.Ids
import com.equilux.core.domain.wellness.ExerciseCatalog
import com.equilux.core.domain.wellness.PlannedExercise
import com.equilux.core.domain.wellness.WellnessSnapshot
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun ExercisePlanCard(
    wellness: WellnessSnapshot,
    onUpdateWellness: (((WellnessSnapshot) -> WellnessSnapshot) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var weekday by rememberSaveable {
        mutableIntStateOf(
            java.time.LocalDate
                .now()
                .dayOfWeek.value,
        )
    }
    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    var customOpen by rememberSaveable { mutableStateOf(false) }
    val colors = LocalEqColors.current
    val locale = LocalConfiguration.current.locales[0]
    val planned = wellness.plannedExercises.filter { it.weekday == weekday }
    val totalKcal = planned.sumOf { it.estimatedKcal }
    GroupedList(title = stringResource(R.string.exercise_plan_title), modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(EqSpacing.m),
            verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
        ) {
            Text(
                text = stringResource(R.string.exercise_plan_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
            ) {
                for (day in 1..7) {
                    PillChip(
                        text = DayOfWeek.of(day).getDisplayName(TextStyle.SHORT, locale),
                        selected = weekday == day,
                        onClick = { weekday = day },
                        modifier = Modifier.testTag("exercise_day_$day"),
                    )
                }
            }
            if (planned.isEmpty()) {
                Text(
                    text = stringResource(R.string.exercise_plan_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                )
            } else {
                Text(
                    text = stringResource(R.string.exercise_plan_day_total, planned.size, totalKcal),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.accent,
                )
                planned.forEach { item ->
                    EqDivider()
                    PlannedExerciseRow(
                        item = item,
                        onSets = { delta ->
                            update(onUpdateWellness, item.copy(sets = (item.sets + delta).coerceIn(1, 15)))
                        },
                        onReps = { delta ->
                            update(onUpdateWellness, item.copy(reps = (item.reps + delta).coerceIn(1, 300)))
                        },
                        onRemove = {
                            onUpdateWellness?.invoke { snapshot ->
                                snapshot.copy(
                                    plannedExercises = snapshot.plannedExercises.filterNot { it.id == item.id },
                                )
                            }
                        },
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
                PillChip(
                    text = stringResource(R.string.exercise_plan_add),
                    selected = true,
                    onClick = { pickerOpen = true },
                    modifier = Modifier.testTag("exercise_plan_add"),
                )
                PillChip(
                    text = stringResource(R.string.exercise_plan_add_custom),
                    onClick = { customOpen = true },
                    modifier = Modifier.testTag("exercise_plan_add_custom"),
                )
            }
        }
    }
    if (customOpen) {
        CustomExerciseSheet(
            onDismiss = { customOpen = false },
            onAdd = { name, muscle, equipment, sets, reps, unit, kcal ->
                val entry = PlannedExercise(
                    id = Ids.newId(),
                    exerciseId = "custom_${Ids.newId()}",
                    name = name,
                    muscleGroup = muscle,
                    equipment = equipment,
                    weekday = weekday,
                    sets = sets,
                    reps = reps,
                    unit = unit,
                    kcalPerSet = kcal,
                )
                onUpdateWellness?.invoke { snapshot ->
                    snapshot.copy(plannedExercises = snapshot.plannedExercises + entry)
                }
                customOpen = false
            },
        )
    }
    if (pickerOpen) {
        ExercisePickerSheet(
            weekday = weekday,
            onDismiss = { pickerOpen = false },
            onPick = { catalogItem ->
                val entry = PlannedExercise(
                    id = Ids.newId(),
                    exerciseId = catalogItem.id,
                    name = catalogItem.name,
                    muscleGroup = catalogItem.muscleGroup,
                    equipment = catalogItem.equipment,
                    weekday = weekday,
                    sets = catalogItem.defaultSets,
                    reps = catalogItem.defaultReps,
                    unit = catalogItem.unit,
                    kcalPerSet = catalogItem.kcalPerSet,
                )
                onUpdateWellness?.invoke { snapshot ->
                    snapshot.copy(plannedExercises = snapshot.plannedExercises + entry)
                }
                pickerOpen = false
            },
        )
    }
}

private fun update(
    onUpdateWellness: (((WellnessSnapshot) -> WellnessSnapshot) -> Unit)?,
    updated: PlannedExercise,
) {
    onUpdateWellness?.invoke { snapshot ->
        snapshot.copy(
            plannedExercises = snapshot.plannedExercises.map { if (it.id == updated.id) updated else it },
        )
    }
}

@Composable
private fun PlannedExerciseRow(
    item: PlannedExercise,
    onSets: (Int) -> Unit,
    onReps: (Int) -> Unit,
    onRemove: () -> Unit,
) {
    val colors = LocalEqColors.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.ink,
                )
                Text(
                    text = "${item.muscleGroup} · ${item.equipment} · ~${item.estimatedKcal} kcal",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText,
                )
            }
            PillChip(text = stringResource(R.string.exercise_plan_remove), onClick = onRemove)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
        ) {
            PillChip(text = "-", onClick = { onSets(-1) })
            Text(
                text = stringResource(R.string.exercise_plan_sets, item.sets),
                style = MaterialTheme.typography.labelMedium,
                color = colors.ink,
            )
            PillChip(text = "+", onClick = { onSets(1) })
            PillChip(text = "-", onClick = { onReps(-1) })
            Text(
                text = "${item.reps} ${item.unit}",
                style = MaterialTheme.typography.labelMedium,
                color = colors.ink,
            )
            PillChip(text = "+", onClick = { onReps(1) })
        }
    }
}

@Composable
private fun ExercisePickerSheet(
    weekday: Int,
    onDismiss: () -> Unit,
    onPick: (com.equilux.core.domain.wellness.ExerciseCatalogItem) -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    EqBottomSheet(
        visible = true,
        onDismiss = onDismiss,
        title = stringResource(
            R.string.exercise_plan_picker_title,
            DayOfWeek.of(weekday).getDisplayName(TextStyle.FULL, locale),
        ),
    ) {
        Text(
            text = stringResource(R.string.exercise_plan_picker_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = LocalEqColors.current.secondaryText,
        )
        ExerciseCatalog.items.forEach { item ->
            SettingRow(
                title = item.name,
                subtitle = "${item.muscleGroup} · ${item.equipment} · " +
                    "${item.defaultSets} × ${item.defaultReps} ${item.unit} · " +
                    "~${(item.defaultSets * item.kcalPerSet).toInt()} kcal",
                onClick = { onPick(item) },
                modifier = Modifier.testTag("exercise_pick_${item.id}"),
            )
            EqDivider()
        }
    }
}

@Composable
private fun CustomExerciseSheet(
    onDismiss: () -> Unit,
    onAdd: (String, String, String, Int, Int, String, Double) -> Unit,
) {
    val colors = LocalEqColors.current
    var name by rememberSaveable { mutableStateOf("") }
    var muscle by rememberSaveable { mutableStateOf("Full body") }
    var equipment by rememberSaveable { mutableStateOf("Bodyweight") }
    var setsText by rememberSaveable { mutableStateOf("3") }
    var repsText by rememberSaveable { mutableStateOf("10") }
    var unit by rememberSaveable { mutableStateOf("reps") }
    var kcalText by rememberSaveable { mutableStateOf("8") }
    val muscles = listOf("Chest", "Back", "Legs", "Shoulders", "Arms", "Core", "Cardio", "Full body")
    EqBottomSheet(
        visible = true,
        onDismiss = onDismiss,
        title = stringResource(R.string.exercise_plan_custom_title),
    ) {
        Text(
            stringResource(R.string.exercise_plan_custom_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText,
        )
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(60) },
            label = { Text(stringResource(R.string.exercise_plan_custom_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("custom_exercise_name"),
            shape = RoundedCornerShape(18.dp),
        )
        Text(
            stringResource(R.string.exercise_plan_custom_muscle),
            style = MaterialTheme.typography.labelMedium,
            color = colors.secondaryText,
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
        ) {
            muscles.forEach { option ->
                PillChip(
                    text = option,
                    selected = muscle == option,
                    onClick = { muscle = option },
                )
            }
        }
        OutlinedTextField(
            value = equipment,
            onValueChange = { equipment = it.take(30) },
            label = { Text(stringResource(R.string.exercise_plan_custom_equipment)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
            OutlinedTextField(
                value = setsText,
                onValueChange = { setsText = it.filter(Char::isDigit).take(2) },
                label = { Text(stringResource(R.string.exercise_plan_sets_short)) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(18.dp),
            )
            OutlinedTextField(
                value = repsText,
                onValueChange = { repsText = it.filter(Char::isDigit).take(3) },
                label = { Text(stringResource(R.string.exercise_plan_reps_short)) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(18.dp),
            )
            OutlinedTextField(
                value = kcalText,
                onValueChange = { kcalText = it.filter { c -> c.isDigit() || c == '.' }.take(4) },
                label = { Text(stringResource(R.string.exercise_plan_kcal_short)) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(18.dp),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
            listOf("reps", "sec", "min").forEach { option ->
                PillChip(text = option, selected = unit == option, onClick = { unit = option })
            }
        }
        PrimaryPillButton(
            text = stringResource(R.string.exercise_plan_custom_save),
            enabled = name.isNotBlank(),
            onClick = {
                onAdd(
                    name.trim(),
                    muscle,
                    equipment.trim().ifBlank { "Other" },
                    (setsText.toIntOrNull() ?: 3).coerceIn(1, 15),
                    (repsText.toIntOrNull() ?: 10).coerceIn(1, 300),
                    unit,
                    (kcalText.toDoubleOrNull() ?: 8.0).coerceIn(0.0, 500.0),
                )
            },
            modifier = Modifier.fillMaxWidth().testTag("custom_exercise_save"),
        )
    }
}
