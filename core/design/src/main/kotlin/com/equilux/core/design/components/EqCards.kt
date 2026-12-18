package com.equilux.core.design.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.tokens.EqRadii
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalCalmMode
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.design.tokens.LocalEqMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun EqCard(
    modifier: Modifier = Modifier,
    style: EqCardStyle = EqCardStyle.STANDARD,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalEqColors.current
    val shape = RoundedCornerShape(if (style == EqCardStyle.HERO) EqRadii.xl else EqRadii.l)
    val padding = if (style == EqCardStyle.HERO) EqSpacing.page else EqSpacing.m
    val shadowModifier = if (!colors.isDark && style != EqCardStyle.FLAT) {
        Modifier.shadow(
            elevation = if (style == EqCardStyle.HERO) 16.dp else 10.dp,
            shape = shape,
            clip = false,
            ambientColor = colors.ink.copy(alpha = 0.08f),
            spotColor = colors.ink.copy(alpha = 0.12f),
        )
    } else {
        Modifier
    }
    val borderModifier = if (colors.isDark || style == EqCardStyle.FLAT) {
        Modifier.border(1.dp, colors.hairline.copy(alpha = 0.75f), shape)
    } else {
        Modifier
    }
    val clickModifier = if (onClick != null) {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }
    Column(
        modifier = modifier
            .then(shadowModifier)
            .background(colors.card, shape)
            .then(borderModifier)
            .clip(shape)
            .then(clickModifier)
            .padding(padding),
        content = content,
    )
}
