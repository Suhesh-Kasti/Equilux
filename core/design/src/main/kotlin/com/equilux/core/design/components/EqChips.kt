package com.equilux.core.design.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.surface.LocalEffectiveSurfaceStyle
import com.equilux.core.design.surface.eqGlassSurface
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.theme.EqSurfaceStyle
import com.equilux.core.design.tokens.EqRadii
import com.equilux.core.design.tokens.EqSizes
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.design.tokens.LocalEqMotion

private val PillShape = RoundedCornerShape(50)

@Composable
fun PillChip(
    text: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    leadingIcon: ImageVector? = null,
) {
    val colors = LocalEqColors.current
    val background by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.surfaceElevated,
        label = "pillChipBackground",
    )
    val foreground by animateColorAsState(
        targetValue = if (selected) colors.onAccent else colors.ink,
        label = "pillChipForeground",
    )
    val interaction = remember { MutableInteractionSource() }
    val clickModifier = if (onClick != null) {
        Modifier.clickable(interactionSource = interaction, role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }
    Row(
        modifier = modifier
            .heightIn(min = 42.dp)
            .pressScale(interaction)
            .clip(PillShape)
            .background(background)
            .border(
                width = 1.dp,
                color = if (selected) colors.accent.copy(alpha = 0.35f) else colors.hairline,
                shape = PillShape,
            ).then(clickModifier)
            .padding(horizontal = EqSpacing.m, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = foreground,
                modifier = Modifier.size(EqSizes.iconSmall),
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = foreground,
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
    }
}

@Composable
fun PrimaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    val colors = LocalEqColors.current
    val shape = PillShape
    val background = if (enabled) colors.accent else colors.chip
    val foreground = if (enabled) colors.onAccent else colors.secondaryText
    val glowModifier = if (enabled) {
        Modifier.shadow(
            elevation = 16.dp,
            shape = shape,
            clip = false,
            ambientColor = colors.accent.copy(alpha = 0.32f),
            spotColor = colors.accent.copy(alpha = 0.32f),
        )
    } else {
        Modifier
    }
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .height(EqSizes.primaryButtonHeight)
            .pressScale(interaction)
            .then(glowModifier)
            .clip(shape)
            .background(background)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.foundation.LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ).padding(horizontal = EqSpacing.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = foreground,
                modifier = Modifier.size(EqSizes.iconMedium),
            )
            Box(modifier = Modifier.width(EqSpacing.xs))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = foreground,
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
        )
    }
}

@Composable
fun OutlinePillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
) {
    val colors = LocalEqColors.current
    Row(
        modifier = modifier
            .height(EqSizes.primaryButtonHeight)
            .clip(PillShape)
            .border(1.5.dp, colors.ink.copy(alpha = 0.18f), PillShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = EqSpacing.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = colors.ink,
                modifier = Modifier.size(EqSizes.iconMedium),
            )
            Box(modifier = Modifier.width(EqSpacing.xs))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = colors.ink,
        )
    }
}

@Composable
fun SegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    glass: Boolean = false,
) {
    val colors = LocalEqColors.current
    val motion = LocalEqMotion.current
    val style = LocalEffectiveSurfaceStyle.current
    val glassStyle = glass && style != EqSurfaceStyle.MATERIAL
    val trackModifier = if (glassStyle) {
        Modifier.eqGlassSurface(shape = PillShape, lens = false, elevated = false, tint = colors.chip)
    } else {
        Modifier.background(colors.chip)
    }
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(EqSizes.pillHeight)
            .clip(PillShape)
            .then(trackModifier)
            .padding(4.dp),
    ) {
        val count = options.size.coerceAtLeast(1)
        val segmentWidth = maxWidth / count
        val thumbX by animateDpAsState(
            targetValue = segmentWidth * selectedIndex.coerceIn(0, count - 1),
            animationSpec = motion.snappy(),
            label = "segmentedThumb",
        )
        Box(
            modifier = Modifier
                .offset { IntOffset(thumbX.roundToPx(), 0) }
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(PillShape)
                .background(
                    if (glassStyle) {
                        val alpha = when (style) {
                            EqSurfaceStyle.LIQUID -> if (colors.isDark) 0.42f else 0.58f
                            else -> if (colors.isDark) 0.72f else 0.86f
                        }
                        colors.card.copy(alpha = alpha)
                    } else {
                        colors.card
                    },
                ),
        )
        Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
            options.forEachIndexed { index, label ->
                SegmentLabel(
                    label = label,
                    selected = index == selectedIndex,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    onClick = { onSelect(index) },
                )
            }
        }
    }
}

@Composable
private fun RowScope.SegmentLabel(
    label: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = LocalEqColors.current
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier.selectable(
            selected = selected,
            interactionSource = interactionSource,
            indication = null,
            role = Role.Tab,
            onClick = onClick,
        ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.ink else colors.ink.copy(alpha = 0.62f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
fun GoalBadge(
    progressPercent: Int,
    modifier: Modifier = Modifier,
    text: String? = null,
) {
    val colors = LocalEqColors.current
    Row(
        modifier = modifier
            .clip(PillShape)
            .background(colors.accentContainer)
            .padding(horizontal = EqSpacing.s, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = EqIcons.Bolt,
            contentDescription = null,
            tint = colors.onAccentContainer,
            modifier = Modifier.size(EqSizes.iconSmall),
        )
        Text(
            text = text ?: "${progressPercent.coerceAtLeast(0)}% of goal",
            style = MaterialTheme.typography.labelMedium,
            color = colors.onAccentContainer,
        )
    }
}

@Composable
fun MuscleChip(
    label: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = LocalEqColors.current
    val style = LocalEffectiveSurfaceStyle.current
    val background by animateColorAsState(
        targetValue = if (selected) colors.accentContainer else colors.chip,
        label = "muscleChipBackground",
    )
    val foreground by animateColorAsState(
        targetValue = if (selected) colors.onAccentContainer else colors.secondaryText,
        label = "muscleChipForeground",
    )
    val clickModifier = if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
    val surfaceModifier = if (!selected && style != EqSurfaceStyle.MATERIAL) {
        Modifier.eqPanelSurface(shape = PillShape, elevated = false, tint = colors.chip, lens = false)
    } else {
        Modifier.background(background, PillShape)
    }
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(surfaceModifier)
            .clip(PillShape)
            .then(if (selected) Modifier.border(1.dp, colors.accent.copy(alpha = 0.3f), PillShape) else Modifier)
            .then(clickModifier)
            .padding(horizontal = EqSpacing.s, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = foreground,
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
        )
    }
}
