@file:Suppress("LongMethod")

package com.equilux.app.feature.today

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.app.feature.move.StepsMonthDeckCard
import com.equilux.app.profile.rememberProfilePhotoBitmap
import com.equilux.core.design.components.EqBottomSheet
import com.equilux.core.design.components.EqIcon
import com.equilux.core.design.components.HeroImageCard
import com.equilux.core.design.components.InsightCard
import com.equilux.core.design.components.MiniStatTile
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.components.StadiumRingGauge
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.theme.tabular
import com.equilux.core.design.tokens.EqColors
import com.equilux.core.design.tokens.EqSizes
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.design.tokens.secondaryAccent
import com.equilux.core.domain.data.StepDay
import com.equilux.core.domain.data.TodayCards
import com.equilux.core.domain.data.TodayLayout
import com.equilux.core.domain.data.TodayMetrics
import com.equilux.core.domain.wellness.WellnessSnapshot
import java.text.NumberFormat
import java.time.LocalTime
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private data class MetricDisplay(
    val value: String,
    val label: String,
    val progress: Float,
    val color: Color,
)

@Composable
fun TodayScreen(
    state: TodayUiState,
    displayName: String,
    onOpenSettings: () -> Unit,
    onOpenMove: () -> Unit,
    onOpenFuel: () -> Unit,
    onOpenTrain: () -> Unit,
    modifier: Modifier = Modifier,
    layout: TodayLayout = TodayLayout(),
    calmLayout: Boolean = false,
    onUpdateLayout: ((TodayLayout) -> Unit)? = null,
    onToggleCalmLayout: ((Boolean) -> Unit)? = null,
    monthSteps: List<StepDay> = emptyList(),
    wellness: WellnessSnapshot = WellnessSnapshot(),
    onOpenCalendar: (() -> Unit)? = null,
) {
    var editing by rememberSaveable { mutableStateOf(false) }
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val horizontal = Modifier.padding(horizontal = EqSpacing.page)
    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("today_screen"),
        contentPadding = PaddingValues(bottom = EqSizes.bottomBarClearance + navBottom),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.m),
    ) {
        item(key = "header") {
            TodayHeader(
                displayName = displayName,
                onOpenSettings = onOpenSettings,
                onEditToday = onUpdateLayout?.let { { editing = true } },
            )
        }
        todayCards(
            state = state,
            layout = layout,
            calmLayout = calmLayout,
            horizontal = horizontal,
            onOpenFuel = onOpenFuel,
            onOpenMove = onOpenMove,
            onOpenTrain = onOpenTrain,
        )
        if (!calmLayout) {
            item(key = "month") {
                StepsMonthDeckCard(
                    stepGoal = state.stepGoal,
                    monthSteps = monthSteps,
                    wellness = wellness,
                    onOpenCalendar = onOpenCalendar,
                )
            }
        }
    }
    if (editing && onUpdateLayout != null) {
        EditTodaySheet(
            layout = layout,
            calmLayout = calmLayout,
            onUpdateLayout = onUpdateLayout,
            onToggleCalmLayout = onToggleCalmLayout,
            onDismiss = { editing = false },
        )
    }
}

private val CalmCards = setOf(TodayCards.STEPS, TodayCards.STATS, TodayCards.PLAN)

private fun LazyListScope.todayCards(
    state: TodayUiState,
    layout: TodayLayout,
    calmLayout: Boolean,
    horizontal: Modifier,
    onOpenFuel: () -> Unit,
    onOpenMove: () -> Unit,
    onOpenTrain: () -> Unit,
) {
    layout.visibleOrder().filter { cardId -> !calmLayout || cardId in CalmCards }.forEach { cardId ->
        when (cardId) {
            TodayCards.STEPS -> item(key = cardId) {
                TodayStepsItem(
                    state = state,
                    outerMetric = layout.outerRing,
                    innerMetric = layout.innerRing,
                    modifier = horizontal.fillMaxWidth().testTag("today_steps_card"),
                )
            }

            TodayCards.STATS -> item(key = cardId) {
                TodayStatTiles(state, layout, onOpenFuel, onOpenMove, onOpenTrain, horizontal.fillMaxWidth())
            }

            TodayCards.WEEK -> item(key = cardId) { TodayWeekInfographic(state, horizontal) }

            TodayCards.PLAN -> item(key = cardId) {
                TodayPlanItem(state, onOpenTrain, horizontal.testTag("today_plan_card"))
            }

            TodayCards.INSIGHT -> item(key = cardId) {
                TodayInsightItem(state, onOpenFuel, horizontal.testTag("today_insight_card"))
            }
        }
    }
}

