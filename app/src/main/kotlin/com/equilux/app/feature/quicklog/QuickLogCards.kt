package com.equilux.app.feature.quicklog

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.design.components.EqDialog
import com.equilux.core.design.components.EqIcon
import com.equilux.core.design.components.pressScale
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.theme.tabular
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.design.tokens.LocalEqMotion

private const val WATER_GOAL_ML = 2500f

@Composable
fun WaterQuickCard(
    waterMl: Int,
    onAdd: (Int) -> Unit,
) {
    val colors = LocalEqColors.current
    val shape = RoundedCornerShape(26.dp)
    val target = (waterMl.toFloat() / WATER_GOAL_ML).coerceIn(0f, 1f)
    val animated by animateFloatAsState(target, LocalEqMotion.current.smooth(), label = "quickWaterFill")
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .eqPanelSurface(shape = shape)
            .clip(shape)
            .padding(EqSpacing.m),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        WaterQuickHeader(waterMl)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(50))
                .background(colors.chip),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated)
                    .height(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                colors.data.water.deep
                                    .copy(alpha = 0.55f),
                                colors.data.water.deep,
                            ),
                        ),
                    ),
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
            WaterQuickButton(stringResource(R.string.quick_log_remove_250), { onAdd(-250) }, Modifier.weight(1f))
            WaterQuickButton(stringResource(R.string.quick_log_add_250), { onAdd(250) }, Modifier.weight(1f))
            WaterQuickButton(stringResource(R.string.quick_log_add_500), { onAdd(500) }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun WaterQuickHeader(waterMl: Int) {
    val colors = LocalEqColors.current
    val water = colors.data.water
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(EqSpacing.s)) {
        Box(
            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(water.fill),
            contentAlignment = Alignment.Center,
        ) {
            EqIcon(icon = EqIcons.WaterDropFilled, contentDescription = null, tint = water.deep, size = 22.dp)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.quick_log_water_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink,
            )
            Text(
                text = stringResource(R.string.quick_log_water_amount, waterMl / 1000f),
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = colors.secondaryText,
            )
        }
        Text(
            text = stringResource(R.string.quick_log_water_goal),
            style = MaterialTheme.typography.labelSmall,
            color = colors.secondaryText,
        )
    }
}

@Composable
private fun WaterQuickButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val water = colors.data.water
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(16.dp)
    val fill = if (colors.isDark) water.deep.copy(alpha = 0.30f) else water.fill.copy(alpha = 0.72f)
    val textColor = if (colors.isDark) Color.White else water.deep
    Box(
        modifier = modifier
            .pressScale(interaction)
            .height(44.dp)
            .clip(shape)
            .background(fill)
            .clickable(interactionSource = interaction, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = textColor,
            textAlign = TextAlign.Center,
        )
    }
}

internal data class PinnedFoodItem(
    val id: String,
    val nameRes: Int,
    val kcal: Int,
    val protein: Int,
)

internal val PinnedFoodSamples = listOf(
    PinnedFoodItem("egg", R.string.pinned_food_egg, 78, 6),
    PinnedFoodItem("curd", R.string.pinned_food_curd, 98, 8),
    PinnedFoodItem("oats", R.string.pinned_food_oats, 150, 6),
    PinnedFoodItem("banana", R.string.pinned_food_banana, 105, 1),
)

@Composable
fun PinnedFoodEntryCard(
    pinnedCount: Int,
    selectedCount: Int,
    onClick: () -> Unit,
) {
    val colors = LocalEqColors.current
    val shape = RoundedCornerShape(24.dp)
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction, pressedScale = 0.98f)
            .eqPanelSurface(shape = shape)
            .clip(shape)
            .clickable(interactionSource = interaction, role = Role.Button, onClick = onClick)
            .padding(horizontal = EqSpacing.m, vertical = EqSpacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(colors.data.positive.fill),
            contentAlignment = Alignment.Center,
        ) {
            EqIcon(icon = EqIcons.Favorite, contentDescription = null, tint = colors.data.positive.deep, size = 21.dp)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.quick_log_pinned_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink,
            )
            Text(
                text = if (selectedCount > 0) {
                    stringResource(R.string.quick_log_pinned_selected, selectedCount.toString())
                } else {
                    pluralStringResource(R.plurals.quick_log_pinned_summary_many, pinnedCount, pinnedCount)
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
        }
        EqIcon(icon = EqIcons.ChevronRight, contentDescription = null, tint = colors.secondaryText, size = 18.dp)
    }
}

@Composable
fun PinnedFoodsDialog(
    counts: List<Int>,
    onChange: (Int, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalEqColors.current
    EqDialog(
        visible = true,
        onDismiss = onDismiss,
        title = stringResource(R.string.quick_log_pinned_title),
        text = stringResource(R.string.quick_log_pinned_dialog_text),
        confirmLabel = stringResource(R.string.common_done),
        onConfirm = onDismiss,
        dismissLabel = stringResource(R.string.common_cancel),
    ) {
        Text(
            text = stringResource(R.string.quick_log_pinned_usual_title),
            style = MaterialTheme.typography.labelLarge,
            color = colors.secondaryText,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(EqSpacing.xs),
        ) {
            PinnedFoodSamples.forEachIndexed { index, item ->
                PinnedUsualRow(
                    item = item,
                    count = counts.getOrElse(index) { 0 },
                    onChange = { next -> onChange(index, next) },
                )
            }
        }
        Text(
            text = stringResource(R.string.quick_log_pinned_hint),
            style = MaterialTheme.typography.labelSmall,
            color = colors.secondaryText,
        )
        Text(
            text = stringResource(R.string.quick_log_pinned_add_hint),
            style = MaterialTheme.typography.labelSmall,
            color = colors.secondaryText,
        )
    }
}

@Composable
private fun PinnedUsualRow(
    item: PinnedFoodItem,
    count: Int,
    onChange: (Int) -> Unit,
) {
    val colors = LocalEqColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.chip.copy(alpha = 0.55f))
            .clickable(role = Role.Button) { if (count < 9) onChange(count + 1) }
            .padding(horizontal = EqSpacing.s, vertical = EqSpacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Box(
            modifier = Modifier.size(36.dp).clip(CircleShape).background(colors.data.positive.fill),
            contentAlignment = Alignment.Center,
        ) {
            EqIcon(icon = EqIcons.Fuel, contentDescription = null, tint = colors.data.positive.deep, size = 18.dp)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = stringResource(item.nameRes), style = MaterialTheme.typography.titleMedium, color = colors.ink)
            Text(
                text = stringResource(
                    R.string.quick_log_pinned_egg_macros,
                    (count * item.kcal).toString(),
                    (count * item.protein).toString(),
                ),
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = colors.secondaryText,
            )
        }
        PortionButton(label = "-", onClick = { if (count > 0) onChange(count - 1) })
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleMedium
                .tabular()
                .copy(fontWeight = FontWeight.Bold),
            color = colors.ink,
        )
        PortionButton(label = "+", onClick = { if (count < 9) onChange(count + 1) })
    }
}

@Composable
private fun PortionButton(
    label: String,
    onClick: () -> Unit,
) {
    val colors = LocalEqColors.current
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .pressScale(interaction, pressedScale = 0.9f)
            .size(36.dp)
            .clip(shape)
            .background(colors.chip)
            .clickable(interactionSource = interaction, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
    }
}
