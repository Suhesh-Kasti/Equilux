package com.equilux.app.feature.today

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.app.profile.rememberProfilePhotoBitmap
import com.equilux.core.design.components.EqBottomSheet
import com.equilux.core.design.components.EqDialog
import com.equilux.core.design.components.EqIcon
import com.equilux.core.design.components.HeroImageCard
import com.equilux.core.design.components.InsightCard
import com.equilux.core.design.components.MiniStatTile
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.components.StadiumRingGauge
import com.equilux.core.design.components.VerticalGradientSlider
import com.equilux.core.design.components.WeekActivityCard
import com.equilux.core.design.components.WeekBarEntry
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.scene.Companion
import com.equilux.core.design.scene.EqCompanionStyle
import com.equilux.core.design.scene.LumiMood
import com.equilux.core.design.theme.tabular
import com.equilux.core.design.tokens.EqSizes
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.design.tokens.secondaryAccent
import com.equilux.core.domain.data.TodayCards
import com.equilux.core.domain.data.TodayLayout
import com.equilux.core.domain.preferences.CompanionStyle
import java.text.NumberFormat
import java.time.LocalTime
import kotlin.math.max
import kotlin.math.roundToInt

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
    stepStreak: Int = 0,
    onUpdateStepGoal: ((Int) -> Unit)? = null,
) {
    val calorieGoal = rememberTodayCalorieGoalState(state)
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
            calorieGoal = calorieGoal,
            layout = layout,
            calmLayout = calmLayout,
            horizontal = horizontal,
            onOpenFuel = onOpenFuel,
            onOpenMove = onOpenMove,
            onOpenTrain = onOpenTrain,
            stepStreak = stepStreak,
            onUpdateStepGoal = onUpdateStepGoal,
        )
    }
    if (calorieGoal.showDialog) TodayCalorieDialogHost(calorieGoal)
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
    calorieGoal: TodayCalorieGoalState,
    layout: TodayLayout,
    calmLayout: Boolean,
    horizontal: Modifier,
    onOpenFuel: () -> Unit,
    onOpenMove: () -> Unit,
    onOpenTrain: () -> Unit,
    stepStreak: Int,
    onUpdateStepGoal: ((Int) -> Unit)?,
) {
    layout
        .visibleOrder()
        .filter { cardId -> !calmLayout || cardId in CalmCards }
        .forEach { cardId ->
            when (cardId) {
                TodayCards.STEPS -> item(key = cardId) {
                    TodayStepsItem(
                        state = state,
                        calorieGoal = calorieGoal,
                        stepStreak = stepStreak,
                        onUpdateStepGoal = onUpdateStepGoal,
                        modifier = horizontal.fillMaxWidth().testTag("today_steps_card"),
                    )
                }

                TodayCards.STATS -> item(key = cardId) {
                    TodayStatTiles(state, onOpenFuel, onOpenMove, horizontal.fillMaxWidth())
                }

                TodayCards.WEEK -> item(key = cardId) { TodayWeekItem(state, horizontal) }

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
            text = stringResource(R.string.today_edit_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText,
            modifier = Modifier.padding(bottom = EqSpacing.s),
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
    calorieGoal: TodayCalorieGoalState,
    stepStreak: Int,
    onUpdateStepGoal: ((Int) -> Unit)?,
    modifier: Modifier,
) {
    var goalEditorOpen by rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        StepsHero(
            state = state,
            calorieGoal = calorieGoal,
            ringLabel = todayCaloriePillText(calorieGoal),
            onManageRing = { calorieGoal.showDialog = true },
        )
        Row(
            modifier = Modifier.padding(top = EqSpacing.xs),
            horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PillChip(
                text = stringResource(R.string.today_step_goal_badge, state.stepGoal),
                onClick = onUpdateStepGoal?.let { { goalEditorOpen = true } },
                modifier = Modifier.testTag("today_step_goal_badge"),
            )
            if (stepStreak > 0) {
                PillChip(
                    text = stringResource(R.string.today_streak_badge, stepStreak),
                    selected = true,
                    modifier = Modifier.testTag("today_streak_badge"),
                )
            }
        }
    }
    if (goalEditorOpen && onUpdateStepGoal != null) {
        StepGoalEditorDialog(
            currentGoal = state.stepGoal,
            onDismiss = { goalEditorOpen = false },
            onSave = { goal ->
                onUpdateStepGoal(goal)
                goalEditorOpen = false
            },
        )
    }
}

@Composable
private fun StepGoalEditorDialog(
    currentGoal: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
) {
    var goal by rememberSaveable { mutableStateOf(currentGoal) }
    val colors = LocalEqColors.current
    EqDialog(
        visible = true,
        onDismiss = onDismiss,
        title = stringResource(R.string.today_goal_editor_title),
        confirmLabel = stringResource(R.string.today_goal_save),
        onConfirm = { onSave(goal) },
        dismissLabel = stringResource(R.string.common_cancel),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(EqSpacing.xs),
        ) {
            Text(
                text = stringResource(R.string.today_goal_editor_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
            VerticalGradientSlider(
                value = goal.toFloat(),
                onValueChange = { raw -> goal = ((raw / 100f).roundToInt() * 100).coerceIn(2000, 30000) },
                valueRange = 2000f..30000f,
                valueLabel = stringResource(R.string.onboarding_steps_value_fmt, goal),
                height = 150.dp,
            )
        }
    }
}

@Composable
private fun TodayWeekItem(
    state: TodayUiState,
    modifier: Modifier,
) {
    WeekActivityCard(
        title = stringResource(R.string.move_week_title),
        subtitle = stringResource(R.string.today_week_goal_progress, state.weekDaysMet, 7),
        entries = state.weekEntries,
        color = LocalEqColors.current.accent,
        modifier = modifier,
    )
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

@Composable
private fun StepsHero(
    state: TodayUiState,
    calorieGoal: TodayCalorieGoalState,
    ringLabel: String,
    onManageRing: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val stepsText = remember(state.steps) { NumberFormat.getIntegerInstance().format(state.steps) }
    val remaining = remember(state.steps, state.stepGoal) {
        NumberFormat.getIntegerInstance().format(max(0, state.stepGoal - state.steps))
    }
    val percent = (state.stepProgress * 100).roundToInt().coerceAtLeast(0)
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        StepsGaugeContent(
            stepsText = stepsText,
            remaining = remaining,
            progress = state.stepProgress,
            innerProgress = calorieGoal.progress(),
            innerColor = if (calorieGoal.isOver) colors.data.warning.deep else secondaryAccent(colors),
            colors = colors,
        )
        Spacer(modifier = Modifier.height(EqSpacing.xxs))
        Text(
            text = stringResource(R.string.today_steps_summary, state.distanceText, state.stepKcalText, percent),
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText,
        )
        Spacer(modifier = Modifier.height(EqSpacing.xs))
        CalorieStatusPill(
            text = ringLabel,
            isOver = calorieGoal.isOver,
            onClick = onManageRing,
            modifier = Modifier.testTag("today_ring_manage"),
        )
        Spacer(modifier = Modifier.height(EqSpacing.s))
        TodayMacroStrip(state = state, modifier = Modifier.padding(horizontal = EqSpacing.xs))
    }
}

@Composable
private fun StepsGaugeContent(
    stepsText: String,
    remaining: String,
    progress: Float,
    innerProgress: Float,
    innerColor: androidx.compose.ui.graphics.Color,
    colors: com.equilux.core.design.tokens.EqColors,
) {
    StadiumRingGauge(
        progress = progress,
        secondaryProgress = innerProgress,
        modifier = Modifier.fillMaxWidth(),
        color = colors.accent,
        innerColor = innerColor,
        trackColor = colors.chip,
        innerTrackColor = colors.chip.copy(alpha = 0.85f),
        content = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stepsText,
                    style = MaterialTheme.typography.displaySmall
                        .tabular()
                        .copy(fontWeight = FontWeight.Bold),
                    color = colors.ink,
                )
                Text(
                    text = stringResource(R.string.today_steps_label),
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
                        text = stringResource(R.string.today_steps_to_go, remaining),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onAccentContainer,
                    )
                }
            }
        },
    )
}

@Composable
private fun TodayStatTiles(
    state: TodayUiState,
    onOpenFuel: () -> Unit,
    onOpenMove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val calories = remember(state.caloriesEaten) { NumberFormat.getIntegerInstance().format(state.caloriesEaten) }
    Row(
        modifier = modifier.height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        MiniStatTile(
            value = calories,
            label = stringResource(R.string.today_fuel_unit),
            onClick = onOpenFuel,
            modifier = Modifier.weight(1f).fillMaxHeight().testTag("today_fuel_card"),
        )
        MiniStatTile(
            value = String.format(java.util.Locale.US, "%.1f L", state.waterLitres),
            label = stringResource(R.string.today_water_unit),
            valueColor = colors.data.water.deep,
            modifier = Modifier.weight(1f).fillMaxHeight().testTag("today_water_card"),
        )
        MiniStatTile(
            value = state.sleepText,
            label = stringResource(R.string.today_sleep_score),
            valueColor = colors.data.sleep.deep,
            valueStyle = MaterialTheme.typography.titleMedium
                .tabular()
                .copy(fontWeight = FontWeight.Bold),
            onClick = onOpenMove,
            modifier = Modifier.weight(1f).fillMaxHeight().testTag("today_sleep_card"),
        )
    }
}
