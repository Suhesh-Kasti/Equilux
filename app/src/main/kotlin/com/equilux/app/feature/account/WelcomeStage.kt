package com.equilux.app.feature.account

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.equilux.app.R
import com.equilux.core.design.components.EqIcon
import com.equilux.core.design.components.pressScale
import com.equilux.core.design.icons.EqIcons
import com.equilux.core.design.scene.Companion
import com.equilux.core.design.scene.EqCompanionStyle
import com.equilux.core.design.scene.LumiMood
import com.equilux.core.design.scene.SceneTrigger
import com.equilux.core.design.scene.rememberLayerSceneState
import com.equilux.core.design.surface.eqPanelSurface
import com.equilux.core.design.tokens.EqSpacing
import com.equilux.core.design.tokens.LocalCalmMode
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.design.tokens.LocalEqMotion
import com.equilux.core.domain.preferences.CompanionStyle

@Composable
internal fun WelcomeDecorations(modifier: Modifier = Modifier) {
    val colors = LocalEqColors.current
    val accent = colors.accent
    val ambient = colors.ambient
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawCircle(
            brush = Brush.radialGradient(
                listOf(accent.copy(alpha = if (colors.isDark) 0.20f else 0.16f), Color.Transparent),
                center = Offset(w * 0.12f, h * 0.24f),
                radius = w * 0.75f,
            ),
            radius = w * 0.75f,
            center = Offset(w * 0.12f, h * 0.24f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(
                    ambient.getOrElse(3) { accent }.copy(alpha = if (colors.isDark) 0.16f else 0.13f),
                    Color.Transparent,
                ),
                center = Offset(w * 0.94f, h * 0.72f),
                radius = w * 0.78f,
            ),
            radius = w * 0.78f,
            center = Offset(w * 0.94f, h * 0.72f),
        )
        drawCircle(
            color = accent.copy(alpha = 0.12f),
            radius = w * 0.30f,
            center = Offset(w * 0.88f, h * 0.16f),
            style = Stroke(1.2.dp.toPx()),
        )
        drawCircle(
            color = accent.copy(alpha = 0.08f),
            radius = w * 0.42f,
            center = Offset(w * 0.06f, h * 0.62f),
            style = Stroke(1.dp.toPx()),
        )
        drawSparkles(colors)
    }
}

private fun DrawScope.drawSparkles(colors: com.equilux.core.design.tokens.EqColors) {
    val w = size.width
    val h = size.height
    val sparkles = listOf(
        Triple(Offset(w * 0.14f, h * 0.17f), 10.dp.toPx(), colors.accent.copy(alpha = 0.30f)),
        Triple(
            Offset(w * 0.86f, h * 0.28f),
            7.dp.toPx(),
            colors.data.sleep.deep
                .copy(alpha = 0.26f),
        ),
        Triple(
            Offset(w * 0.90f, h * 0.58f),
            11.dp.toPx(),
            colors.data.warning.deep
                .copy(alpha = 0.24f),
        ),
        Triple(Offset(w * 0.12f, h * 0.70f), 7.dp.toPx(), colors.accent.copy(alpha = 0.24f)),
        Triple(Offset(w * 0.78f, h * 0.10f), 5.dp.toPx(), colors.ink.copy(alpha = 0.10f)),
    )
    sparkles.forEach { (center, radius, color) ->
        drawStar(center = center, radius = radius, color = color)
    }
    val dots = listOf(
        Offset(w * 0.22f, h * 0.34f),
        Offset(w * 0.76f, h * 0.40f),
        Offset(w * 0.18f, h * 0.56f),
        Offset(w * 0.82f, h * 0.63f),
        Offset(w * 0.32f, h * 0.82f),
        Offset(w * 0.68f, h * 0.86f),
    )
    dots.forEachIndexed { index, offset ->
        drawCircle(
            color = colors.ink.copy(alpha = if (index % 2 == 0) 0.10f else 0.06f),
            radius = if (index % 3 == 0) 2.2.dp.toPx() else 1.5.dp.toPx(),
            center = offset,
        )
    }
}

private fun DrawScope.drawStar(
    center: Offset,
    radius: Float,
    color: Color,
) {
    val inner = radius * 0.34f
    val path = Path()
    for (i in 0 until 8) {
        val angle = (i * 45f - 90f) * kotlin.math.PI.toFloat() / 180f
        val r = if (i % 2 == 0) radius else inner
        val x = center.x + kotlin.math.cos(angle) * r
        val y = center.y + kotlin.math.sin(angle) * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color)
}

