package com.equilux.core.design.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.equilux.core.design.R
import com.equilux.core.design.surface.eqGlassSurface
import com.equilux.core.design.theme.tabular
import com.equilux.core.design.tokens.EqColorPair
import com.equilux.core.design.tokens.EqRadii
import com.equilux.core.design.tokens.EqSizes
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.design.tokens.LocalEqMotion
import kotlin.math.sin

@Composable
fun MacroBars(
    items: List<MacroBarItem>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        items.forEach { item -> MacroBarRow(item) }
    }
}

@Composable
private fun MacroBarRow(item: MacroBarItem) {
    val colors = LocalEqColors.current
    val motion = LocalEqMotion.current
    val animated = animateFloatAsState(
        targetValue = item.fraction.coerceIn(0f, 1f),
        animationSpec = motion.smooth(),
        label = "macroBar",
    )
    Column(verticalArrangement = Arrangement.spacedBy(EqSpacing.xxs)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = item.label, style = MaterialTheme.typography.labelLarge, color = colors.ink)
            Text(
                text = item.valueText,
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = colors.secondaryText,
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .semantics {
                    progressBarRangeInfo = ProgressBarRangeInfo(item.fraction.coerceIn(0f, 1f), 0f..1f)
                },
        ) {
            val radius = size.height / 2f
            drawRoundRect(
                color = item.pair.fill,
                cornerRadius = androidx.compose.ui.geometry
                    .CornerRadius(radius, radius),
            )
            val width = size.width * animated.value
            if (width > 0f) {
                drawRoundRect(
                    color = item.pair.deep,
                    size = Size(width.coerceAtLeast(size.height), size.height),
                    cornerRadius = androidx.compose.ui.geometry
                        .CornerRadius(radius, radius),
                )
            }
        }
    }
}

@Composable
fun NutrientRow(
    name: String,
    value: String,
    modifier: Modifier = Modifier,
    fraction: Float? = null,
    pair: EqColorPair = LocalEqColors.current.data.positive,
) {
    val colors = LocalEqColors.current
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = EqSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.ink,
            modifier = Modifier.weight(1f),
        )
        if (fraction != null) {
            Canvas(modifier = Modifier.width(64.dp).height(6.dp)) {
                val radius = size.height / 2f
                drawRoundRect(
                    color = colors.chip,
                    cornerRadius = androidx.compose.ui.geometry
                        .CornerRadius(radius, radius),
                )
                val width = size.width * fraction.coerceIn(0f, 1f)
                if (width > 0f) {
                    drawRoundRect(
                        color = pair.deep,
                        size = Size(width.coerceAtLeast(size.height), size.height),
                        cornerRadius = androidx.compose.ui.geometry
                            .CornerRadius(radius, radius),
                    )
                }
            }
        }
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.tabular(),
            color = colors.ink,
        )
    }
}

@Composable
fun ProgressStepBar(
    current: Int,
    total: Int,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        repeat(total.coerceAtLeast(1)) { index ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (index < current) colors.accent else colors.chip),
            )
        }
    }
}

@Composable
fun StatNumber(
    value: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    style: TextStyle = MaterialTheme.typography.headlineLarge,
    color: Color = LocalEqColors.current.ink,
) {
    val colors = LocalEqColors.current
    Column(modifier = modifier) {
        Text(
            text = value,
            style = style.tabular(),
            color = color,
        )
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.secondaryText,
            )
        }
    }
}

@Composable
fun PillPreview(
    pillText: String,
    caption: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val shape = RoundedCornerShape(EqRadii.l)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .eqGlassSurface(shape = shape, lens = true, elevated = true)
            .padding(EqSpacing.m),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(EqSpacing.s),
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(colors.ink)
                    .padding(horizontal = EqSpacing.s, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.accent),
                )
                Text(
                    text = pillText,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.background,
                )
            }
            Text(
                text = stringResource(R.string.design_live_pill_preview),
                style = MaterialTheme.typography.labelLarge,
                color = colors.ink,
            )
        }
        Text(
            text = caption,
            style = MaterialTheme.typography.bodySmall,
            color = colors.secondaryText,
        )
    }
}
