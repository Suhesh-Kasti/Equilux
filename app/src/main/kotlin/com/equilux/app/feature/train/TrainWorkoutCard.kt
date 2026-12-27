package com.equilux.app.feature.train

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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.design.components.EqBottomSheet
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.components.PrimaryPillButton
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.theme.tabular
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.ids.Ids
import com.equilux.core.domain.wellness.WellnessSnapshot
import com.equilux.core.domain.wellness.WorkoutEntry
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.max

@Composable
fun TrainWorkoutSection(
    activeStartedAt: Long?,
    activeName: String,
    planTitle: String,
    history: List<WorkoutEntry>,
    onStart: (Long) -> Unit,
    onFinish: (Long, Int, String, List<String>) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    var finishOpen by rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(EqSpacing.s)) {
        if (activeStartedAt == null) {
            PrimaryPillButton(
                text = stringResource(R.string.train_start) + " " + planTitle,
                onClick = { onStart(System.currentTimeMillis()) },
                modifier = Modifier.fillMaxWidth().testTag("train_start_button"),
            )
        } else {
            val now by produceState(initialValue = System.currentTimeMillis(), activeStartedAt) {
                while (true) {
                    value = System.currentTimeMillis()
                    delay(1000)
                }
            }
            val elapsedSeconds = ((now - activeStartedAt) / 1000L).coerceAtLeast(0L)
            ActiveWorkoutCard(
                name = activeName,
                elapsedSeconds = elapsedSeconds,
                onFinish = { finishOpen = true },
                onCancel = onCancel,
            )
            if (finishOpen) {
                FinishWorkoutSheet(
                    durationMinutes = max(1, ((now - activeStartedAt) / 60000L).toInt()),
                    onDismiss = { finishOpen = false },
                    onSave = { intensity, muscles ->
                        finishOpen = false
                        onFinish(
                            activeStartedAt,
                            max(1, ((System.currentTimeMillis() - activeStartedAt) / 60000L).toInt()),
                            intensity,
                            muscles,
                        )
                    },
                )
            }
        }
        if (history.isNotEmpty()) {
            Text(
                text = stringResource(R.string.train_recent_title),
                style = MaterialTheme.typography.labelLarge,
                color = colors.secondaryText,
            )
            history.forEach { entry ->
                Text(
                    text = stringResource(R.string.train_recent_item, entry.name, entry.durationMinutes),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.ink,
                )
            }
        }
    }
}

@Composable
private fun ActiveWorkoutCard(
    name: String,
    elapsedSeconds: Long,
    onFinish: () -> Unit,
    onCancel: () -> Unit,
) {
    val colors = LocalEqColors.current
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier.fillMaxWidth().eqPanelSurface(shape = shape).padding(EqSpacing.m),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Text(
            text = stringResource(R.string.train_active_title, name),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.ink,
        )
        Text(
            text = stringResource(R.string.train_elapsed, (elapsedSeconds / 60).toInt(), (elapsedSeconds % 60).toInt()),
            style = MaterialTheme.typography.displaySmall
                .tabular()
                .copy(fontWeight = FontWeight.Bold),
            color = colors.accent,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.s), verticalAlignment = Alignment.CenterVertically) {
            PrimaryPillButton(
                text = stringResource(R.string.train_finish),
                onClick = onFinish,
                modifier = Modifier.weight(1.3f).testTag("train_finish_button"),
            )
            PillChip(
                text = stringResource(R.string.train_cancel),
                onClick = onCancel,
                modifier = Modifier.testTag("train_cancel_button"),
            )
        }
    }
}