@Composable
private fun EditTodaySheet(
    layout: TodayLayout,
    calmLayout: Boolean,
    onUpdateLayout: (TodayLayout) -> Unit,
    onToggleCalmLayout: ((Boolean) -> Unit)?,
    onDismiss: () -> Unit,
) {
    val colors = LocalEqColors.current
    EqBottomSheet(visible = true, onDismiss = onDismiss, title = stringResource(R.string.today_edit_title)) {
        Text(
            text = stringResource(R.string.today_edit_display_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText,
        )
        MetricSelectorRow(
            label = stringResource(R.string.today_edit_outer_ring),
            selected = layout.outerRing,
            onSelect = { onUpdateLayout(layout.copy(outerRing = it)) },
            tagPrefix = "edit_outer",
        )
        MetricSelectorRow(
            label = stringResource(R.string.today_edit_inner_ring),
            selected = layout.innerRing,
            onSelect = { onUpdateLayout(layout.copy(innerRing = it)) },
            tagPrefix = "edit_inner",
        )
        MetricSelectorRow(
            label = stringResource(R.string.today_edit_stat1),
            selected = layout.stat1,
            onSelect = { onUpdateLayout(layout.copy(stat1 = it)) },
            tagPrefix = "edit_stat1",
        )
        MetricSelectorRow(
            label = stringResource(R.string.today_edit_stat2),
            selected = layout.stat2,
            onSelect = { onUpdateLayout(layout.copy(stat2 = it)) },
            tagPrefix = "edit_stat2",
        )
        MetricSelectorRow(
            label = stringResource(R.string.today_edit_stat3),
            selected = layout.stat3,
            onSelect = { onUpdateLayout(layout.copy(stat3 = it)) },
            tagPrefix = "edit_stat3",
        )
        if (onToggleCalmLayout != null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(EqSpacing.s),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.today_edit_calm),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.ink,
                    )
                    Text(
                        stringResource(R.string.today_edit_calm_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                    )
                }
                PillChip(
                    text = stringResource(if (calmLayout) R.string.common_on else R.string.common_off),
                    selected = calmLayout,
                    onClick = { onToggleCalmLayout(!calmLayout) },
                    modifier = Modifier.testTag("today_edit_calm"),
                )
            }
        }
        layout.order.forEachIndexed { index, cardId ->
            EditTodayRow(
                cardId = cardId,
                hidden = cardId in layout.hidden,
                canMoveUp = index > 0,
                canMoveDown = index < layout.order.lastIndex,
                onMoveUp = { onUpdateLayout(layout.move(cardId, -1)) },
                onMoveDown = { onUpdateLayout(layout.move(cardId, 1)) },
                onToggleHidden = { onUpdateLayout(layout.toggleHidden(cardId)) },
            )
        }
    }
}

@Composable
private fun MetricSelectorRow(
    label: String,
    selected: String,
    onSelect: (String) -> Unit,
    tagPrefix: String,
) {
    val colors = LocalEqColors.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = colors.ink)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
        ) {
            TodayMetrics.all.forEach { metric ->
                PillChip(
                    text = stringResource(metricLabelRes(metric)),
                    selected = selected == metric,
                    onClick = { onSelect(metric) },
                    modifier = Modifier.testTag("${tagPrefix}_${metric.lowercase()}"),
                )
            }
        }
    }
}

@Composable
private fun EditTodayRow(
    cardId: String,
    hidden: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggleHidden: () -> Unit,
) {
    val colors = LocalEqColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp).testTag("today_edit_$cardId"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = stringResource(todayCardTitle(cardId)),
            style = MaterialTheme.typography.bodyLarge,
            color = if (hidden) colors.secondaryText else colors.ink,
            modifier = Modifier.weight(1f),
        )
        SheetIconButton(EqIcons.ExpandLess, stringResource(R.string.today_edit_move_up), canMoveUp, onMoveUp)
        SheetIconButton(EqIcons.ExpandMore, stringResource(R.string.today_edit_move_down), canMoveDown, onMoveDown)
        SheetIconButton(
            icon = if (hidden) EqIcons.VisibilityOff else EqIcons.Visibility,
            contentDescription = stringResource(if (hidden) R.string.today_edit_show else R.string.today_edit_hide),
            enabled = true,
            onClick = onToggleHidden,
        )
    }
}

@Composable
private fun SheetIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick, enabled = enabled) {
        EqIcon(
            icon = icon,
            contentDescription = contentDescription,
            tint = LocalEqColors.current.ink.copy(alpha = if (enabled) 0.85f else 0.25f),
            size = 20.dp,
        )
    }
}

private fun todayCardTitle(cardId: String): Int =
    when (cardId) {
        TodayCards.STEPS -> R.string.today_card_steps
        TodayCards.STATS -> R.string.today_card_stats
        TodayCards.WEEK -> R.string.today_card_week
        TodayCards.PLAN -> R.string.today_card_plan
        else -> R.string.today_card_insight
    }

