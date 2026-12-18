package com.equilux.app.feature.designlab

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.design.components.EmptyState
import com.equilux.core.design.components.EqCard
import com.equilux.core.design.components.EqCardStyle
import com.equilux.core.design.components.EqDivider
import com.equilux.core.design.components.EqProgressDots
import com.equilux.core.design.components.EstimateBadge
import com.equilux.core.design.components.GoalBadge
import com.equilux.core.design.components.GroupedList
import com.equilux.core.design.components.HeroImageCard
import com.equilux.core.design.components.InsightCard
import com.equilux.core.design.components.MacroBarItem
import com.equilux.core.design.components.MacroBars
import com.equilux.core.design.components.MultiRing
import com.equilux.core.design.components.MuscleChip
import com.equilux.core.design.components.NutrientRow
import com.equilux.core.design.components.OutlinePillButton
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.components.PillPreview
import com.equilux.core.design.components.PrimaryPillButton
import com.equilux.core.design.components.ProgressStepBar
import com.equilux.core.design.components.RingGauge
import com.equilux.core.design.components.RingSpec
import com.equilux.core.design.components.SegmentedControl
import com.equilux.core.design.components.SettingRow
import com.equilux.core.design.components.StatNumber
import com.equilux.core.design.components.StickerBadge
import com.equilux.core.design.components.SyncChip
import com.equilux.core.design.components.SyncState
import com.equilux.core.design.components.WaterGlass
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.theme.tabular
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors

@Composable
fun CardsShowcase(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(EqSpacing.m)) {
        BasicCards()
        BadgesCard()
        HeroImageCard(
            title = stringResource(R.string.today_plan_title),
            subtitle = stringResource(R.string.today_plan_subtitle),
            metricText = stringResource(R.string.today_plan_metric),
            progressText = stringResource(R.string.today_plan_progress),
            modifier = Modifier.fillMaxWidth(),
        )
        InsightCard(
            title = stringResource(R.string.today_insight_title),
            body = stringResource(R.string.today_insight_body),
            actionLabel = stringResource(R.string.today_insight_action),
            onAction = {},
            modifier = Modifier.fillMaxWidth(),
        )
        EmptyCard()
    }
}

@Composable
private fun BasicCards() {
    val colors = LocalEqColors.current
    EqCard(modifier = Modifier.fillMaxWidth(), style = EqCardStyle.STANDARD) {
        Text(
            text = stringResource(R.string.today_plan_title),
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
        )
        Text(
            text = stringResource(R.string.today_plan_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText,
        )
    }
    EqCard(modifier = Modifier.fillMaxWidth(), style = EqCardStyle.FLAT) {
        Text(
            text = stringResource(R.string.today_plans_flat_card),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.secondaryText,
        )
    }
}

@Composable
private fun BadgesCard() {
    EqCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EstimateBadge()
            GoalBadge(progressPercent = 72, text = stringResource(R.string.today_goal_percent, 72))
            SyncChip(state = SyncState.SYNCED)
            SyncChip(state = SyncState.SYNCING)
            SyncChip(state = SyncState.OFFLINE)
            SyncChip(state = SyncState.NEEDS_SIGN_IN)
        }
        Spacer(modifier = Modifier.height(EqSpacing.s))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
        ) {
            StickerBadge(label = stringResource(R.string.train_history_push), icon = EqIcons.Fire)
            StickerBadge(
                label = stringResource(R.string.settings_app_lock_row),
                icon = EqIcons.Lock,
                unlocked = false,
            )
        }
    }
}

@Composable
private fun EmptyCard() {
    EqCard(modifier = Modifier.fillMaxWidth()) {
        EmptyState(
            icon = EqIcons.Sleep,
            title = stringResource(R.string.today_sleep_title),
            message = stringResource(R.string.today_sleep_subtitle),
            actionLabel = stringResource(R.string.common_confirm),
            onAction = {},
        )
    }
}

@Composable
fun ProgressShowcase(modifier: Modifier = Modifier) {
    val colors = LocalEqColors.current
    val percent = stringResource(R.string.today_goal_percent, 72)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(EqSpacing.m)) {
        RingsCard(colors, percent)
        MacroCard(colors)
        StatusCard(colors)
    }
}

@Composable
private fun RingsCard(
    colors: com.equilux.core.design.tokens.EqColors,
    percent: String,
) {
    val data = colors.data
    EqCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(EqSpacing.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RingGauge(
                progress = 0.72f,
                size = 112.dp,
                stroke = 10.dp,
                content = {
                    Text(
                        text = percent,
                        style = MaterialTheme.typography.labelLarge.tabular(),
                        color = colors.ink,
                    )
                },
            )
            MultiRing(
                rings = listOf(
                    RingSpec(0.72f, data.steps.deep, data.steps.fill),
                    RingSpec(0.55f, data.water.deep, data.water.fill),
                    RingSpec(0.4f, data.sleep.deep, data.sleep.fill),
                ),
                size = 112.dp,
                stroke = 9.dp,
                gap = 4.dp,
                content = {
                    Icon(
                        imageVector = EqIcons.Favorite,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(EqSpacing.l),
                    )
                },
            )
            WaterGlass(
                level = 0.62f,
                size = 100.dp,
                content = {
                    Text(
                        text = percent,
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = colors.ink,
                    )
                },
            )
        }
    }
}

