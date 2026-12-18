package com.equilux.app.feature.fuel

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.design.components.EstimateBadge
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.theme.tabular
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import java.text.NumberFormat
import kotlin.math.roundToInt

@Composable
fun FuelCalorieCard(
    eatenKcal: Int,
    kcalGoal: Int,
    proteinCurrent: Float,
    proteinGoal: Float,
    carbsCurrent: Float,
    carbsGoal: Float,
    fatCurrent: Float,
    fatGoal: Float,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val shape = RoundedCornerShape(28.dp)
    val fraction = if (kcalGoal > 0) eatenKcal.toFloat() / kcalGoal else 0f
    Column(
        modifier = modifier
            .fillMaxWidth()
            .eqPanelSurface(shape = shape)
            .clip(shape)
            .padding(EqSpacing.m),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.fuel_calories_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.ink,
                )
                Text(
                    stringResource(R.string.fuel_calculator_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText,
                )
            }
            EstimateBadge()
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
        ) {
            Text(
                text = NumberFormat.getIntegerInstance().format(eatenKcal),
                style = MaterialTheme.typography.displayMedium
                    .tabular()
                    .copy(fontWeight = FontWeight.Bold),
                color = colors.ink,
            )
            Text(
                text = "/ ${NumberFormat.getIntegerInstance().format(kcalGoal)} kcal",
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(9.dp)
                .clip(RoundedCornerShape(50))
                .background(colors.chip),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(9.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(listOf(lerp(colors.accent, Color.White, 0.34f), colors.accent)),
                    ),
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(top = EqSpacing.xxs),
            horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
        ) {
            MacroColumn(
                label = stringResource(R.string.fuel_carbs),
                current = carbsCurrent,
                goal = carbsGoal,
                color = colors.data.carbs.deep,
                track = colors.data.carbs.fill,
                modifier = Modifier.weight(1f),
            )
            MacroColumn(
                label = stringResource(R.string.fuel_fat),
                current = fatCurrent,
                goal = fatGoal,
                color = colors.data.fat.deep,
                track = colors.data.fat.fill,
                modifier = Modifier.weight(1f),
            )
            MacroColumn(
                label = stringResource(R.string.fuel_protein),
                current = proteinCurrent,
                goal = proteinGoal,
                color = colors.data.protein.deep,
                track = colors.data.protein.fill,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MacroColumn(
    label: String,
    current: Float,
    goal: Float,
    color: Color,
    track: Color,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val fraction = if (goal > 0) current / goal else 0f
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = "${current.roundToInt()}/${goal.roundToInt()} g",
            style = MaterialTheme.typography.labelMedium
                .tabular()
                .copy(fontWeight = FontWeight.Bold),
            color = colors.ink,
            maxLines = 1,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(track.copy(alpha = if (colors.isDark) 0.30f else 0.60f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(lerp(color, Color.White, 0.28f), color))),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText, maxLines = 1)
        }
    }
}
