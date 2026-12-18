package com.equilux.app.feature.designlab

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.equilux.app.R
import com.equilux.core.design.components.CalendarMonth
import com.equilux.core.design.components.DayCell
import com.equilux.core.design.components.DayInfo
import com.equilux.core.design.components.EqCard
import com.equilux.core.design.components.EqCardStyle
import com.equilux.core.design.components.EqTile
import com.equilux.core.design.components.OutlinePillButton
import com.equilux.core.design.components.TileTray
import com.equilux.core.design.components.VerticalGradientSlider
import com.equilux.core.design.components.WeekStrip
import com.equilux.core.design.components.WheelPicker
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.tokens.EqColors
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import kotlin.math.roundToInt

@Composable
fun CalendarShowcase(modifier: Modifier = Modifier) {
    val days = DesignMonthDays.map { day ->
        DayInfo(
            day = day.day,
            progress = day.progress,
            isToday = day.isToday,
            hasWorkout = day.hasWorkout,
            hasSleep = day.hasSleep,
        )
    }
    val week = DesignWeekDays.map { day ->
        DayInfo(
            day = day.day,
            progress = day.progress,
            isToday = day.isToday,
            hasWorkout = day.hasWorkout,
            hasSleep = day.hasSleep,
        )
    }
    var selectedDay by rememberSaveable { mutableIntStateOf(15) }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(EqSpacing.m)) {
        EqCard(modifier = Modifier.fillMaxWidth()) {
            CalendarMonth(
                title = stringResource(R.string.move_month_title),
                days = days,
                leadingBlanks = 2,
            )
        }
        EqCard(modifier = Modifier.fillMaxWidth()) {
            WeekStrip(days = week, selectedDay = selectedDay, onSelect = { selectedDay = it })
            Spacer(modifier = Modifier.height(EqSpacing.m))
            Row(horizontalArrangement = Arrangement.spacedBy(EqSpacing.xs)) {
                DayCell(info = DayInfo(day = 15, progress = 0.82f, isToday = true, hasWorkout = true, hasSleep = true))
                DayCell(info = DayInfo(day = 16, progress = 0.35f))
                DayCell(info = DayInfo(day = 17, progress = 0.9f, hasWorkout = true))
            }
        }
    }
}

@Composable
fun InputsShowcase(modifier: Modifier = Modifier) {
    val colors = LocalEqColors.current
    val data = colors.data
    val tiles = listOf(
        EqTile(
            id = "text",
            label = stringResource(R.string.quick_log_tile_text),
            icon = EqIcons.EditNote,
            colors = data.protein,
        ),
        EqTile(
            id = "scan",
            label = stringResource(R.string.quick_log_tile_scan),
            icon = EqIcons.QrCodeScanner,
            colors = data.carbs,
        ),
        EqTile(
            id = "water",
            label = stringResource(R.string.quick_log_tile_water),
            icon = EqIcons.WaterDrop,
            colors = data.water,
        ),
        EqTile(
            id = "manual",
            label = stringResource(R.string.quick_log_tile_manual),
            icon = EqIcons.Edit,
            colors = data.gym,
        ),
    )
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(EqSpacing.m)) {
        EqCard(modifier = Modifier.fillMaxWidth()) {
            TileTray(tiles = tiles, onTileClick = {})
        }
        WheelCard(colors)
        SliderCard(colors)
    }
}

@Composable
private fun WheelCard(colors: EqColors) {
    var wheelIndex by rememberSaveable { mutableIntStateOf(2) }
    val wheelItems = listOf("6", "7", "8", "9", "10")
    EqCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.design_lab_wheel_title),
            style = MaterialTheme.typography.labelLarge,
            color = colors.secondaryText,
        )
        WheelPicker(
            items = wheelItems,
            selectedIndex = wheelIndex,
            onSelectedChange = { wheelIndex = it },
            modifier = Modifier.fillMaxWidth().testTag("design_lab_wheel"),
        )
    }
}

@Composable
private fun SliderCard(colors: EqColors) {
    var sliderValue by rememberSaveable { mutableFloatStateOf(8f) }
    EqCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.design_lab_slider_title),
                style = MaterialTheme.typography.labelLarge,
                color = colors.secondaryText,
            )
            Spacer(modifier = Modifier.height(EqSpacing.s))
            VerticalGradientSlider(
                value = sliderValue,
                onValueChange = { sliderValue = it },
                valueRange = 6f..10f,
                valueLabel = stringResource(R.string.hours_value, sliderValue.roundToInt()),
                height = 170.dp,
            )
        }
    }
}

@Composable
fun SheetDialogShowcase(
    onOpenDialog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val data = colors.data
    val tiles = listOf(
        EqTile(
            id = "text",
            label = stringResource(R.string.quick_log_tile_text),
            icon = EqIcons.EditNote,
            colors = data.protein,
        ),
        EqTile(
            id = "water",
            label = stringResource(R.string.quick_log_tile_water),
            icon = EqIcons.WaterDrop,
            colors = data.water,
        ),
    )
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(EqSpacing.m)) {
        EqCard(modifier = Modifier.fillMaxWidth().testTag("design_lab_sheet_preview"), style = EqCardStyle.HERO) {
            Text(
                text = stringResource(R.string.design_lab_sheet_preview_title),
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink,
            )
            Spacer(modifier = Modifier.height(EqSpacing.s))
            TileTray(tiles = tiles, onTileClick = {})
        }
        OutlinePillButton(
            text = stringResource(R.string.design_lab_dialog_open),
            onClick = onOpenDialog,
            modifier = Modifier.testTag("design_lab_dialog_button"),
        )
    }
}

private data class DesignDay(
    val day: Int,
    val progress: Float,
    val isToday: Boolean = false,
    val hasWorkout: Boolean = false,
    val hasSleep: Boolean = false,
)

private val DesignWeekDays = listOf(
    DesignDay(9, 0.6f, hasSleep = true),
    DesignDay(10, 0.85f, hasWorkout = true),
    DesignDay(11, 0.4f),
    DesignDay(12, 0.9f, hasWorkout = true, hasSleep = true),
    DesignDay(13, 0.7f),
    DesignDay(14, 0.95f, hasSleep = true),
    DesignDay(15, 0.82f, isToday = true),
)

private val DesignMonthDays = (1..19).map { day ->
    DesignDay(
        day = day,
        progress = listOf(0.5f, 0.8f, 0.3f, 0.95f, 0.65f)[day % 5],
        isToday = day == 15,
        hasWorkout = day % 4 == 0,
        hasSleep = day % 3 != 0,
    )
}