@Composable
private fun FinishWorkoutSheet(
    durationMinutes: Int,
    onDismiss: () -> Unit,
    onSave: (String, List<String>) -> Unit,
) {
    var intensity by rememberSaveable { mutableStateOf("moderate") }
    var musclesRaw by rememberSaveable { mutableStateOf("") }
    val selectedMuscles = musclesRaw.split(",").filter { it.isNotBlank() }.toSet()
    val muscleOptions = listOf("Chest", "Back", "Legs", "Shoulders", "Arms", "Core")
    EqBottomSheet(visible = true, onDismiss = onDismiss, title = stringResource(R.string.train_finish_title)) {
        Column(verticalArrangement = Arrangement.spacedBy(EqSpacing.s)) {
            Text(
                text = stringResource(R.string.train_finish_summary, durationMinutes),
                style = MaterialTheme.typography.bodyMedium,
                color = LocalEqColors.current.secondaryText,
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
            Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
                muscleOptions.take(3).forEach { muscle ->
                    val selected = muscle in selectedMuscles
                    PillChip(
                        text = muscle,
                        selected = selected,
                        onClick = {
                            val next = if (selected) selectedMuscles - muscle else selectedMuscles + muscle
                            musclesRaw = next.joinToString(",")
                        },
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
                muscleOptions.drop(3).forEach { muscle ->
                    val selected = muscle in selectedMuscles
                    PillChip(
                        text = muscle,
                        selected = selected,
                        onClick = {
                            val next = if (selected) selectedMuscles - muscle else selectedMuscles + muscle
                            musclesRaw = next.joinToString(",")
                        },
                    )
                }
            }
            PrimaryPillButton(
                text = stringResource(R.string.train_save_workout),
                onClick = { onSave(intensity, selectedMuscles.toList()) },
                modifier = Modifier.fillMaxWidth().testTag("train_save_workout"),
            )
        }
    }
}

@Composable
fun TrainWorkoutItem(
    wellness: WellnessSnapshot,
    planTitle: String,
    onUpdateWellness: (((WellnessSnapshot) -> WellnessSnapshot) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    TrainWorkoutSection(
        activeStartedAt = wellness.activeWorkoutStartedAt,
        activeName = wellness.activeWorkoutName ?: planTitle,
        planTitle = planTitle,
        history = wellness.workouts.takeLast(3).reversed(),
        onStart = { startedAt ->
            onUpdateWellness?.invoke {
                it.copy(
                    activeWorkoutId = Ids.newId(),
                    activeWorkoutStartedAt = startedAt,
                    activeWorkoutName = planTitle,
                )
            }
            WorkoutNotifications.start(context, planTitle, startedAt)
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                kotlinx.coroutines.delay(200)
                com.equilux.app.notifications.LivePillManager
                    .refresh(context)
            }
        },
        onFinish = { startedAt, minutes, intensity, muscles ->
            val plannedKcal = wellness.plannedExercises
                .filter { it.weekday == LocalDate.now().dayOfWeek.value }
                .sumOf { it.estimatedKcal }
            val intensityFactor = when (intensity) {
                "light" -> 0.8
                "hard" -> 1.2
                else -> 1.0
            }
            val estimate = if (plannedKcal > 0) {
                (plannedKcal * intensityFactor).toInt()
            } else {
                (minutes * 6 * intensityFactor).toInt()
            }
            val entry = WorkoutEntry(
                id = wellness.activeWorkoutId ?: Ids.newId(),
                localDate = LocalDate.now().toString(),
                name = wellness.activeWorkoutName ?: planTitle,
                muscleGroups = muscles.ifEmpty { listOf(planTitle) },
                durationMinutes = minutes,
                intensity = intensity,
                kcalEstimate = estimate,
                startedAt = startedAt,
                finishedAt = System.currentTimeMillis(),
            )
            onUpdateWellness?.invoke {
                it.copy(
                    workouts = it.workouts + entry,
                    activeWorkoutId = null,
                    activeWorkoutStartedAt = null,
                    activeWorkoutName = null,
                )
            }
            WorkoutNotifications.stop(context)
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                kotlinx.coroutines.delay(200)
                com.equilux.app.notifications.LivePillManager
                    .refresh(context)
            }
        },
        onCancel = {
            onUpdateWellness?.invoke {
                it.copy(activeWorkoutId = null, activeWorkoutStartedAt = null, activeWorkoutName = null)
            }
            WorkoutNotifications.stop(context)
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                kotlinx.coroutines.delay(200)
                com.equilux.app.notifications.LivePillManager
                    .refresh(context)
            }
        },
        modifier = modifier,
    )
}
