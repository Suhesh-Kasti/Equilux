package com.equilux.core.design.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.equilux.core.design.R
import com.equilux.core.design.surface.LocalEffectiveSurfaceStyle
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.theme.EqSurfaceStyle
import com.equilux.core.design.theme.tabular
import com.equilux.core.design.tokens.EqColors
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.design.tokens.secondaryAccent

@Composable
fun DayCell(
    info: DayInfo,
    modifier: Modifier = Modifier.size(48.dp),
    onClick: (() -> Unit)? = null,
) {
    val colors = LocalEqColors.current
    val description = buildString {
        append("Day ${info.day}")
        if (info.progress > 0f) append(", ${(info.progress * 100).toInt()} percent")
        if (info.hasWorkout) append(", workout")
        if (info.hasSleep) append(", sleep")
    }
    val clickModifier = if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
    val hasMarkers = info.hasWorkout || info.hasSleep
    Box(
        modifier = modifier
            .clip(CircleShape)
            .then(clickModifier)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) { drawDayBackdrop(info, colors) }
        Text(
            text = info.day.toString(),
            style = MaterialTheme.typography.bodyMedium.tabular().copy(
                fontWeight = if (info.isToday) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (info.isToday) colors.onAccent else colors.ink,
            modifier = Modifier.padding(bottom = if (hasMarkers) 9.dp else 0.dp),
        )
    }
}

private fun DrawScope.drawDayBackdrop(
    info: DayInfo,
    colors: EqColors,
) {
    val radius = size.minDimension * 0.39f
    val center = Offset(size.width / 2f, size.height / 2f)
    when {
        info.isToday -> drawTodayDisc(center, radius, colors)

        info.progress >= 0.55f -> drawCircle(
            color = colors.accentContainer.copy(alpha = if (colors.isDark) 0.55f else 0.58f),
            radius = radius,
            center = center,
        )

        info.progress > 0f -> drawCircle(
            color = colors.chip.copy(alpha = if (colors.isDark) 0.85f else 0.72f),
            radius = radius,
            center = center,
        )
    }
    drawDayMarkers(info, colors)
}

private fun DrawScope.drawTodayDisc(
    center: Offset,
    radius: Float,
    colors: EqColors,
) {
    drawCircle(
        color = colors.accent.copy(alpha = 0.16f),
        radius = radius * 1.22f,
        center = Offset(center.x, center.y + 2.dp.toPx()),
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                lerp(colors.accent, Color.White, 0.30f),
                colors.accent,
                lerp(colors.accent, Color.Black, 0.10f),
            ),
            center = Offset(center.x - radius * 0.32f, center.y - radius * 0.38f),
            radius = radius * 1.75f,
        ),
        radius = radius,
        center = center,
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.30f),
        radius = radius - 0.5.dp.toPx(),
        center = center,
        style = Stroke(1.dp.toPx()),
    )
}

private fun DrawScope.drawDayMarkers(
    info: DayInfo,
    colors: EqColors,
) {
    val count = (if (info.hasWorkout) 1 else 0) + (if (info.hasSleep) 1 else 0)
    if (count == 0) return
    val dotRadius = 2.1.dp.toPx()
    val gap = 4.6.dp.toPx()
    val total = count * dotRadius * 2f + (count - 1) * (gap - dotRadius * 2f)
    var x = size.width / 2f - total / 2f + dotRadius
    val y = size.height * 0.79f
    val workoutColor = if (info.isToday) colors.onAccent else colors.accent
    val sleepColor = if (info.isToday) colors.onAccent.copy(alpha = 0.82f) else secondaryAccent(colors)
    if (info.hasWorkout) {
        drawCircle(color = workoutColor, radius = dotRadius, center = Offset(x, y))
        x += gap
    }
    if (info.hasSleep) {
        drawCircle(color = sleepColor, radius = dotRadius, center = Offset(x, y))
    }
}

