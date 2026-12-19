package com.equilux.app.feature.fuel

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.design.components.EqTopBar
import com.equilux.core.design.components.InsightCard
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.components.WaterGlass
import com.equilux.core.design.scene.FlameScene
import com.equilux.core.design.scene.rememberLayerSceneState
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.tokens.EqSizes
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.domain.data.UserProfile
import com.equilux.core.domain.wellness.MealEntry
import com.equilux.core.domain.wellness.WellnessSnapshot
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun FuelScreen(
    modifier: Modifier = Modifier,
    wellness: WellnessSnapshot = WellnessSnapshot(),
    onUpdateWellness: (((WellnessSnapshot) -> WellnessSnapshot) -> Unit)? = null,
    profile: UserProfile? = null,
    onOpenBalance: (() -> Unit)? = null,
) {
    val today = LocalDate.now().toString()
    val meals = wellness.mealsFor(today)
    val horizontal = Modifier.padding(horizontal = EqSpacing.page)
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val waterGoalMl = profile?.waterGoalMl ?: 2500
    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("fuel_screen"),
        contentPadding = PaddingValues(bottom = EqSizes.bottomBarClearance + navBottom),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.m),
    ) {
        item { EqTopBar(title = stringResource(R.string.fuel_title)) }
        item {
            FuelCalorieCard(
                eatenKcal = meals.sumOf { it.kcal },
                kcalGoal = (profile?.kcalTarget ?: 2000.0).roundToInt(),
                proteinCurrent = meals.sumOf { it.proteinG }.toFloat(),
                proteinGoal = (profile?.proteinTargetG ?: 100.0).toFloat(),
                carbsCurrent = meals.sumOf { it.carbsG }.toFloat(),
                carbsGoal = (profile?.carbsTargetG ?: 250.0).toFloat(),
                fatCurrent = meals.sumOf { it.fatG }.toFloat(),
                fatGoal = (profile?.fatTargetG ?: 70.0).toFloat(),
                modifier = horizontal,
            )
        }
        item { AiMealCard(wellness = wellness, modifier = horizontal) }
        item {
            WaterCard(
                waterMl = wellness.waterFor(today),
                waterGoalMl = waterGoalMl,
                onAdd = { delta ->
                    onUpdateWellness?.invoke { snapshot ->
                        val next = (snapshot.waterFor(today) + delta).coerceAtLeast(0)
                        snapshot.copy(waterByDate = snapshot.waterByDate + (today to next))
                    }
                },
                modifier = horizontal,
            )
        }
        item {
            PillRemindersCard(
                wellness = wellness,
                onUpdateWellness = onUpdateWellness,
                modifier = horizontal,
            )
        }
        item {
            Text(
                text = stringResource(R.string.fuel_meals_title),
                style = MaterialTheme.typography.titleLarge,
                color = LocalEqColors.current.ink,
                modifier = horizontal,
            )
        }
        if (meals.isEmpty()) {
            item { EmptyMealsCard(modifier = horizontal) }
        } else {
            items(meals.reversed(), key = { it.id }) { meal ->
                MealCard(meal = meal, modifier = horizontal.testTag("fuel_meal_card"))
            }
        }
        if (meals.isNotEmpty()) {
            item {
                val fiberTotal = meals.sumOf { it.fiberG }
                val micros = meals
                    .flatMap { meal -> meal.micronutrients.entries }
                    .groupBy({ it.key }, { it.value })
                    .mapValues { entry -> entry.value.sum() }
                    .entries
                    .sortedByDescending { it.value }
                    .take(5)
                Column(
                    modifier = horizontal
                        .fillMaxWidth()
                        .eqPanelSurface(shape = RoundedCornerShape(24.dp))
                        .padding(EqSpacing.m)
                        .testTag("fuel_nutrients_card"),
                    verticalArrangement = Arrangement.spacedBy(EqSpacing.xs),
                ) {
                    Text(
                        text = stringResource(R.string.fuel_nutrients_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = LocalEqColors.current.ink,
                    )
                    Text(
                        text = stringResource(R.string.fuel_fiber_total, fiberTotal.roundToInt()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalEqColors.current.ink,
                    )
                    Text(
                        text = if (micros.isEmpty()) {
                            stringResource(R.string.fuel_micros_empty)
                        } else {
                            micros.joinToString("  ·  ") { (key, value) ->
                                "${key.replace('_', ' ')} ${String.format(Locale.US, "%.1f", value)}"
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalEqColors.current.secondaryText,
                        modifier = Modifier.testTag("fuel_micronutrients"),
                    )
                }
            }
        }
        item {
            Text(
                text = stringResource(R.string.fuel_insights_day_title),
                style = MaterialTheme.typography.titleLarge,
                color = LocalEqColors.current.ink,
                modifier = horizontal,
            )
        }
        item {
            if (wellness.lastInsight.isBlank()) {
                EmptyInsightCard(modifier = horizontal.testTag("fuel_insight_card"))
            } else {
                InsightCard(
                    title = stringResource(R.string.today_insight_title),
                    body = wellness.lastInsight,
                    actionLabel = stringResource(R.string.ai_meal_button),
                    onAction = {},
                    modifier = horizontal.testTag("fuel_insight_card"),
                )
            }
        }
        if (onOpenBalance != null) {
            item {
                Row(
                    modifier = horizontal
                        .fillMaxWidth()
                        .eqPanelSurface(
                            shape = RoundedCornerShape(24.dp),
                        ).padding(EqSpacing.m),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.balance_open),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = LocalEqColors.current.ink,
                        modifier = Modifier.weight(1f),
                    )
                    PillChip(
                        text = stringResource(R.string.common_open),
                        onClick = onOpenBalance,
                        modifier = Modifier.testTag("fuel_open_balance"),
                    )
                }
            }
        }
    }
}

@Composable
private fun WaterCard(
    waterMl: Int,
    waterGoalMl: Int,
    onAdd: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val shape = RoundedCornerShape(28.dp)
    val fraction = if (waterGoalMl > 0) waterMl.toFloat() / waterGoalMl else 0f
    Box(
        modifier = modifier
            .fillMaxWidth()
            .eqPanelSurface(shape = shape)
            .clip(shape)
            .padding(EqSpacing.m),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(EqSpacing.m)) {
            WaterGlass(
                level = fraction.coerceIn(0f, 1f),
                size = 88.dp,
                content = {
                    Text(
                        text = String.format(Locale.US, "%.1f L", waterMl / 1000f),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.ink,
                    )
                },
            )
            Column(verticalArrangement = Arrangement.spacedBy(EqSpacing.xxs)) {
                Text(
                    stringResource(R.string.fuel_water_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.ink,
                )
                Text(
                    text = stringResource(R.string.fuel_water_goal_fmt, waterMl / 1000f, waterGoalMl / 1000f),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                )
                Spacer(modifier = Modifier.height(EqSpacing.xxs))
                Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
                    PillChip(text = stringResource(R.string.quick_log_remove_250), onClick = { onAdd(-250) })
                    PillChip(text = stringResource(R.string.fuel_water_add_250), onClick = { onAdd(250) })
                    PillChip(text = stringResource(R.string.fuel_water_add_500), onClick = { onAdd(500) })
                }
            }
        }
    }
}

