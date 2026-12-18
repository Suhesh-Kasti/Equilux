package com.equilux.core.design.components

import android.graphics.Color.HSVToColor
import android.graphics.Color.colorToHSV
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.equilux.core.design.R
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.tokens.EqRadii
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import kotlin.math.roundToInt

@Composable
fun AccentPicker(
    selectedArgb: Long,
    onColorSelected: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val initial = remember(selectedArgb) {
        FloatArray(3).also { colorToHSV((selectedArgb and 0xFFFFFFFFL).toInt(), it) }
    }
    var hue by remember { mutableFloatStateOf(initial[0].coerceIn(0f, 360f)) }
    var saturation by remember { mutableFloatStateOf(initial[1].coerceIn(0f, 1f)) }
    var dragging by remember { mutableStateOf(false) }
    LaunchedEffect(selectedArgb) {
        if (!dragging) {
            val hsv = FloatArray(3)
            colorToHSV((selectedArgb and 0xFFFFFFFFL).toInt(), hsv)
            hue = hsv[0].coerceIn(0f, 360f)
            saturation = hsv[1].coerceIn(0f, 1f)
        }
    }
    val preview = Color(HSVToColor(floatArrayOf(hue, saturation, 1f)))
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(EqSpacing.s)) {
        AccentPickerHeader(preview = preview)
        PickerBar(
            fraction = hue / 360f,
            brush = Brush.horizontalGradient(
                listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red),
            ),
            onFractionChange = { fraction -> hue = fraction * 360f },
            onFractionCommit = { fraction ->
                val newHue = fraction * 360f
                onColorSelected(
                    argbLong(newHue, saturation.coerceAtLeast(0.15f), 1f),
                )
            },
            onDragStateChange = { dragging = it },
            modifier = Modifier.fillMaxWidth(),
        )
        PickerBar(
            fraction = saturation,
            brush = Brush.horizontalGradient(listOf(Color.White, Color(HSVToColor(floatArrayOf(hue, 1f, 1f))))),
            onFractionChange = { fraction -> saturation = fraction },
            onFractionCommit = { fraction ->
                onColorSelected(argbLong(hue, fraction, 1f))
            },
            onDragStateChange = { dragging = it },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun argbLong(
    hue: Float,
    saturation: Float,
    value: Float,
): Long = HSVToColor(floatArrayOf(hue, saturation.coerceIn(0f, 1f), value)).toLong() and 0xFFFFFFFFL

@Composable
private fun AccentPickerHeader(preview: Color) {
    val colors = LocalEqColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(EqSpacing.s),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(preview)
                .border(2.dp, colors.hairline, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = EqIcons.Palette,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = stringResource(R.string.design_custom_accent),
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
        )
    }
}

@Composable
private fun PickerBar(
    fraction: Float,
    brush: Brush,
    onFractionChange: (Float) -> Unit,
    onFractionCommit: (Float) -> Unit,
    onDragStateChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val currentOnChange by rememberUpdatedState(onFractionChange)
    val currentOnCommit by rememberUpdatedState(onFractionCommit)
    val currentDragState by rememberUpdatedState(onDragStateChange)
    var dragFraction by remember { mutableFloatStateOf(fraction) }
    Box(
        modifier = modifier
            .height(28.dp)
            .clip(RoundedCornerShape(EqRadii.s))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val value = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    currentOnChange(value)
                    currentOnCommit(value)
                }
            }.pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = {
                        currentDragState(true)
                        dragFraction = fraction
                    },
                    onDragEnd = {
                        currentOnCommit(dragFraction)
                        currentDragState(false)
                    },
                    onDragCancel = { currentDragState(false) },
                    onDrag = { change, _ ->
                        change.consume()
                        val value = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        dragFraction = value
                        currentOnChange(value)
                    },
                )
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRoundRect(brush = brush, cornerRadius = CornerRadius(EqRadii.s.toPx()))
            val x = (size.width * fraction).coerceIn(6.dp.toPx(), size.width - 6.dp.toPx())
            drawRoundRect(
                color = colors.ink.copy(alpha = 0.25f),
                topLeft = Offset(x - 4.dp.toPx(), 3.dp.toPx()),
                size = Size(8.dp.toPx(), size.height - 6.dp.toPx()),
                cornerRadius = CornerRadius(4.dp.toPx()),
            )
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(x - 3.dp.toPx(), 4.dp.toPx()),
                size = Size(6.dp.toPx(), size.height - 8.dp.toPx()),
                cornerRadius = CornerRadius(3.dp.toPx()),
            )
        }
    }
}

@Composable
fun AccentPreviewStrip(
    colorsList: List<Color>,
    selected: Color?,
    onSelect: (Color) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(EqSpacing.s)) {
        colorsList.forEach { color ->
            val isSelected = selected != null && color.toArgb() == selected.toArgb()
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color)
                    .then(if (isSelected) Modifier.border(2.dp, colors.ink, CircleShape) else Modifier)
                    .clickable(role = Role.Button) { onSelect(color) },
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = EqIcons.Check,
                        contentDescription = stringResource(R.string.design_selected),
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
