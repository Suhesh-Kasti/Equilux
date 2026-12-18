package com.equilux.core.design.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.equilux.core.design.R
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.surface.LocalEffectiveSurfaceStyle
import com.equilux.core.design.surface.LocalEqBackdrop
import com.equilux.core.design.surface.eqGlassSurface
import com.equilux.core.design.theme.EqSurfaceStyle
import com.equilux.core.design.tokens.EqRadii
import com.equilux.core.design.tokens.EqSizes
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.design.tokens.LocalEqMotion
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight

@Composable
fun EqBottomSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!visible) return
    val colors = LocalEqColors.current
    val shape = RoundedCornerShape(topStart = EqRadii.xl, topEnd = EqRadii.xl)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.ink.copy(alpha = 0.32f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 700.dp)
                    .eqGlassSurface(shape = shape, elevated = true)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ).navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = EqSpacing.page)
                    .padding(top = EqSpacing.s, bottom = EqSpacing.page),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(EqSizes.sheetGrabberWidth)
                        .height(EqSizes.sheetGrabberHeight)
                        .clip(RoundedCornerShape(50))
                        .background(colors.secondaryText.copy(alpha = 0.4f)),
                )
                if (title != null) SheetHeader(title = title, onDismiss = onDismiss)
                Spacer(modifier = Modifier.height(EqSpacing.m))
                content()
            }
        }
    }
}

@Composable
private fun SheetHeader(
    title: String,
    onDismiss: () -> Unit,
) {
    val colors = LocalEqColors.current
    Spacer(modifier = Modifier.height(EqSpacing.xs))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = colors.ink,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onDismiss) {
            Icon(
                imageVector = EqIcons.Close,
                contentDescription = stringResource(R.string.design_close_quick_log),
                tint = colors.secondaryText,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
fun EqDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    text: String? = null,
    confirmLabel: String? = null,
    onConfirm: (() -> Unit)? = null,
    dismissLabel: String? = null,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    if (!visible) return
    val colors = LocalEqColors.current
    val dismiss = dismissLabel ?: stringResource(R.string.design_cancel)
    val shape = RoundedCornerShape(EqRadii.xl)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(EqSpacing.page),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(colors.surfaceElevated, shape)
                    .border(1.dp, colors.hairline.copy(alpha = 0.8f), shape)
                    .padding(EqSpacing.page),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement
                    .spacedBy(EqSpacing.s),
            ) {
                Text(text = title, style = MaterialTheme.typography.titleLarge, color = colors.ink)
                if (text != null) {
                    Text(text = text, style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText)
                }
                content()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = EqSpacing.xs),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(
                        EqSpacing.s,
                        Alignment.End,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PillChip(text = dismiss, onClick = onDismiss)
                    if (confirmLabel != null && onConfirm != null) {
                        PrimaryPillButton(
                            text = confirmLabel,
                            onClick = onConfirm,
                            modifier = Modifier.height(EqSizes.touchTarget),
                        )
                    }
                }
            }
        }
    }
}
