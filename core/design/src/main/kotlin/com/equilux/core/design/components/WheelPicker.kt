package com.equilux.core.design.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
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
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WheelPicker(
    items: List<String>,
    selectedIndex: Int,
    onSelectedChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    visibleCount: Int = 5,
) {
    val itemHeight = 44.dp
    val visible = visibleCount.coerceAtLeast(3)
    val half = visible / 2
    val safeIndex = selectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    val state = rememberLazyListState(initialFirstVisibleItemIndex = safeIndex)
    val density = androidx.compose.ui.platform.LocalDensity.current
    val itemHeightPx = with(density) { itemHeight.toPx() }
    val currentSelected by rememberUpdatedState(selectedIndex)
    val currentOnChange by rememberUpdatedState(onSelectedChange)
    var dragging by remember { mutableStateOf(false) }

    LaunchedEffect(state) {
        snapshotFlow { state.firstVisibleItemIndex to state.firstVisibleItemScrollOffset }
            .map { (index, offset) -> index + (offset / itemHeightPx).roundToInt() }
            .distinctUntilChanged()
            .collect { index ->
                if (index in items.indices && index != currentSelected) currentOnChange(index)
            }
    }
    LaunchedEffect(selectedIndex, dragging, state.isScrollInProgress) {
        if (dragging || state.isScrollInProgress || selectedIndex !in items.indices) return@LaunchedEffect
        val needsScroll = state.firstVisibleItemIndex != selectedIndex || state.firstVisibleItemScrollOffset != 0
        if (needsScroll) state.animateScrollToItem(selectedIndex)
    }
    WheelBody(
        items = items,
        selectedIndex = selectedIndex,
        state = state,
        itemHeight = itemHeight,
        half = half,
        onDraggingChange = { dragging = it },
        modifier = modifier.height(itemHeight * visible),
    )
}

private fun Modifier.wheelDrag(
    state: androidx.compose.foundation.lazy.LazyListState,
    count: Int,
    itemHeightPx: Float,
    onDraggingChange: (Boolean) -> Unit,
    onSnap: (Int) -> Unit,
): Modifier =
    pointerInput(count, itemHeightPx) {
        val tracker = VelocityTracker()
        detectVerticalDragGestures(
            onDragStart = {
                tracker.resetTracking()
                onDraggingChange(true)
            },
            onVerticalDrag = { change, dragAmount ->
                tracker.addPosition(change.uptimeMillis, change.position)
                change.consume()
                state.dispatchRawDelta(-dragAmount)
            },
            onDragEnd = {
                onDraggingChange(false)
                val velocity = tracker.calculateVelocity().y
                val current = state.firstVisibleItemIndex + state.firstVisibleItemScrollOffset / itemHeightPx
                val projected = current - velocity * 0.08f / itemHeightPx
                onSnap(projected.roundToInt().coerceIn(0, (count - 1).coerceAtLeast(0)))
            },
            onDragCancel = { onDraggingChange(false) },
        )
    }

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WheelBody(
    items: List<String>,
    selectedIndex: Int,
    state: androidx.compose.foundation.lazy.LazyListState,
    itemHeight: Dp,
    half: Int,
    onDraggingChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val scope = rememberCoroutineScope()
    val itemHeightPx = with(androidx.compose.ui.platform.LocalDensity.current) { itemHeight.toPx() }
    val snapTo: (Int) -> Unit = { target -> scope.launch { state.animateScrollToItem(target) } }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(EqRadii.l))
            .background(colors.chip.copy(alpha = 0.55f))
            .wheelDrag(state, items.size, itemHeightPx, onDraggingChange, snapTo),
    ) {
        LazyColumn(
            state = state,
            userScrollEnabled = false,
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(vertical = itemHeight * half),
            modifier = Modifier.fillMaxSize(),
        ) {
            itemsIndexed(items) { index, label ->
                val isSelected = index == selectedIndex
                Box(
                    modifier = Modifier.height(itemHeight).fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = if (isSelected) {
                            MaterialTheme.typography.titleLarge
                        } else {
                            MaterialTheme.typography.bodyLarge
                        },
                        color = if (isSelected) colors.ink else colors.secondaryText.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(itemHeight)
                .padding(horizontal = EqSpacing.m)
                .border(1.dp, colors.hairline.copy(alpha = 0.9f), RoundedCornerShape(EqRadii.m)),
        )
    }
}
