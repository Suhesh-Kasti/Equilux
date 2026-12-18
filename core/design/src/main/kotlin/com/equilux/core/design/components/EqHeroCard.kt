package com.equilux.core.design.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.runtime.LaunchedEffect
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

private val ChipInk = Color(0xFF1B1B2F)
private val DeepInk = Color(0xFF17171C)

@Composable
fun HeroImageCard(
    title: String,
    subtitle: String,
    metricText: String,
    progressText: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    accent: Color = LocalEqColors.current.accent,
) {
    val colors = LocalEqColors.current
    val cardAccent = if (colors.isDark) lerp(accent, Color(0xFF0E1410), 0.60f) else accent
    val shape = RoundedCornerShape(EqRadii.xl)
    val interaction = remember { MutableInteractionSource() }
    val floatProgress = rememberHeroEntranceProgress()
    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interaction,
            indication = LocalIndication.current,
            role = Role.Button,
            onClick = onClick,
        )
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(214.dp)
            .pressScale(interaction, pressedScale = 0.985f)
            .clip(shape)
            .then(clickModifier),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) { drawHeroBackdrop(cardAccent) }
        HeroDumbbell(
            accent = accent,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(top = 12.dp, end = 10.dp)
                .size(148.dp)
                .graphicsLayer {
                    translationY = ((1f - floatProgress.value) * 7f).dp.toPx()
                },
        )
        HeroChips(
            metricText = metricText,
            progressText = progressText,
            modifier = Modifier.align(Alignment.TopStart),
        )
        HeroTitleBlock(
            title = title,
            subtitle = subtitle,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = EqSpacing.page, end = 132.dp, bottom = EqSpacing.m),
        )
    }
}

@Composable
private fun rememberHeroEntranceProgress(): Animatable<Float, *> {
    val motion = LocalEqMotion.current
    val calm = LocalCalmMode.current
    val reduced = motion.reduced || calm
    val progress = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(reduced) {
        if (reduced) {
            progress.snapTo(1f)
        } else {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(durationMillis = 900, easing = FastOutSlowInEasing))
        }
    }
    return progress
}

@Composable
private fun HeroTitleBlock(
    title: String,
    subtitle: String,
    modifier: Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.82f),
        )
    }
}

@Composable
private fun HeroChips(
    metricText: String,
    progressText: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(EqSpacing.m),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.94f))
                .padding(horizontal = EqSpacing.s, vertical = 6.dp),
        ) {
            Text(
                text = metricText,
                style = MaterialTheme.typography.labelMedium,
                color = ChipInk,
            )
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(DeepInk.copy(alpha = 0.28f))
                .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(50))
                .padding(horizontal = EqSpacing.s, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(EqSpacing.xxs),
        ) {
            Icon(
                imageVector = EqIcons.Bolt,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.92f),
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = progressText,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
            )
        }
    }
}