private fun metricLabelRes(metric: String): Int =
    when (metric) {
        TodayMetrics.STEPS -> R.string.today_metric_steps
        TodayMetrics.CALORIES -> R.string.today_metric_calories_eaten
        TodayMetrics.CALORIES_LEFT -> R.string.today_metric_calories_left
        TodayMetrics.SURPLUS -> R.string.today_metric_surplus
        TodayMetrics.PROTEIN -> R.string.fuel_protein
        TodayMetrics.CARBS -> R.string.fuel_carbs
        TodayMetrics.FAT -> R.string.fuel_fat
        TodayMetrics.WATER -> R.string.today_metric_water
        TodayMetrics.SLEEP -> R.string.today_metric_sleep
        else -> R.string.today_metric_workout
    }

@Composable
private fun TodayHeader(
    displayName: String,
    onOpenSettings: () -> Unit,
    onEditToday: (() -> Unit)? = null,
) {
    val colors = LocalEqColors.current
    val hour = remember { LocalTime.now().hour }
    val base = stringResource(
        when {
            hour < 12 -> R.string.greeting_morning
            hour < 17 -> R.string.greeting_afternoon
            else -> R.string.greeting_evening
        },
    )
    val name = displayName.trim()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = EqSpacing.page)
            .padding(top = EqSpacing.s, bottom = EqSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (name.isNotBlank()) {
                Text(text = base, style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText)
                Text(
                    text = name,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Text(
                    text = base,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.ink,
                )
                Text(
                    text = stringResource(R.string.today_tagline),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText,
                )
            }
        }
        if (onEditToday != null) {
            IconButton(onClick = onEditToday, modifier = Modifier.testTag("today_edit_button")) {
                EqIcon(
                    icon = EqIcons.Tune,
                    contentDescription = stringResource(R.string.today_edit),
                    tint = colors.ink.copy(alpha = 0.8f),
                    size = 21.dp,
                )
            }
        }
        TodayAvatar(onOpenSettings)
    }
}

@Composable
private fun TodayStepsItem(
    state: TodayUiState,
    outerMetric: String,
    innerMetric: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val outer = todayMetricDisplay(outerMetric, state)
    val inner = todayMetricDisplay(innerMetric, state)
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        StadiumRingGauge(
            progress = outer.progress.coerceIn(0f, 1f),
            secondaryProgress = inner.progress.coerceIn(0f, 1f),
            modifier = Modifier.fillMaxWidth(),
            color = outer.color,
            innerColor = inner.color,
            trackColor = colors.chip,
            innerTrackColor = colors.chip.copy(alpha = 0.85f),
            content = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = outer.value,
                        style = MaterialTheme.typography.displaySmall
                            .tabular()
                            .copy(fontWeight = FontWeight.Bold),
                        color = colors.ink,
                    )
                    Text(
                        text = outer.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.secondaryText,
                    )
                    Spacer(modifier = Modifier.height(EqSpacing.xs))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(colors.accentContainer)
                            .padding(horizontal = EqSpacing.s, vertical = 5.dp),
                    ) {
                        Text(
                            text = "${inner.value} ${inner.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onAccentContainer,
                        )
                    }
                }
            },
        )
        Spacer(modifier = Modifier.height(EqSpacing.xxs))
        Text(
            text = stringResource(
                R.string.today_steps_summary,
                state.distanceText,
                state.stepKcalText,
                (state.stepProgress * 100).roundToInt().coerceAtLeast(0),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText,
        )
        Spacer(modifier = Modifier.height(EqSpacing.s))
        TodayMacroStrip(state = state, modifier = Modifier.padding(horizontal = EqSpacing.xs))
    }
}

