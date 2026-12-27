package com.equilux.app.feature.train

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.equilux.app.R
import com.equilux.app.feature.fuel.AiController
import com.equilux.core.design.components.EqBottomSheet
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.components.PrimaryPillButton
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.wellness.AiSettings
import com.equilux.core.domain.wellness.WellnessSnapshot
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun ExercisePlanTodayCard(
    wellness: WellnessSnapshot,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val context = LocalContext.current
    var selected by remember { mutableStateOf<com.equilux.core.domain.wellness.PlannedExercise?>(null) }
    val weekday = LocalDate.now().dayOfWeek.value
    val planned = wellness.plannedExercises.filter { it.weekday == weekday }
    val totalKcal = planned.sumOf { it.estimatedKcal }
    val totalSets = planned.sumOf { it.sets }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .eqPanelSurface(shape = RoundedCornerShape(24.dp))
            .padding(EqSpacing.m)
            .testTag("exercise_plan_today_card"),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.train_today_exercises_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.ink,
                modifier = Modifier.weight(1f),
            )
            if (planned.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.train_today_exercises_total, totalSets, totalKcal),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accent,
                )
            }
        }
        if (planned.isEmpty()) {
            Text(
                text = stringResource(R.string.train_today_exercises_empty),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
        } else {
            planned.forEach { item ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .eqPanelSurface(shape = RoundedCornerShape(18.dp))
                        .clickable { selected = item }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("today_exercise_${item.exerciseId}"),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.ink,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "~${item.estimatedKcal} kcal",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accent,
                        )
                    }
                    Text(
                        text = "${item.muscleGroup} · ${item.equipment}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.secondaryText,
                    )
                    Text(
                        text = "${item.sets} sets × ${item.reps} ${item.unit}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.ink,
                    )
                }
            }
            Text(
                text = stringResource(R.string.train_today_exercises_edit_hint),
                style = MaterialTheme.typography.labelSmall,
                color = colors.secondaryText,
            )
        }
    }

    selected?.let { item ->
        ExerciseDetailSheet(
            item = item,
            aiSettings = wellness.aiSettings,
            onDismiss = { selected = null },
        )
    }
}

@Composable
private fun ExerciseDetailSheet(
    item: com.equilux.core.domain.wellness.PlannedExercise,
    aiSettings: AiSettings,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = LocalEqColors.current
    val cues = exerciseCues(item)
    var aiText by remember { mutableStateOf("") }
    var aiBusy by remember { mutableStateOf(false) }
    var aiError by remember { mutableStateOf("") }
    EqBottomSheet(visible = true, onDismiss = onDismiss, title = item.name) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(EqSpacing.m),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .eqPanelSurface(shape = RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "${item.muscleGroup} · ${item.equipment}",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.accent,
                )
                Text(
                    text = stringResource(
                        R.string.train_exercise_detail_summary,
                        item.sets,
                        item.reps,
                        item.unit,
                        item.estimatedKcal,
                    ),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.ink,
                )
                Text(
                    text = stringResource(R.string.train_exercise_detail_targets, item.muscleGroup),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                )
            }
            Text(
                text = stringResource(R.string.train_exercise_detail_howto),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.ink,
            )
            cues.forEach { cue ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.padding(top = 7.dp).size(5.dp).background(colors.accent, RoundedCornerShape(50)))
                    Text(
                        text = cue,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.ink,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            PillChip(
                text = stringResource(
                    if (aiBusy) R.string.train_exercise_ai_thinking else R.string.train_exercise_ai_details,
                ),
                selected = aiBusy,
                onClick = {
                    if (!aiBusy) {
                        aiBusy = true
                        aiError = ""
                        scope.launch {
                            val result = runCatching {
                                AiController.explainExercise(
                                    context = context,
                                    settings = aiSettings,
                                    exerciseName = item.name,
                                    muscleGroup = item.muscleGroup,
                                    equipment = item.equipment,
                                )
                            }.getOrElse { Result.failure(it) }
                            result
                                .onSuccess { aiText = it }
                                .onFailure { aiError = it.message ?: "AI details unavailable right now." }
                            aiBusy = false
                        }
                    }
                },
                modifier = Modifier.testTag("exercise_ai_details"),
            )
            if (aiBusy) {
                Text(
                    "Asking AI for target muscles, setup and form tips...",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                )
            }
            if (aiText.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .eqPanelSurface(shape = RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        "AI exercise guide",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.accent,
                    )
                    Text(
                        text = aiText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.ink,
                        modifier = Modifier.fillMaxWidth().testTag("exercise_ai_text"),
                    )
                }
            }
            if (aiError.isNotBlank()) {
                Text(aiError, style = MaterialTheme.typography.bodySmall, color = colors.data.warning.deep)
            }
            PrimaryPillButton(
                text = stringResource(R.string.train_exercise_watch_video),
                onClick = {
                    val query = android.net.Uri.encode("${item.name} exercise proper form")
                    val intent =
                        Intent(Intent.ACTION_VIEW, "https://www.youtube.com/results?search_query=$query".toUri())
                    runCatching { context.startActivity(intent) }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            PillChip(
                text = stringResource(R.string.health_rationale_close),
                onClick = onDismiss,
                modifier = Modifier.testTag("exercise_detail_close"),
            )
        }
    }
}

private fun exerciseCues(item: com.equilux.core.domain.wellness.PlannedExercise): List<String> =
    when (item.muscleGroup) {
        "Chest" -> listOf(
            "Brace your core and keep shoulder blades set before pressing.",
            "Lower under control for 2 seconds and press without bouncing.",
            "Use a full comfortable range; stop 1-2 reps before failure.",
        )

        "Back" -> listOf(
            "Start each pull by setting the shoulder blades down and back.",
            "Keep the torso stable and pull with the elbows, not the hands.",
            "Lower slowly and keep the spine neutral throughout.",
        )

        "Legs" -> listOf(
            "Brace your core, keep knees tracking over toes and chest proud.",
            "Control the lowering phase for 2-3 seconds and drive through mid-foot.",
            "Use a depth you can own with a neutral spine.",
        )

        "Shoulders" -> listOf(
            "Keep ribs down and core tight so the lower back does not arch.",
            "Move smoothly with control, avoiding momentum.",
            "Stop if you feel pinching; use a lighter weight or smaller range.",
        )

        "Arms" -> listOf(
            "Keep the upper arm steady and only move from the elbow.",
            "Squeeze at the top briefly and lower with control.",
            "Use full range without swinging the weight.",
        )

        "Core" -> listOf(
            "Breathe steadily and keep the lower back neutral.",
            "Move slowly and stop when you cannot maintain good position.",
            "Quality reps beat rushing; rest between sets.",
        )

        else -> listOf(
            "Warm up for 5 minutes and use steady controlled breathing.",
            "Keep good posture and stop if you feel pain or dizziness.",
            "Cool down gradually and hydrate after the session.",
        )
    }
