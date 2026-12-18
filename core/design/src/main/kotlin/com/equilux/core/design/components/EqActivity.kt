package com.equilux.core.design.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.theme.tabular
import com.equilux.core.design.tokens.EqColors
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.design.tokens.LocalEqMotion
import java.text.NumberFormat

@Composable
fun MiniStatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    valueColor: Color = LocalEqColors.current.ink,
    valueStyle: androidx.compose.ui.text.TextStyle =
        MaterialTheme.typography.titleLarge
            .tabular()
            .copy(fontWeight = FontWeight.Bold),
    onClick: (() -> Unit)? = null,
) {
    val colors = LocalEqColors.current
    val shape = RoundedCornerShape(22.dp)
    val click = if (onClick != null) {
        Modifier.clip(shape).clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier.clip(shape)
    }
    Column(
        modifier = modifier
            .eqPanelSurface(shape = shape, elevated = true, elevation = 8.dp)
            .then(click)
            .padding(horizontal = EqSpacing.s, vertical = 14.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = value,
            style = valueStyle,
            color = valueColor,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.secondaryText,
            maxLines = 1,
        )
    }
}

@Composable
fun WeeklyBarChart(
    values: List<Float>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    color: Color = LocalEqColors.current.data.water.deep,
    goal: Float? = null,
    highlightedIndex: Int = values.lastIndex,
    chartHeight: Dp = 164.dp,
) {
    val colors = LocalEqColors.current
    val maxValue = maxOf(values.maxOrNull() ?: 0f, goal ?: 0f, 1f) * 1.18f
    Column(modifier = modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth().height(chartHeight)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawChartGrid(colors)
                val slot = size.width / values.size.coerceAtLeast(1)
                values.forEachIndexed { index, value ->
                    drawChartBar(index, value, maxValue, slot, color, colors, index == highlightedIndex)
                }
                if (goal != null) drawGoalLine(goal, maxValue, color)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            labels.forEachIndexed { index, label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (index == highlightedIndex) colors.ink else colors.secondaryText,
                    fontWeight = if (index == highlightedIndex) FontWeight.Bold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private fun DrawScope.drawChartGrid(colors: EqColors) {
    val rows = 5
    val step = size.height / rows
    for (row in 0..rows) {
        val y = row * step
        var x = 0f
        while (x < size.width) {
            drawCircle(
                color = colors.ink.copy(alpha = 0.08f),
                radius = 1.15.dp.toPx(),
                center = Offset(x + 2.dp.toPx(), y),
            )
            x += 11.dp.toPx()
        }
    }
}

private fun DrawScope.drawChartBar(
    index: Int,
    value: Float,
    maxValue: Float,
    slot: Float,
    color: Color,
    colors: EqColors,
    highlighted: Boolean,
) {
    val barWidth = slot * 0.42f
    val left = slot * index + (slot - barWidth) / 2f
    val trackBottom = size.height
    val corner = CornerRadius(barWidth / 2f, barWidth / 2f)
    drawRoundRect(
        color = if (highlighted) color.copy(alpha = 0.16f) else colors.ink.copy(alpha = 0.055f),
        topLeft = Offset(left, 0f),
        size = Size(barWidth, size.height),
        cornerRadius = corner,
    )
    val fraction = (value / maxValue).coerceIn(0.02f, 1f)
    val barHeight = size.height * fraction
    val top = trackBottom - barHeight
    val topColor = if (highlighted) color else lerp(color, Color.White, 0.22f)
    val bottomColor = if (highlighted) lerp(color, Color.Black, 0.08f) else lerp(color, Color.White, 0.04f)
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(topColor, bottomColor), startY = top, endY = trackBottom),
        topLeft = Offset(left, top),
        size = Size(barWidth, barHeight),
        cornerRadius = corner,
    )
}

private fun DrawScope.drawGoalLine(
    goal: Float,
    maxValue: Float,
    color: Color,
) {
    val y = size.height * (1f - goal / maxValue).coerceIn(0f, 1f)
    var x = 0f
    while (x < size.width) {
        drawLine(
            color = color.copy(alpha = 0.32f),
            start = Offset(x, y),
            end = Offset((x + 7.dp.toPx()).coerceAtMost(size.width), y),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round,
        )
        x += 13.dp.toPx()
    }
}

data class WeekBarEntry(
    val label: String,
    val value: Long,
    val metGoal: Boolean,
)

@Composable
fun WeekActivityCard(
    title: String,
    subtitle: String,
    entries: List<WeekBarEntry>,
    modifier: Modifier = Modifier,
    color: Color = LocalEqColors.current.accent,
    unitLabel: String = "",
) {
    val colors = LocalEqColors.current
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .eqPanelSurface(shape = shape)
            .clip(shape)
            .padding(EqSpacing.m),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink,
                modifier = Modifier.weight(1f),
            )
            Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
        }
        Spacer(modifier = Modifier.height(EqSpacing.s))
        val maxValue = (entries.maxOfOrNull { it.value } ?: 1L).coerceAtLeast(1L)
        entries.forEach { entry ->
            WeekActivityRow(
                entry = entry,
                color = color,
                unitLabel = unitLabel,
                fraction = (entry.value.toFloat() / maxValue).coerceIn(0.08f, 1f),
            )
        }
    }
}

@Composable
private fun WeekActivityRow(
    entry: WeekBarEntry,
    color: Color,
    unitLabel: String,
    fraction: Float,
) {
    val colors = LocalEqColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Text(
            text = entry.label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.secondaryText,
            maxLines = 1,
            modifier = Modifier.width(46.dp),
        )
        Box(modifier = Modifier.weight(1f).height(9.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .background(colors.chip, RoundedCornerShape(50)),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(9.dp)
                    .background(
                        Brush.horizontalGradient(listOf(lerp(color, Color.White, 0.18f), color)),
                        RoundedCornerShape(50),
                    ),
            )
        }
        Text(
            text = "${NumberFormat.getIntegerInstance().format(entry.value)} $unitLabel".trim(),
            style = MaterialTheme.typography.labelMedium.tabular(),
            color = colors.ink,
            textAlign = TextAlign.End,
            modifier = Modifier.width(68.dp),
        )
        if (entry.metGoal) {
            val checkMark = Color.White
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(color),
                contentAlignment = Alignment.Center,
            ) {
                EqIcon(icon = EqIcons.Check, contentDescription = null, tint = checkMark, size = 12.dp)
            }
        } else {
            Spacer(modifier = Modifier.size(18.dp))
        }
    }
}
