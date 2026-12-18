package com.equilux.core.design.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.theme.EqFont
import com.equilux.core.design.theme.eqFontFamily
import com.equilux.core.design.theme.tabular
import com.equilux.core.design.tokens.EqColorPair
import com.equilux.core.design.tokens.EqRadii
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun VerticalGradientSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    modifier: Modifier = Modifier,
    height: Dp = 220.dp,
) {
    val colors = LocalEqColors.current
    val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val bubbleText = valueLabel
    val update: (Float) -> Unit = { y ->
        val target = (1f - y.coerceIn(0f, 1f)).coerceIn(0f, 1f)
        onValueChange((valueRange.start + target * span).coerceIn(valueRange.start, valueRange.endInclusive))
    }
    Box(modifier = modifier.width(92.dp).height(height + 36.dp)) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(1f)
                .offset {
                    val thumb = (height - 12.dp).toPx() * (1f - fraction) + 6.dp.toPx()
                    IntOffset(0, (thumb - 34.dp.toPx()).roundToInt())
                }.clip(RoundedCornerShape(50))
                .background(colors.ink)
                .padding(horizontal = EqSpacing.s, vertical = 5.dp),
        ) {
            Text(
                text = bubbleText,
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = colors.background,
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(height)
                .semantics {
                    progressBarRangeInfo = ProgressBarRangeInfo(value, valueRange)
                }.pointerInput(valueRange, height) {
                    detectTapGestures { offset ->
                        update(offset.y / size.height.toFloat())
                    }
                }.pointerInput(valueRange, height) {
                    detectDragGestures(
                        onDragStart = { offset -> update(offset.y / size.height.toFloat()) },
                        onDrag = { change, _ ->
                            change.consume()
                            update(change.position.y / size.height.toFloat())
                        },
                    )
                },
        ) {
            SliderTrack(
                fraction = fraction,
                modifier = Modifier.align(Alignment.Center).width(40.dp).fillMaxHeight(),
            )
            ThumbOverlay(
                fraction = fraction,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun SliderTrack(
    fraction: Float,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    Box(modifier = modifier.clip(RoundedCornerShape(50)).background(colors.chip)) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val thumbY = (size.height - 12.dp.toPx()) * (1f - fraction) + 6.dp.toPx()
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(colors.accent, colors.accentContainer),
                    startY = thumbY,
                    endY = size.height,
                ),
                topLeft = Offset(0f, thumbY),
                size = Size(size.width, size.height - thumbY),
            )
        }
    }
}

@Composable
private fun ThumbOverlay(
    fraction: Float,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    androidx.compose.foundation.Canvas(modifier) {
        val cy = (size.height - 12.dp.toPx()) * (1f - fraction) + 6.dp.toPx()
        val halfW = 30.dp.toPx()
        val thumbH = 8.dp.toPx()
        drawRoundRect(
            color = colors.ink.copy(alpha = 0.14f),
            topLeft = Offset(size.width / 2f - halfW, cy - thumbH / 2f + 2.dp.toPx()),
            size = Size(halfW * 2f, thumbH),
            cornerRadius = CornerRadius(thumbH / 2f),
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(size.width / 2f - halfW, cy - thumbH / 2f),
            size = Size(halfW * 2f, thumbH),
            cornerRadius = CornerRadius(thumbH / 2f),
        )
    }
}