@Composable
fun CalendarMonth(
    title: String,
    days: List<DayInfo>,
    modifier: Modifier = Modifier,
    leadingBlanks: Int = 0,
    dayClickEnabled: Boolean = true,
    onDayClick: (DayInfo) -> Unit = {},
) {
    val colors = LocalEqColors.current
    val weekdays = stringArrayResource(R.array.design_weekdays_short)
    val cells: List<DayInfo?> = List(leadingBlanks.coerceAtLeast(0)) { null } + days
    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink,
                modifier = Modifier.weight(1f),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(EqSpacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LegendDot(color = colors.accent, label = stringResource(R.string.design_calendar_legend_workout))
                LegendDot(
                    color = secondaryAccent(colors),
                    label = stringResource(R.string.design_calendar_legend_sleep),
                )
            }
        }
        Spacer(modifier = Modifier.height(EqSpacing.s))
        Row(modifier = Modifier.fillMaxWidth()) {
            weekdays.forEach { day ->
                Text(
                    text = day,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).padding(bottom = 4.dp),
                )
            }
        }
        cells.chunked(7).forEachIndexed { rowIndex, week ->
            if (rowIndex > 0) Spacer(modifier = Modifier.height(2.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                for (index in 0 until 7) {
                    val info = week.getOrNull(index)
                    if (info != null) {
                        DayCell(
                            info = info,
                            modifier = Modifier.weight(1f).aspectRatio(1f),
                            onClick = if (dayClickEnabled) {
                                { onDayClick(info) }
                            } else {
                                null
                            },
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(
    color: Color,
    label: String,
) {
    val colors = LocalEqColors.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
    }
}

@Composable
fun WeekStrip(
    days: List<DayInfo>,
    selectedDay: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val labels = stringArrayResource(R.array.design_weekdays_short)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs),
    ) {
        days.forEachIndexed { index, info ->
            WeekDayPill(
                info = info,
                label = labels.getOrElse(index) { "" },
                selected = info.day == selectedDay,
                onClick = { onSelect(info.day) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun WeekDayPill(
    info: DayInfo,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val style = LocalEffectiveSurfaceStyle.current
    val shape = RoundedCornerShape(16.dp)
    val surface = when {
        selected -> Modifier.background(colors.accent, shape)

        style != EqSurfaceStyle.MATERIAL -> Modifier.eqPanelSurface(
            shape = shape,
            elevated = false,
            tint = colors.chip,
            lens = false,
        )

        else -> Modifier.background(colors.chip.copy(alpha = if (colors.isDark) 0.85f else 0.55f), shape)
    }
    Column(
        modifier = modifier
            .height(72.dp)
            .then(surface)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) colors.onAccent.copy(alpha = 0.72f) else colors.secondaryText,
        )
        Text(
            text = info.day.toString(),
            style = MaterialTheme.typography.titleMedium
                .tabular()
                .copy(fontWeight = FontWeight.Bold),
            color = if (selected) colors.onAccent else colors.ink,
        )
        if (info.hasWorkout || info.hasSleep) {
            Spacer(modifier = Modifier.height(2.dp))
            WeekDots(hasWorkout = info.hasWorkout, hasSleep = info.hasSleep, selected = selected)
        }
    }
}

@Composable
private fun WeekDots(
    hasWorkout: Boolean,
    hasSleep: Boolean,
    selected: Boolean,
) {
    val colors = LocalEqColors.current
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        if (hasWorkout) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(if (selected) colors.onAccent else colors.accent),
            )
        }
        if (hasSleep) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(if (selected) colors.onAccent.copy(alpha = 0.85f) else secondaryAccent(colors)),
            )
        }
    }
}

@Composable
fun WeekStripLegend(modifier: Modifier = Modifier) {
    val colors = LocalEqColors.current
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LegendDot(color = colors.accent, label = stringResource(R.string.design_calendar_legend_workout))
        LegendDot(color = secondaryAccent(colors), label = stringResource(R.string.design_calendar_legend_sleep))
    }
}
