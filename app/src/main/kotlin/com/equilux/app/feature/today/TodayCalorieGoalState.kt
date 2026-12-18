package com.equilux.app.feature.today

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.design.components.EqDialog
import com.equilux.core.design.components.EqIcon
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.components.pressScale
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.theme.tabular
import com.equilux.core.design.tokens.EqColorPair
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import java.text.NumberFormat
import kotlin.math.roundToInt

@Stable
class TodayCalorieGoalState(
    initialGoal: Int,
    val eatenKcal: Int,
    val proteinCurrent: Float,
    val proteinGoal: Float,
    val carbsCurrent: Float,
    val carbsGoal: Float,
    val fatCurrent: Float,
    val fatGoal: Float,
) {
    var calorieGoal by mutableIntStateOf(initialGoal)
    var showDialog by mutableStateOf(false)

    val isOver: Boolean
        get() = eatenKcal > calorieGoal

    val remaining: Int
        get() = calorieGoal - eatenKcal

    fun progress(): Float = (eatenKcal.toFloat() / calorieGoal.coerceAtLeast(1)).coerceIn(0f, 1f)

    fun adjust(direction: Int) {
        calorieGoal = (calorieGoal + direction * 100).coerceIn(1200, 5000)
    }
}

@Composable
fun rememberTodayCalorieGoalState(state: TodayUiState): TodayCalorieGoalState =
    remember(
        state.caloriesEaten,
        state.calorieGoal,
        state.proteinCurrent,
        state.proteinGoal,
        state.carbsCurrent,
        state.carbsGoal,
        state.fatCurrent,
        state.fatGoal,
    ) {
        TodayCalorieGoalState(
            initialGoal = state.calorieGoal,
            eatenKcal = state.caloriesEaten,
            proteinCurrent = state.proteinCurrent,
            proteinGoal = state.proteinGoal,
            carbsCurrent = state.carbsCurrent,
            carbsGoal = state.carbsGoal,
            fatCurrent = state.fatCurrent,
            fatGoal = state.fatGoal,
        )
    }

@Composable
fun todayCaloriePillText(state: TodayCalorieGoalState): String {
    val eaten = NumberFormat.getIntegerInstance().format(state.eatenKcal)
    val goal = NumberFormat.getIntegerInstance().format(state.calorieGoal)
    val statusAmount = NumberFormat.getIntegerInstance().format(kotlin.math.abs(state.remaining))
    return if (state.isOver) {
        stringResource(R.string.today_calories_pill_over, statusAmount, eaten, goal)
    } else {
        val status = stringResource(R.string.today_calories_left, statusAmount)
        stringResource(R.string.today_calories_pill, eaten, goal, status)
    }
}

@Composable
fun CalorieStatusPill(
    text: String,
    isOver: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!isOver) {
        PillChip(text = text, leadingIcon = EqIcons.Tune, onClick = onClick, modifier = modifier)
        return
    }
    val colors = LocalEqColors.current
    val warning = colors.data.warning
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .pressScale(interaction, pressedScale = 0.97f)
            .clip(shape)
            .background(warning.fill)
            .border(1.dp, warning.deep.copy(alpha = 0.35f), shape)
            .clickable(
                interactionSource = interaction,
                role = androidx.compose.ui.semantics.Role.Button,
                onClick = onClick,
            ).padding(horizontal = EqSpacing.s, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.xxs),
    ) {
        EqIcon(icon = EqIcons.Warning, contentDescription = null, tint = warning.deep, size = 16.dp)
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = warning.deep,
        )
    }
}