@Composable
internal fun WelcomeBrand() {
    val colors = LocalEqColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = EqSpacing.s),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BrandMark()
        Spacer(modifier = Modifier.size(10.dp))
        Text(
            text = stringResource(R.string.welcome_brand).lowercase(),
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.3.sp,
            ),
            color = colors.ink,
        )
    }
}

@Composable
private fun BrandMark() {
    val colors = LocalEqColors.current
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(shape)
            .background(colors.accent)
            .border(1.dp, Color.White.copy(alpha = 0.22f), shape),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_fg_daybreak),
            contentDescription = null,
            modifier = Modifier.size(46.dp),
        )
    }
}

@Composable
internal fun CompanionStage(
    companionStyle: CompanionStyle,
    companionBeard: Boolean,
    message: String,
    onCompanionClick: () -> Unit,
    onBubbleClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SpeechBubble(text = message, onClick = onBubbleClick)
        Spacer(modifier = Modifier.height(EqSpacing.l))
        StageOrb(companionStyle = companionStyle, companionBeard = companionBeard, onCompanionClick = onCompanionClick)
    }
}

@Composable
private fun StageOrb(
    companionStyle: CompanionStyle,
    companionBeard: Boolean,
    onCompanionClick: () -> Unit,
) {
    val colors = LocalEqColors.current
    val sceneState = rememberLayerSceneState()
    Box(
        modifier = Modifier.fillMaxWidth().height(252.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(266.dp)) { drawStageHalo(colors) }
        Box(
            modifier = Modifier
                .size(230.dp)
                .eqPanelSurface(shape = CircleShape, elevated = true, lens = false),
            contentAlignment = Alignment.Center,
        ) {
            Companion(
                modifier = Modifier.size(194.dp).testTag("welcome_companion"),
                state = sceneState,
                style = EqCompanionStyle.valueOf(companionStyle.name),
                mood = LumiMood.HAPPY,
                bakhriHasBeard = companionBeard,
                onClick = {
                    sceneState.trigger(SceneTrigger.Success)
                    onCompanionClick()
                },
            )
        }
        StageChips(colors = colors)
    }
}

@Composable
private fun BoxScope.StageChips(colors: com.equilux.core.design.tokens.EqColors) {
    FeatureChip(
        label = stringResource(R.string.welcome_chip_move),
        icon = EqIcons.MoveSteps,
        tint = colors.data.steps.deep,
        tintFill = colors.data.steps.fill,
        phase = 0,
        modifier = Modifier.align(Alignment.CenterStart).offset(x = 4.dp, y = (-42).dp),
    )
    FeatureChip(
        label = stringResource(R.string.welcome_chip_fuel),
        icon = EqIcons.Fuel,
        tint = colors.data.calories.deep,
        tintFill = colors.data.calories.fill,
        phase = 1,
        modifier = Modifier.align(Alignment.CenterEnd).offset(x = (-4).dp, y = (-8).dp),
    )
    FeatureChip(
        label = stringResource(R.string.welcome_chip_rest),
        icon = EqIcons.Sleep,
        tint = colors.data.sleep.deep,
        tintFill = colors.data.sleep.fill,
        phase = 2,
        modifier = Modifier.align(Alignment.BottomEnd).offset(x = (-18).dp, y = (-6).dp),
    )
}

