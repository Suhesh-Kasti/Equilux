package com.equilux.app.feature.quicklog

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.design.components.EqIcon
import com.equilux.core.design.components.PillChip
import com.equilux.core.design.components.pressScale
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.theme.tabular
import com.equilux.core.design.tokens.EqColorPair
import com.equilux.core.design.tokens.EqDataColors
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.design.tokens.LocalEqMotion
import com.equilux.core.domain.ids.Ids
import com.equilux.core.domain.wellness.WellnessSnapshot
import java.time.LocalDate

private data class QuickAction(
    val id: String,
    val titleRes: Int,
    val subtitleRes: Int,
    val icon: ImageVector,
    val colors: EqColorPair,
    val noteRes: Int,
)

@Composable
fun QuickLogSheetContent(
    modifier: Modifier = Modifier,
    wellness: WellnessSnapshot = WellnessSnapshot(),
    onUpdateWellness: (((WellnessSnapshot) -> WellnessSnapshot) -> Unit)? = null,
    onOpenBarcode: (() -> Unit)? = null,
    onOpenAiMeal: (() -> Unit)? = null,
) {
    val colors = LocalEqColors.current
    val actions = remember(colors) { quickActions(colors.data) }
    val today = remember { LocalDate.now().toString() }
    var waterMl by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(wellness.waterFor(today)) { waterMl = wellness.waterFor(today) }
    var noteRes by rememberSaveable { mutableStateOf<Int?>(null) }
    Column(
        modifier = modifier.testTag("quick_log_content"),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        WaterQuickCard(
            waterMl = waterMl,
            onAdd = { amount ->
                waterMl = (waterMl + amount).coerceAtLeast(0)
                noteRes = null
                onUpdateWellness?.invoke { snapshot ->
                    val next = (snapshot.waterFor(today) + amount).coerceAtLeast(0)
                    snapshot.copy(
                        waterByDate = snapshot.waterByDate + (today to next),
                    )
                }
            },
        )
        LogSectionLabel(stringResource(R.string.quick_log_food_title))
        actions.forEach { action ->
            QuickActionRow(action = action, onClick = {
                when {
                    action.id == "barcode" && onOpenBarcode != null -> onOpenBarcode()
                    action.id == "food_entry" && onOpenAiMeal != null -> onOpenAiMeal()
                    else -> noteRes = action.noteRes
                }
            })
        }
        QuickLogNote(noteRes)
    }
}

@Composable
private fun LogSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = LocalEqColors.current.secondaryText,
        modifier = Modifier.padding(start = EqSpacing.xs, top = EqSpacing.xxs),
    )
}

private fun quickActions(data: EqDataColors): List<QuickAction> =
    listOf(
        QuickAction(
            id = "barcode",
            titleRes = R.string.quick_log_action_barcode,
            subtitleRes = R.string.quick_log_action_barcode_subtitle,
            icon = EqIcons.QrCodeScanner,
            colors = data.positive,
            noteRes = R.string.quick_log_note_barcode,
        ),
        QuickAction(
            id = "food_entry",
            titleRes = R.string.quick_log_action_food_entry,
            subtitleRes = R.string.quick_log_action_food_entry_subtitle,
            icon = EqIcons.EditNote,
            colors = data.protein,
            noteRes = R.string.quick_log_note_food_entry,
        ),
    )

@Composable
private fun QuickLogNote(noteRes: Int?) {
    val colors = LocalEqColors.current
    AnimatedVisibility(visible = noteRes != null, enter = fadeIn(), exit = fadeOut()) {
        val message = noteRes?.let { stringResource(it) }.orEmpty()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(colors.accentContainer)
                .padding(horizontal = EqSpacing.m, vertical = EqSpacing.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
        ) {
            EqIcon(icon = EqIcons.AutoAwesome, contentDescription = null, tint = colors.onAccentContainer, size = 18.dp)
            Text(text = message, style = MaterialTheme.typography.bodySmall, color = colors.onAccentContainer)
        }
    }
}

@Composable
private fun QuickActionRow(
    action: QuickAction,
    onClick: () -> Unit,
) {
    val colors = LocalEqColors.current
    val shape = RoundedCornerShape(22.dp)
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
            modifier = Modifier.size(42.dp).clip(CircleShape).background(action.colors.fill),
            contentAlignment = Alignment.Center,
        ) {
            EqIcon(icon = action.icon, contentDescription = null, tint = action.colors.deep, size = 21.dp)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(action.titleRes),
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink,
            )
            Text(
                text = stringResource(action.subtitleRes),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
        }
        EqIcon(icon = EqIcons.ChevronRight, contentDescription = null, tint = colors.secondaryText, size = 18.dp)
    }
}