@Composable
private fun EmptyInsightCard(modifier: Modifier = Modifier) {
    val colors = LocalEqColors.current
    Column(
        modifier = modifier.fillMaxWidth().eqPanelSurface(shape = RoundedCornerShape(24.dp)).padding(EqSpacing.m),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.xxs),
    ) {
        Text(
            stringResource(R.string.today_insight_empty_title),
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
        )
        Text(
            "Analyze a meal photo above to get your first insight.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText,
        )
    }
}

@Composable
private fun EmptyMealsCard(modifier: Modifier = Modifier) {
    val colors = LocalEqColors.current
    Column(
        modifier = modifier.fillMaxWidth().eqPanelSurface(shape = RoundedCornerShape(24.dp)).padding(EqSpacing.m),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.xxs),
    ) {
        Text(
            stringResource(R.string.meal_empty_title),
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
        )
        Text(
            stringResource(R.string.meal_empty_body),
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText,
        )
    }
}

@Composable
private fun MealCard(
    meal: MealEntry,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val accent = when (meal.mealType) {
        "breakfast" -> colors.data.carbs.deep
        "lunch" -> colors.data.positive.deep
        "dinner" -> colors.data.protein.deep
        else -> colors.data.sleep.deep
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .eqPanelSurface(
                shape = RoundedCornerShape(24.dp),
            ).clip(RoundedCornerShape(24.dp))
            .padding(EqSpacing.m),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(EqSpacing.s)) {
            MealOrb(accent = accent)
            Column(modifier = Modifier.weight(1f)) {
                Text(meal.title, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                Text(
                    text = "${meal.mealType.replaceFirstChar { it.uppercase() }}, ${meal.kcal} kcal",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                )
            }
        }
        Spacer(modifier = Modifier.height(EqSpacing.s))
        Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
            MacroPill("${meal.proteinG.roundToInt()} g protein")
            MacroPill("${meal.carbsG.roundToInt()} g carbs")
            MacroPill("${meal.fatG.roundToInt()} g fat")
        }
    }
}

@Composable
private fun MealOrb(accent: Color) {
    Canvas(modifier = Modifier.size(44.dp)) {
        val radius = size.minDimension / 2f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.65f), accent, lerp(accent, Color.Black, 0.12f)),
                center = Offset(size.width * 0.34f, size.height * 0.28f),
                radius = radius * 1.9f,
            ),
            radius = radius,
            center = center,
        )
    }
}

@Composable
private fun MacroPill(text: String) {
    val colors = LocalEqColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(colors.chip)
            .padding(horizontal = EqSpacing.s, vertical = 5.dp),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
    }
}