private fun DrawScope.drawStageHalo(colors: com.equilux.core.design.tokens.EqColors) {
    val center = Offset(size.width / 2f, size.height / 2f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(colors.accentContainer.copy(alpha = 0.9f), colors.accent.copy(alpha = 0.12f), Color.Transparent),
            center = center,
            radius = size.minDimension * 0.54f,
        ),
        radius = size.minDimension * 0.54f,
        center = center,
    )
    drawCircle(
        color = colors.accent.copy(alpha = 0.22f),
        radius = size.minDimension * 0.46f,
        center = center,
        style = Stroke(1.4.dp.toPx()),
    )
    drawCircle(
        color = colors.accent.copy(alpha = 0.10f),
        radius = size.minDimension * 0.52f,
        center = center,
        style = Stroke(1.dp.toPx()),
    )
    val dots = listOf(
        Offset(center.x - size.width * 0.44f, center.y - size.height * 0.22f) to colors.data.warning.deep,
        Offset(center.x + size.width * 0.40f, center.y - size.height * 0.34f) to colors.data.sleep.deep,
        Offset(center.x + size.width * 0.44f, center.y + size.height * 0.28f) to colors.accent,
        Offset(center.x - size.width * 0.34f, center.y + size.height * 0.38f) to colors.data.calories.deep,
    )
    dots.forEachIndexed { index, (point, color) ->
        drawCircle(
            color = color.copy(alpha = 0.55f),
            radius = (
                if (index % 2 ==
                    0
                ) {
                    4.dp
                } else {
                    3.dp
                }
            ).toPx(),
            center = point,
        )
        drawCircle(
            color = color.copy(alpha = 0.20f),
            radius = (
                if (index % 2 ==
                    0
                ) {
                    7.dp
                } else {
                    5.5.dp
                }
            ).toPx(),
            center = point,
        )
    }
}

@Composable
private fun FeatureChip(
    label: String,
    icon: ImageVector,
    tint: Color,
    tintFill: Color,
    phase: Int,
    modifier: Modifier = Modifier,
) {
    val colors = LocalEqColors.current
    val motion = LocalEqMotion.current
    val calm = LocalCalmMode.current
    val progress = rememberChipFloat(enabled = !motion.reduced && !calm, phase = phase)
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .graphicsLayer {
                val wave = progress?.value ?: 0.5f
                translationY = (wave - 0.5f) * 10.dp.toPx()
            }.eqPanelSurface(shape = shape, elevated = true, lens = false, tint = colors.surfaceElevated)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier.size(22.dp).clip(CircleShape).background(tintFill),
            contentAlignment = Alignment.Center,
        ) {
            EqIcon(icon = icon, contentDescription = null, tint = tint, size = 13.dp)
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.ink,
        )
    }
}

@Composable
private fun rememberChipFloat(
    enabled: Boolean,
    phase: Int,
): State<Float>? {
    if (!enabled) return null
    val transition = rememberInfiniteTransition(label = "featureChipFloat")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, delayMillis = phase * 420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "featureChipFloatValue",
    )
}

@Composable
private fun SpeechBubble(
    text: String,
    onClick: () -> Unit,
) {
    val colors = LocalEqColors.current
    val bubbleColor = lerp(
        colors.surfaceElevated,
        colors.accentContainer,
        if (colors.isDark) 0.42f else 0.52f,
    )
    val shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomEnd = 22.dp, bottomStart = 8.dp)
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            SpeechBubbleBody(text = text, onClick = onClick, shape = shape, bubbleColor = bubbleColor)
            Canvas(modifier = Modifier.size(width = 18.dp, height = 8.dp)) {
                val tail = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width, 0f)
                    lineTo(size.width * 0.5f, size.height)
                    close()
                }
                drawPath(path = tail, color = bubbleColor)
            }
        }
    }
}

@Composable
private fun SpeechBubbleBody(
    text: String,
    onClick: () -> Unit,
    shape: RoundedCornerShape,
    bubbleColor: Color,
) {
    val colors = LocalEqColors.current
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .widthIn(min = 208.dp, max = 306.dp)
            .pressScale(interaction, pressedScale = 0.99f)
            .shadow(
                elevation = 8.dp,
                shape = shape,
                clip = false,
                ambientColor = colors.ink.copy(alpha = 0.06f),
                spotColor = colors.ink.copy(alpha = 0.08f),
            ).clip(shape)
            .background(bubbleColor)
            .border(1.dp, colors.accent.copy(alpha = 0.14f), shape)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .testTag("welcome_bubble")
            .padding(horizontal = 20.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = text,
            transitionSpec = {
                (
                    fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                        slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 5 }
                ) togetherWith
                    (
                        fadeOut(tween(130, easing = FastOutSlowInEasing)) +
                            slideOutVertically(tween(150, easing = FastOutSlowInEasing)) { -it / 5 }
                    )
            },
            label = "welcomeSpeech",
        ) { line ->
            Text(
                text = line,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Medium,
                    lineHeight = 22.sp,
                ),
                color = colors.ink,
                textAlign = TextAlign.Center,
            )
        }
    }
}
