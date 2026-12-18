package com.equilux.core.design.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.equilux.core.design.R
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.surface.LocalEffectiveSurfaceStyle
import com.equilux.core.design.surface.eqGlassSurface
import com.equilux.core.design.theme.EqSurfaceStyle
import com.equilux.core.design.tokens.EqSizes
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.design.tokens.LocalEqMotion

@Composable
fun QuickLogButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean = false,
) {
    val motion = LocalEqMotion.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(if (pressed) 0.90f else 1f, motion.bouncy(), label = "quickLogScale")
    val rotation by animateFloatAsState(if (expanded) 45f else 0f, motion.snappy(), label = "quickLogRotation")
    val description = stringResource(R.string.design_quick_log)
    Box(
        modifier = modifier
            .size(EqSizes.quickLogButton)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            },
    ) {
        QuickLogOrbFace(
            rotation = rotation,
            interaction = interaction,
            description = description,
            onClick = onClick,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun QuickLogOrbFace(
    rotation: Float,
    interaction: MutableInteractionSource,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val top = lerp(colors.accent, Color.White, 0.36f)
    val bottom = lerp(colors.accent, Color.Black, 0.20f)
    Box(
        modifier = modifier
            .shadow(
                elevation = 16.dp,
                shape = CircleShape,
                clip = false,
                ambientColor = colors.accent.copy(alpha = 0.45f),
                spotColor = colors.accent.copy(alpha = 0.55f),
            ).clip(CircleShape)
            .background(Brush.verticalGradient(listOf(top, colors.accent, bottom)), CircleShape)
            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .testTag("quick_log_button")
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        QuickLogGloss()
        Icon(
            imageVector = EqIcons.Add,
            contentDescription = null,
            tint = if (colors.accent.luminance() > 0.45f) Color(0xFF13261A) else Color.White,
            modifier = Modifier.size(28.dp).graphicsLayer { rotationZ = rotation },
        )
    }
}

@Composable
private fun QuickLogGloss() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawCircle(
            color = Color.White.copy(alpha = 0.30f),
            radius = size.minDimension * 0.20f,
            center = Offset(size.width * 0.32f, size.height * 0.24f),
        )
        drawArc(
            color = Color.White.copy(alpha = 0.38f),
            startAngle = 200f,
            sweepAngle = 85f,
            useCenter = false,
            topLeft = Offset(size.width * 0.10f, size.height * 0.10f),
            size = androidx.compose.ui.geometry
                .Size(size.width * 0.80f, size.height * 0.80f),
            style = androidx.compose.ui.graphics.drawscope
                .Stroke(1.6.dp.toPx()),
        )
    }
}

@Composable
fun GlassBottomBar(
    tabs: List<EqBottomTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onQuickLog: () -> Unit,
    modifier: Modifier = Modifier,
    quickLogExpanded: Boolean = false,
) {
    val motion = LocalEqMotion.current
    val totalHeight = EqSizes.bottomBarHeight + EqSizes.quickLogLift
    val glowAlpha = if (motion.reduced) 0.45f else 0.52f
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = EqSpacing.m)
            .padding(bottom = EqSpacing.xs)
            .height(totalHeight),
    ) {
        BottomBarPill(
            tabs = tabs,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(EqSizes.quickLogButton)
                .graphicsLayer {
                    val scale = 1f + glowAlpha * 0.16f
                    scaleX = scale
                    scaleY = scale
                    alpha = glowAlpha * 0.5f
                }.clip(CircleShape)
                .background(LocalEqColors.current.accent, CircleShape),
        )
        QuickLogButton(
            onClick = onQuickLog,
            expanded = quickLogExpanded,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

@Composable
private fun BottomBarPill(
    tabs: List<EqBottomTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val style = LocalEffectiveSurfaceStyle.current
    val barShape = RoundedCornerShape(50)
    val centerGap = EqSizes.quickLogButton + EqSpacing.s
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(EqSizes.bottomBarHeight)
            .eqGlassSurface(shape = barShape, lens = true, elevated = true)
            .then(
                if (style == EqSurfaceStyle.FROSTED) {
                    Modifier.clip(barShape).drawBehind { drawGlassSpeckles(colors) }
                } else {
                    Modifier
                },
            ).padding(horizontal = EqSpacing.xs),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            BottomBarIndicator(maxWidth = maxWidth, centerGap = centerGap, selectedIndex = selectedIndex)
            BottomBarTabs(tabs, selectedIndex, centerGap, onSelect)
        }
    }
}

