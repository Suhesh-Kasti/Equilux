package com.equilux.app.feature.move

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.data.health.HealthConnectGatewayImpl
import com.equilux.core.design.components.EqBottomSheet
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun HourlyStepsCard(
    todaySteps: Int,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var hourly by remember { mutableStateOf<List<Int>?>(null) }
    LaunchedEffect(todaySteps) {
        hourly = withContext(Dispatchers.IO) {
            runCatching {
                val gateway = HealthConnectGatewayImpl(context.applicationContext)
                if (gateway.hasStepsPermission()) gateway.readHourly(LocalDate.now()) else null
            }.getOrNull()
        }
    }
    val colors = LocalEqColors.current
    val data = hourly
    val hasData = data?.any { it > 0 } == true
    Column(
        modifier = modifier.fillMaxWidth().eqPanelSurface(shape = RoundedCornerShape(28.dp)).padding(EqSpacing.m),
        verticalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Text(
            stringResource(R.string.move_hourly_title),
            style = MaterialTheme.typography.titleLarge,
            color = colors.ink,
        )
        if (hasData && data != null) {
            HourlyBars(hourly = data, max = data.maxOrNull()?.coerceAtLeast(1) ?: 1)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("0", "6", "12", "18", "23").forEach { label ->
                    Text(label, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
                }
            }
        } else {
            Text(
                stringResource(R.string.move_no_hourly),
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
            )
        }
    }
}

@Composable
private fun HourlyBars(
    hourly: List<Int>,
    max: Int,
) {
    val colors = LocalEqColors.current
    Canvas(modifier = Modifier.fillMaxWidth().height(96.dp)) {
        val count = hourly.size.coerceAtLeast(1)
        val gap = size.width * 0.015f
        val barWidth = (size.width - gap * (count - 1)) / count
        hourly.forEachIndexed { index, value ->
            val fraction = value.toFloat() / max.toFloat()
            val barHeight = (size.height * fraction).coerceAtLeast(if (value > 0) 4.dp.toPx() else 1.dp.toPx())
            drawRoundRect(
                color = if (index == peakHour(hourly)) colors.accent else colors.accent.copy(alpha = 0.45f),
                topLeft = Offset(index * (barWidth + gap), size.height - barHeight),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

private fun peakHour(hourly: List<Int>): Int = hourly.indices.maxByOrNull { hourly[it] } ?: 0

@Composable
fun StepDayDetailSheet(
    day: Int,
    steps: Int,
    progress: Int,
    onDismiss: () -> Unit,
) {
    val colors = LocalEqColors.current
    EqBottomSheet(visible = true, onDismiss = onDismiss, title = stringResource(R.string.move_day_detail_title)) {
        Column(verticalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
            Text(
                stringResource(R.string.move_day_detail_steps, day, steps),
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink,
            )
            Text(
                stringResource(R.string.move_day_detail_progress, progress),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.secondaryText,
            )
        }
    }
}
