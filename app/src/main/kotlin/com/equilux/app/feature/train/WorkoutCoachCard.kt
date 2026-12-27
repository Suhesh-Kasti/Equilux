package com.equilux.app.feature.train

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.app.feature.fuel.AiController
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.data.UserProfile
import com.equilux.core.domain.wellness.WellnessSnapshot
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun WorkoutCoachCard(
    wellness: WellnessSnapshot,
    onUpdateWellness: (((WellnessSnapshot) -> WellnessSnapshot) -> Unit)?,
    profile: UserProfile?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = LocalEqColors.current
    val today = LocalDate.now().toString()
    val saved = if (wellness.workoutAdviceDate == today) wellness.workoutAdvice else ""
    var advice by remember(saved) { mutableStateOf(saved) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .eqPanelSurface(shape = RoundedCornerShape(24.dp))
            .padding(EqSpacing.m)
            .testTag("workout_coach_card"),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        Text(
            text = stringResource(R.string.train_coach_title),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.ink,
        )
        Text(
            text = stringResource(R.string.train_coach_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText,
        )
        PillChip(
            text = stringResource(if (busy) R.string.train_coach_thinking else R.string.train_coach_action),
            selected = busy,
            onClick = {
                if (!busy) {
                    busy = true
                    message = ""
                    scope.launch {
                        val result = runCatching {
                            AiController.generateWorkoutAdvice(context, wellness.aiSettings, wellness, profile)
                        }.getOrElse { Result.failure(it) }
                        result
                            .onSuccess { text ->
                                advice = text
                                onUpdateWellness?.invoke { it.copy(workoutAdvice = text, workoutAdviceDate = today) }
                            }.onFailure { error ->
                                message = error.message ?: "AI coach is unavailable right now."
                                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                            }
                        busy = false
                    }
                }
            },
            modifier = Modifier.testTag("workout_coach_action"),
        )
        if (advice.isNotBlank()) {
            Text(
                text = advice,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.ink,
                modifier = Modifier.testTag("workout_coach_advice"),
            )
        }
        if (message.isNotBlank()) {
            Text(message, style = MaterialTheme.typography.bodySmall, color = colors.data.warning.deep)
        }
    }
}
