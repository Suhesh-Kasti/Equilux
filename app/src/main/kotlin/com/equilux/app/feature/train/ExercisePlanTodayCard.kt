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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.wellness.WellnessSnapshot
import java.time.LocalDate

@Composable
fun ExercisePlanTodayCard(
    wellness: WellnessSnapshot,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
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
        verticalArrangement = Arrangement.spacedBy(EqSpacing.xs),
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.ink,
                        )
                        Text(
                            text = "${item.muscleGroup} · ${item.equipment}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.secondaryText,
                        )
                    }
                    Text(
                        text = "${item.sets} × ${item.reps} ${item.unit} · ~${item.estimatedKcal} kcal",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accent,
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
}