@Composable
private fun BoxScope.BottomBarIndicator(
    maxWidth: androidx.compose.ui.unit.Dp,
    centerGap: androidx.compose.ui.unit.Dp,
    selectedIndex: Int,
) {
    val colors = LocalEqColors.current
    val motion = LocalEqMotion.current
    val sideWidth = (maxWidth - centerGap) / 2
    val tabWidth = sideWidth / 2
    val targetX = if (selectedIndex < 2) {
        tabWidth * selectedIndex.coerceAtLeast(0)
    } else {
        maxWidth - sideWidth + tabWidth * (selectedIndex - 2).coerceIn(0, 1)
    }
    val indicatorX by animateDpAsState(targetX, motion.smooth(), label = "bottomBarIndicator")
    Box(
        modifier = Modifier
            .align(Alignment.CenterStart)
            .offset { IntOffset(indicatorX.roundToPx(), 0) }
            .width(tabWidth)
            .fillMaxHeight()
            .padding(horizontal = 4.dp, vertical = 7.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(
                    listOf(colors.accentContainer.copy(alpha = 0.98f), colors.accentContainer.copy(alpha = 0.55f)),
                ),
            ).border(1.dp, colors.accent.copy(alpha = 0.22f), RoundedCornerShape(22.dp)),
    )
}

@Composable
private fun BottomBarTabs(
    tabs: List<EqBottomTab>,
    selectedIndex: Int,
    centerGap: androidx.compose.ui.unit.Dp,
    onSelect: (Int) -> Unit,
) {
    Row(modifier = Modifier.fillMaxSize()) {
        val leftTabs = tabs.take(2)
        val rightTabs = tabs.drop(2)
        leftTabs.forEachIndexed { index, tab ->
            BottomBarTab(
                tab = tab,
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
                modifier = Modifier.weight(1f).fillMaxHeight().testTag("bottom_tab_$index"),
            )
        }
        Spacer(modifier = Modifier.width(centerGap))
        rightTabs.forEachIndexed { offset, tab ->
            val index = offset + leftTabs.size
            BottomBarTab(
                tab = tab,
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
                modifier = Modifier.weight(1f).fillMaxHeight().testTag("bottom_tab_$index"),
            )
        }
    }
}

@Composable
private fun RowScope.BottomBarTab(
    tab: EqBottomTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val motion = LocalEqMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.90f,
        animationSpec = motion.bouncy(),
        label = "tabIconScale",
    )
    Column(
        modifier = modifier
            .pressScale(interactionSource, pressedScale = 0.92f)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                },
            contentAlignment = Alignment.Center,
        ) {
            AnimatedEqIcon(
                icon = tab.icon,
                selectedIcon = tab.selectedIcon,
                outlinePath = tab.outlinePath,
                selected = selected,
                tint = if (selected) colors.accent else colors.secondaryText,
                size = EqSizes.iconLarge,
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) colors.ink else colors.secondaryText,
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawGlassSpeckles(
    colors: com.equilux.core.design.tokens.EqColors,
) {
    val spacing = 18.dp.toPx()
    val cols = (size.width / spacing).toInt() + 1
    val rows = (size.height / spacing).toInt() + 1
    for (row in 0..rows) {
        for (col in 0..cols) {
            val seed = (row * 31 + col * 17) % 29
            if (seed % 3 != 0) continue
            val x = (col + ((row * 7) % 5) * 0.14f) * spacing
            val y = (row + ((col * 3) % 5) * 0.12f) * spacing * 0.82f
            val radius = if (seed % 2 == 0) 1.3.dp.toPx() else 0.85.dp.toPx()
            drawCircle(
                color = colors.ink.copy(alpha = if (colors.isDark) 0.16f else 0.10f),
                radius = radius,
                center = Offset(x, y),
            )
            drawCircle(
                color = Color.White.copy(alpha = if (colors.isDark) 0.28f else 0.5f),
                radius = radius * 0.55f,
                center = Offset(x - radius * 0.3f, y - radius * 0.3f),
            )
        }
    }
}