@Composable
fun TodayMacroStrip(
    state: TodayUiState,
    modifier: Modifier = Modifier,
) {
    val data = LocalEqColors.current.data
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        MacroMini(
            label = stringResource(R.string.fuel_protein),
            value = "${state.proteinCurrent.roundToInt()}/${state.proteinGoal.roundToInt()} g",
            fraction = if (state.proteinGoal > 0) state.proteinCurrent / state.proteinGoal else 0f,
            pair = data.protein,
            modifier = Modifier.weight(1f),
        )
        MacroMini(
            label = stringResource(R.string.fuel_carbs),
            value = "${state.carbsCurrent.roundToInt()}/${state.carbsGoal.roundToInt()} g",
            fraction = if (state.carbsGoal > 0) state.carbsCurrent / state.carbsGoal else 0f,
            pair = data.carbs,
            modifier = Modifier.weight(1f),
        )
        MacroMini(
            label = stringResource(R.string.fuel_fat),
            value = "${state.fatCurrent.roundToInt()}/${state.fatGoal.roundToInt()} g",
            fraction = if (state.fatGoal > 0) state.fatCurrent / state.fatGoal else 0f,
            pair = data.fat,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun MacroMini(
    label: String,
    value: String,
    fraction: Float,
    pair: EqColorPair,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(modifier = Modifier.height(6.dp).fillMaxWidth(0.06f).background(pair.deep, CircleShape))
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText, maxLines = 1)
        }
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium
                .tabular()
                .copy(fontWeight = FontWeight.Bold),
            color = colors.ink,
            maxLines = 1,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape)
                .background(pair.fill),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(pair.deep),
            )
        }
    }
}

@Composable
fun TodayCalorieDialogHost(state: TodayCalorieGoalState) {
    val colors = LocalEqColors.current
    val data = colors.data
    EqDialog(
        visible = true,
        onDismiss = { state.showDialog = false },
        title = stringResource(R.string.today_ring_title),
        text = stringResource(R.string.today_ring_explanation),
        confirmLabel = stringResource(R.string.common_done),
        onConfirm = { state.showDialog = false },
        dismissLabel = stringResource(R.string.common_cancel),
    ) {
        CalorieTargetRow(state)
        Text(
            text = todayCaloriePillText(state),
            style = MaterialTheme.typography.bodySmall,
            color = if (state.isOver) data.warning.deep else colors.secondaryText,
        )
        Text(
            text = stringResource(R.string.today_macros_title),
            style = MaterialTheme.typography.labelLarge,
            color = colors.secondaryText,
            modifier = Modifier.padding(top = EqSpacing.xs),
        )
        CalorieMacroRow(
            label = stringResource(R.string.fuel_protein),
            value = "${state.proteinCurrent.roundToInt()}/${state.proteinGoal.roundToInt()} g",
            fraction = if (state.proteinGoal > 0) state.proteinCurrent / state.proteinGoal else 0f,
            pair = data.protein,
        )
        CalorieMacroRow(
            label = stringResource(R.string.fuel_carbs),
            value = "${state.carbsCurrent.roundToInt()}/${state.carbsGoal.roundToInt()} g",
            fraction = if (state.carbsGoal > 0) state.carbsCurrent / state.carbsGoal else 0f,
            pair = data.carbs,
        )
        CalorieMacroRow(
            label = stringResource(R.string.fuel_fat),
            value = "${state.fatCurrent.roundToInt()}/${state.fatGoal.roundToInt()} g",
            fraction = if (state.fatGoal > 0) state.fatCurrent / state.fatGoal else 0f,
            pair = data.fat,
        )
    }
}

@Composable
private fun CalorieTargetRow(state: TodayCalorieGoalState) {
    val colors = LocalEqColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.m),
    ) {
        PillChip(text = "-", onClick = { state.adjust(-1) })
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(
                    R.string.today_ring_kcal,
                    NumberFormat.getIntegerInstance().format(state.calorieGoal),
                ),
                style = MaterialTheme.typography.titleLarge
                    .tabular()
                    .copy(fontWeight = FontWeight.Bold),
                color = colors.ink,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.today_ring_target),
                style = MaterialTheme.typography.labelSmall,
                color = colors.secondaryText,
            )
        }
        PillChip(text = "+", onClick = { state.adjust(1) })
    }
}

@Composable
private fun CalorieMacroRow(
    label: String,
    value: String,
    fraction: Float,
    pair: EqColorPair,
) {
    val colors = LocalEqColors.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = colors.ink,
                modifier = Modifier.weight(1f),
            )
            Text(text = value, style = MaterialTheme.typography.labelMedium.tabular(), color = colors.secondaryText)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(pair.fill),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(pair.deep),
            )
        }
    }
}