@Composable
private fun todayMetricDisplay(
    metric: String,
    state: TodayUiState,
): MetricDisplay {
    val colors = LocalEqColors.current
    return when (metric) {
        TodayMetrics.STEPS -> {
            MetricDisplay(
                NumberFormat.getIntegerInstance().format(state.steps),
                stringResource(R.string.today_metric_steps),
                state.stepProgress,
                colors.accent,
            )
        }

        TodayMetrics.CALORIES -> {
            MetricDisplay(
                NumberFormat.getIntegerInstance().format(state.caloriesEaten),
                stringResource(R.string.today_metric_calories_eaten),
                if (state.calorieGoal > 0) state.caloriesEaten.toFloat() / state.calorieGoal else 0f,
                secondaryAccent(colors),
            )
        }

        TodayMetrics.CALORIES_LEFT -> {
            MetricDisplay(
                NumberFormat.getIntegerInstance().format((state.calorieGoal - state.caloriesEaten).coerceAtLeast(0)),
                stringResource(R.string.today_metric_calories_left),
                if (state.calorieGoal > 0) state.caloriesEaten.toFloat() / state.calorieGoal else 0f,
                colors.accent,
            )
        }

        TodayMetrics.SURPLUS -> {
            val balance = state.dailyBalanceKcal
            MetricDisplay(
                "${NumberFormat.getIntegerInstance().format(abs(balance))} kcal",
                stringResource(
                    when {
                        balance > 20 -> R.string.today_metric_surplus
                        balance < -20 -> R.string.today_metric_deficit
                        else -> R.string.today_metric_balanced
                    },
                ),
                0.5f,
                if (balance < -20) colors.data.positive.deep else colors.data.warning.deep,
            )
        }

        TodayMetrics.PROTEIN -> {
            MetricDisplay(
                "${state.proteinCurrent.roundToInt()} g",
                stringResource(R.string.fuel_protein),
                if (state.proteinGoal > 0) state.proteinCurrent / state.proteinGoal else 0f,
                colors.data.protein.deep,
            )
        }

        TodayMetrics.CARBS -> {
            MetricDisplay(
                "${state.carbsCurrent.roundToInt()} g",
                stringResource(R.string.fuel_carbs),
                if (state.carbsGoal > 0) state.carbsCurrent / state.carbsGoal else 0f,
                colors.data.carbs.deep,
            )
        }

        TodayMetrics.FAT -> {
            MetricDisplay(
                "${state.fatCurrent.roundToInt()} g",
                stringResource(R.string.fuel_fat),
                if (state.fatGoal > 0) state.fatCurrent / state.fatGoal else 0f,
                colors.data.fat.deep,
            )
        }

        TodayMetrics.WATER -> {
            MetricDisplay(
                String.format(Locale.US, "%.1f L", state.waterLitres),
                stringResource(R.string.today_metric_water),
                if (state.waterGoalLitres > 0) state.waterLitres / state.waterGoalLitres else 0f,
                colors.data.water.deep,
            )
        }

        TodayMetrics.SLEEP -> {
            MetricDisplay(
                state.sleepText,
                stringResource(R.string.today_metric_sleep),
                0.75f,
                colors.data.sleep.deep,
            )
        }

        else -> {
            MetricDisplay(
                if (state.workoutLoggedToday) {
                    "${state.workoutMinutesToday} min"
                } else {
                    stringResource(
                        R.string.today_metric_workout_none,
                    )
                },
                stringResource(R.string.today_metric_workout),
                if (state.workoutLoggedToday) 1f else 0f,
                colors.data.positive.deep,
            )
        }
    }
}

@Composable
private fun TodayStatTiles(
    state: TodayUiState,
    layout: TodayLayout,
    onOpenFuel: () -> Unit,
    onOpenMove: () -> Unit,
    onOpenTrain: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val metrics = listOf(layout.stat1, layout.stat2, layout.stat3)
    Row(
        modifier = modifier.height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        metrics.forEachIndexed { index, metric ->
            val display = todayMetricDisplay(metric, state)
            val action = when (metric) {
                TodayMetrics.SURPLUS, TodayMetrics.WORKOUT -> onOpenTrain
                TodayMetrics.STEPS, TodayMetrics.SLEEP -> onOpenMove
                else -> onOpenFuel
            }
            MiniStatTile(
                value = display.value,
                label = display.label,
                valueColor = display.color,
                onClick = action,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("today_stat_${index + 1}_${metric.lowercase()}"),
            )
        }
    }
}

@Composable
private fun TodayPlanItem(
    state: TodayUiState,
    onOpenTrain: () -> Unit,
    modifier: Modifier,
) {
    HeroImageCard(
        title = state.planTitle,
        subtitle = state.planSubtitle,
        metricText = state.planMetric,
        progressText = state.planProgress,
        onClick = onOpenTrain,
        modifier = modifier,
    )
}

@Composable
private fun TodayInsightItem(
    state: TodayUiState,
    onOpenFuel: () -> Unit,
    modifier: Modifier,
) {
    InsightCard(
        title = state.insightTitle,
        body = state.insightBody,
        actionLabel = state.insightAction,
        onAction = onOpenFuel,
        modifier = modifier,
    )
}

@Composable
private fun TodayAvatar(onClick: () -> Unit) {
    val colors = LocalEqColors.current
    val photo = rememberProfilePhotoBitmap()
    val settingsLabel = stringResource(R.string.today_settings)
    IconButton(
        onClick = onClick,
        modifier = Modifier.testTag("today_avatar").semantics { contentDescription = settingsLabel },
    ) {
        Box(
            modifier = Modifier.size(38.dp).clip(CircleShape).background(colors.accentContainer),
            contentAlignment = Alignment.Center,
        ) {
            if (photo != null) {
                Image(
                    bitmap = photo,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                )
            } else {
                Icon(
                    imageVector = EqIcons.Person,
                    contentDescription = null,
                    tint = colors.onAccentContainer,
                    modifier = Modifier.size(EqSizes.iconMedium),
                )
            }
        }
    }
}
