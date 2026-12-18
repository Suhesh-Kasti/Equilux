package com.equilux.core.design.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.equilux.core.design.R
import com.equilux.core.design.tokens.EqColorPair
import com.equilux.core.design.tokens.LocalEqColors
import com.equilux.core.design.tokens.LocalEqMotion

@Composable
fun MoodFaceIcon(
    level: Int,
    modifier: Modifier = Modifier,
    selected: Boolean = true,
    onClick: (() -> Unit)? = null,
    size: Dp = 44.dp,
) {
    val colors = LocalEqColors.current
    val motion = LocalEqMotion.current
    val pair = moodColors(level, colors.data.warning, colors.data.sleep, colors.data.positive)
    val targetCurve = when (level.coerceIn(1, 5)) {
        1 -> -0.55f
        2 -> -0.25f
        3 -> 0f
        4 -> 0.35f
        else -> 0.65f
    }
    val curve = animateFloatAsState(
        targetValue = targetCurve,
        animationSpec = motion.bouncy(),
        label = "moodMouth",
    )
    val clickModifier = if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
    val labels = stringArrayResource(R.array.design_mood_labels)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .then(clickModifier)
            .semantics { contentDescription = labels[level.coerceIn(1, 5) - 1] },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size)) {
            drawMoodFace(
                pair = pair,
                selected = selected,
                curve = curve.value,
                accent = colors.accent,
            )
        }
    }
}

private fun DrawScope.drawMoodFace(
    pair: EqColorPair,
    selected: Boolean,
    curve: Float,
    accent: Color,
) {
    val w = size.width
    val h = size.height
    drawCircle(color = pair.fill, radius = w * 0.44f, center = center)
    drawCircle(color = pair.deep, radius = w * 0.44f, center = center, style = Stroke(w * 0.06f))
    if (selected) {
        drawCircle(color = accent, radius = w * 0.49f, center = center, style = Stroke(w * 0.035f))
    }
    val eyeY = h * 0.42f
    drawCircle(color = pair.deep, radius = w * 0.05f, center = Offset(w * 0.36f, eyeY))
    drawCircle(color = pair.deep, radius = w * 0.05f, center = Offset(w * 0.64f, eyeY))
    drawCircle(color = pair.deep.copy(alpha = 0.22f), radius = w * 0.07f, center = Offset(w * 0.27f, h * 0.57f))
    drawCircle(color = pair.deep.copy(alpha = 0.22f), radius = w * 0.07f, center = Offset(w * 0.73f, h * 0.57f))
    val mouth = Path().apply {
        moveTo(w * 0.33f, h * 0.63f)
        quadraticTo(w * 0.5f, h * (0.63f + curve * 0.27f), w * 0.67f, h * 0.63f)
    }
    drawPath(path = mouth, color = pair.deep, style = Stroke(w * 0.055f, cap = StrokeCap.Round))
}

private fun moodColors(
    level: Int,
    warning: EqColorPair,
    sleep: EqColorPair,
    positive: EqColorPair,
): EqColorPair =
    when (level.coerceIn(1, 5)) {
        1, 2 -> warning
        3 -> sleep
        else -> positive
    }