@Composable
private fun MacroCard(colors: com.equilux.core.design.tokens.EqColors) {
    val data = colors.data
    EqCard(modifier = Modifier.fillMaxWidth()) {
        MacroBars(
            items = listOf(
                MacroBarItem(
                    label = stringResource(R.string.fuel_protein),
                    valueText = stringResource(R.string.fuel_protein_value),
                    fraction = 92f / 140f,
                    pair = data.protein,
                ),
                MacroBarItem(
                    label = stringResource(R.string.fuel_carbs),
                    valueText = stringResource(R.string.fuel_carbs_value),
                    fraction = 160f / 240f,
                    pair = data.carbs,
                ),
                MacroBarItem(
                    label = stringResource(R.string.fuel_fat),
                    valueText = stringResource(R.string.fuel_fat_value),
                    fraction = 48f / 70f,
                    pair = data.fat,
                ),
            ),
        )
        Spacer(modifier = Modifier.height(EqSpacing.m))
        NutrientRow(
            name = stringResource(R.string.fuel_fiber),
            value = stringResource(R.string.fuel_fiber_value),
            fraction = 22f / 30f,
            pair = data.fiber,
        )
    }
}

@Composable
private fun StatusCard(colors: com.equilux.core.design.tokens.EqColors) {
    EqCard(modifier = Modifier.fillMaxWidth()) {
        ProgressStepBar(current = 2, total = 5)
        Spacer(modifier = Modifier.height(EqSpacing.m))
        StatNumber(
            value = stringResource(R.string.today_sleep_value),
            label = stringResource(R.string.today_sleep_subtitle),
            style = MaterialTheme.typography.headlineMedium,
            color = colors.ink,
        )
        Spacer(modifier = Modifier.height(EqSpacing.s))
        PillPreview(
            pillText = stringResource(R.string.today_sleep_score),
            caption = stringResource(R.string.today_sleep_title),
        )
    }
}

@Composable
fun ControlsShowcase(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(EqSpacing.m)) {
        ChipsCard()
        GroupedListExample()
    }
}

@Composable
private fun ChipsCard() {
    var chipSelected by rememberSaveable { mutableStateOf(true) }
    var segment by rememberSaveable { mutableIntStateOf(0) }
    var muscleSelected by rememberSaveable { mutableStateOf(true) }
    EqCard(modifier = Modifier.fillMaxWidth()) {
        PillChipRow(chipSelected, onChipClicked = { chipSelected = !chipSelected })
        Spacer(modifier = Modifier.height(EqSpacing.s))
        SegmentedControl(
            options = listOf(
                stringResource(R.string.theme_system),
                stringResource(R.string.theme_light),
                stringResource(R.string.theme_dark),
            ),
            selectedIndex = segment,
            onSelect = { segment = it },
            modifier = Modifier.testTag("design_lab_segmented"),
        )
        Spacer(modifier = Modifier.height(EqSpacing.s))
        Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
            PrimaryPillButton(text = stringResource(R.string.common_confirm), onClick = {})
            OutlinePillButton(text = stringResource(R.string.common_cancel), onClick = {})
        }
        Spacer(modifier = Modifier.height(EqSpacing.s))
        MuscleChipRow(muscleSelected, onMuscleClicked = { muscleSelected = !muscleSelected })
        Spacer(modifier = Modifier.height(EqSpacing.s))
        EqProgressDots(current = 2, total = 5)
    }
}

@Composable
private fun PillChipRow(
    chipSelected: Boolean,
    onChipClicked: () -> Unit,
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        PillChip(
            text = stringResource(R.string.fuel_fiber),
            selected = chipSelected,
            leadingIcon = EqIcons.Add,
            onClick = onChipClicked,
        )
        PillChip(text = stringResource(R.string.fuel_protein), onClick = {})
        PillChip(text = stringResource(R.string.fuel_carbs))
    }
}

@Composable
private fun MuscleChipRow(
    selected: Boolean,
    onMuscleClicked: () -> Unit,
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        MuscleChip(
            label = stringResource(R.string.train_muscle_chest),
            selected = selected,
            onClick = onMuscleClicked,
        )
        MuscleChip(label = stringResource(R.string.train_muscle_back))
        MuscleChip(label = stringResource(R.string.train_muscle_legs), selected = true)
    }
}

@Composable
private fun GroupedListExample() {
    val colors = LocalEqColors.current
    GroupedList(title = stringResource(R.string.today_sleep_title)) {
        SettingRow(
            title = stringResource(R.string.settings_calm),
            subtitle = stringResource(R.string.settings_calm_subtitle),
            icon = EqIcons.Animation,
        )
        EqDivider()
        SettingRow(
            title = stringResource(R.string.settings_pure_black),
            subtitle = stringResource(R.string.settings_pure_black_subtitle),
            icon = EqIcons.DarkMode,
            trailing = {
                Icon(
                    imageVector = EqIcons.ChevronRight,
                    contentDescription = null,
                    tint = colors.secondaryText,
                    modifier = Modifier.size(EqSpacing.l),
                )
            },
            onClick = {},
        )
    }
}
