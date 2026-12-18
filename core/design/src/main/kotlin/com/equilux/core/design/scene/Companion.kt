package com.equilux.core.design.scene

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import com.equilux.core.design.tokens.EqColors
import com.equilux.core.design.tokens.LocalEqColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun Companion(
    modifier: Modifier = Modifier,
    state: LayerSceneState = rememberLayerSceneState(),
    style: EqCompanionStyle = EqCompanionStyle.BAKHRI,
    mood: LumiMood = LumiMood.IDLE,
    play: Int = 0,
    bakhriHasBeard: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val colors = LocalEqColors.current
    LaunchedEffect(play) {
        if (play > 0) {
            val trigger = when (mood) {
                LumiMood.DRINK -> SceneTrigger.Add
                LumiMood.HOP, LumiMood.HAPPY -> SceneTrigger.Success
                else -> SceneTrigger.Tap
            }
            state.trigger(trigger)
        }
    }
    Box(modifier = modifier) {
        LayerScene(state = state, onClick = onClick) {
            layer("shadow", 0.05f, companionShadowIdle(style)) { drawLumiShadow(colors) }
            layer(
                "body",
                0.45f,
                companionBodyIdle(style),
                setOf(SceneTrigger.Success, SceneTrigger.Add, SceneTrigger.Tap),
            ) { frame -> drawLumiBody(style, frame, colors, bakhriHasBeard) }
            layer(
                "face",
                0.75f,
                companionFaceIdle(style),
                setOf(
                    SceneTrigger.Tap,
                    SceneTrigger.Add,
                    SceneTrigger.Success,
                    SceneTrigger.Complete,
                ),
            ) { frame ->
                drawLumiFace(frame, style, mood, colors)
            }
            layer(
                "extras",
                0.95f,
                companionExtrasIdle(style),
                setOf(SceneTrigger.Success, SceneTrigger.Add),
            ) { frame ->
                drawLumiExtras(frame, style, mood, colors)
            }
        }
    }
}

private fun companionShadowIdle(style: EqCompanionStyle): LayerIdle =
    when (style) {
        EqCompanionStyle.BLOB -> LayerIdle.Breathe(amp = 0.028f, periodMs = 5600)
        EqCompanionStyle.CLOUD -> LayerIdle.Breathe(amp = 0.025f, periodMs = 6600)
        EqCompanionStyle.MOON -> LayerIdle.Breathe(amp = 0.022f, periodMs = 7200)
        EqCompanionStyle.SPROUT -> LayerIdle.Breathe(amp = 0.026f, periodMs = 5800)
        EqCompanionStyle.STAR -> LayerIdle.Breathe(amp = 0.020f, periodMs = 5000)
        EqCompanionStyle.BUNNY -> LayerIdle.Breathe(amp = 0.025f, periodMs = 6100)
        EqCompanionStyle.DEWDROP -> LayerIdle.Breathe(amp = 0.026f, periodMs = 6800)
        EqCompanionStyle.BAKHRI -> LayerIdle.Breathe(amp = 0.028f, periodMs = 6300)
    }

private fun companionBodyIdle(style: EqCompanionStyle): LayerIdle =
    when (style) {
        EqCompanionStyle.BLOB -> LayerIdle.Breathe(amp = 0.032f, periodMs = 5200)
        EqCompanionStyle.CLOUD -> LayerIdle.Float(amp = 3.dp, periodMs = 6200)
        EqCompanionStyle.MOON -> LayerIdle.Float(amp = 2.6.dp, periodMs = 7000)
        EqCompanionStyle.SPROUT -> LayerIdle.Breathe(amp = 0.022f, periodMs = 5100)
        EqCompanionStyle.STAR -> LayerIdle.Breathe(amp = 0.024f, periodMs = 4600)
        EqCompanionStyle.BUNNY -> LayerIdle.Float(amp = 2.4.dp, periodMs = 5700)
        EqCompanionStyle.DEWDROP -> LayerIdle.Float(amp = 2.6.dp, periodMs = 6500)
        EqCompanionStyle.BAKHRI -> LayerIdle.Breathe(amp = 0.030f, periodMs = 5900)
    }

private fun companionFaceIdle(style: EqCompanionStyle): LayerIdle =
    when (style) {
        EqCompanionStyle.BLOB -> LayerIdle.Float(amp = 2.0.dp, periodMs = 5200)
        EqCompanionStyle.CLOUD -> LayerIdle.Float(amp = 3.0.dp, periodMs = 6200)
        EqCompanionStyle.MOON -> LayerIdle.Float(amp = 2.8.dp, periodMs = 7000)
        EqCompanionStyle.SPROUT -> LayerIdle.Float(amp = 1.5.dp, periodMs = 5100)
        EqCompanionStyle.STAR -> LayerIdle.Float(amp = 2.0.dp, periodMs = 4600)
        EqCompanionStyle.BUNNY -> LayerIdle.Float(amp = 2.6.dp, periodMs = 5700)
        EqCompanionStyle.DEWDROP -> LayerIdle.Float(amp = 2.4.dp, periodMs = 6500)
        EqCompanionStyle.BAKHRI -> LayerIdle.Float(amp = 2.2.dp, periodMs = 5900)
    }

private fun companionExtrasIdle(style: EqCompanionStyle): LayerIdle =
    when (style) {
        EqCompanionStyle.STAR -> LayerIdle.Shimmer(periodMs = 7000)
        EqCompanionStyle.DEWDROP -> LayerIdle.Shimmer(periodMs = 8200)
        else -> LayerIdle.None
    }

private fun DrawScope.drawLumiShadow(colors: EqColors) {
    drawOval(
        color = colors.ink.copy(alpha = if (colors.isDark) 0.22f else 0.09f),
        topLeft = Offset(size.width * 0.26f, size.height * 0.80f),
        size = Size(size.width * 0.48f, size.height * 0.09f),
    )
}

private fun DrawScope.drawLumiBody(
    style: EqCompanionStyle,
    frame: LayerFrame,
    colors: EqColors,
    bakhriHasBeard: Boolean,
) {
    when (style) {
        EqCompanionStyle.BLOB -> drawLumiBlob(frame, colors)
        EqCompanionStyle.CLOUD -> drawLumiCloud(frame, colors)
        EqCompanionStyle.MOON -> drawLumiMoon(frame, colors)
        EqCompanionStyle.SPROUT -> drawSproutBody(frame, colors)
        EqCompanionStyle.STAR -> drawStarBody(frame, colors)
        EqCompanionStyle.BUNNY -> drawBunnyBody(frame, colors)
        EqCompanionStyle.DEWDROP -> drawDewdropBody(frame, colors)
        EqCompanionStyle.BAKHRI -> drawBakhriBody(frame, colors, bakhriHasBeard)
    }
}

private fun DrawScope.drawLumiBlob(
    frame: LayerFrame,
    colors: EqColors,
) {
    val w = size.width
    val h = size.height
    val body = blobShape(w, h)
    val sway = sin(frame.timeSeconds * 0.95f) * w * 0.018f + frame.kick * w * 0.025f
    translate(left = sway, top = sin(frame.timeSeconds * 1.1f) * h * 0.008f) {
        drawPath(
            path = body,
            brush = Brush.verticalGradient(
                listOf(colors.accentContainer, colors.accent.copy(alpha = 0.75f)),
                0f,
                h * 0.9f,
            ),
        )
        drawPath(path = body, color = colors.accent, style = Stroke(w * 0.022f))
        drawOval(
            color = Color.White.copy(alpha = 0.38f),
            topLeft = Offset(w * 0.32f, h * 0.26f),
            size = Size(w * 0.12f, h * 0.08f),
        )
    }
}

private fun DrawScope.drawLumiCloud(
    frame: LayerFrame,
    colors: EqColors,
) {
    val w = size.width
    val h = size.height
    val body = cloudShape(w, h)
    val driftX = sin(frame.timeSeconds * 0.55f) * w * 0.028f
    val driftY = cos(frame.timeSeconds * 0.45f) * h * 0.012f
    translate(left = driftX, top = driftY) {
        drawPath(
            path = body,
            brush = Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.95f), colors.accentContainer),
                0f,
                h * 0.8f,
            ),
        )
        drawPath(path = body, color = colors.accent, style = Stroke(w * 0.022f))
        drawCircle(color = Color.White.copy(alpha = 0.6f), radius = w * 0.035f, center = Offset(w * 0.38f, h * 0.44f))
        val puff = 0.6f + 0.4f * sin(frame.timeSeconds * 0.9f)
        drawCircle(
            color = Color.White.copy(alpha = 0.32f * puff),
            radius = w * 0.055f,
            center = Offset(w * 0.70f, h * 0.54f),
        )
    }
}

private fun DrawScope.drawLumiMoon(
    frame: LayerFrame,
    colors: EqColors,
) {
    val sleep = colors.data.sleep
    val w = size.width
    val h = size.height
    val body = crescentShape(w, h)
    val floatX = sin(frame.timeSeconds * 0.62f) * w * 0.022f
    val floatY = sin(frame.timeSeconds * 0.78f) * h * 0.014f
    translate(left = floatX, top = floatY) {
        drawPath(path = body, color = sleep.fill)
        drawPath(path = body, color = sleep.deep, style = Stroke(w * 0.022f))
        drawCircle(color = sleep.deep.copy(alpha = 0.35f), radius = w * 0.03f, center = Offset(w * 0.68f, h * 0.26f))
    }
    val twinkle = 0.35f + 0.35f * sin(frame.timeSeconds * 0.85f)
    drawCircle(
        color = sleep.deep.copy(alpha = twinkle.coerceIn(0.12f, 0.7f)),
        radius = w * 0.026f,
        center = Offset(w * 0.78f, h * 0.18f),
    )
}

private fun DrawScope.drawLumiFace(
    frame: LayerFrame,
    style: EqCompanionStyle,
    mood: LumiMood,
    colors: EqColors,
) {
    if (style == EqCompanionStyle.BAKHRI) {
        drawBakhriFace(frame, mood, colors)
        return
    }
    val w = size.width
    val h = size.height
    val faceColor = colors.ink
    val metrics = companionFaceMetrics(style)
    val blink = (frame.timeSeconds % 5.6f) > 5.42f
    val eyeY = h * metrics.eyeY
    val leftEye = Offset(w * (0.5f - metrics.eyeSpread), eyeY)
    val rightEye = Offset(w * (0.5f + metrics.eyeSpread), eyeY)
    val eyeRadius = w * 0.028f
    if (blink || mood == LumiMood.SLEEPY) {
        drawLumiClosedEye(leftEye, w, faceColor)
        drawLumiClosedEye(rightEye, w, faceColor)
    } else if (mood == LumiMood.DRINK || mood == LumiMood.HAPPY) {
        drawLumiHappyEye(leftEye, w, faceColor)
        drawLumiHappyEye(rightEye, w, faceColor)
    } else {
        drawCircle(color = faceColor, radius = eyeRadius, center = leftEye)
        drawCircle(color = faceColor, radius = eyeRadius, center = rightEye)
    }
    drawCircle(
        color = colors.data.fat.deep
            .copy(alpha = 0.35f),
        radius = w * 0.04f,
        center = Offset(w * (0.5f - metrics.cheekSpread), h * metrics.cheekY),
    )
    drawCircle(
        color = colors.data.fat.deep
            .copy(alpha = 0.35f),
        radius = w * 0.04f,
        center = Offset(w * (0.5f + metrics.cheekSpread), h * metrics.cheekY),
    )
    drawLumiMouth(mood, w, h, metrics.mouthY, faceColor)
}

private fun DrawScope.drawLumiClosedEye(
    center: Offset,
    w: Float,
    color: Color,
) {
    val path = Path().apply {
        moveTo(center.x - w * 0.045f, center.y)
        quadraticTo(center.x, center.y + w * 0.035f, center.x + w * 0.045f, center.y)
    }
    drawPath(path, color = color, style = Stroke(w * 0.022f, cap = StrokeCap.Round))
}

private fun DrawScope.drawLumiHappyEye(
    center: Offset,
    w: Float,
    color: Color,
) {
    val path = Path().apply {
        moveTo(center.x - w * 0.045f, center.y + w * 0.015f)
        quadraticTo(center.x, center.y - w * 0.04f, center.x + w * 0.045f, center.y + w * 0.015f)
    }
    drawPath(path, color = color, style = Stroke(w * 0.022f, cap = StrokeCap.Round))
}

private fun DrawScope.drawLumiMouth(
    mood: LumiMood,
    w: Float,
    h: Float,
    mouthY: Float,
    color: Color,
) {
    if (mood == LumiMood.DRINK) {
        drawCircle(
            color = color.copy(alpha = 0.85f),
            radius = w * 0.035f,
            center = Offset(
                w * 0.50f,
                h * (mouthY + 0.01f),
            ),
        )
        return
    }
    val curve = when (mood) {
        LumiMood.HAPPY, LumiMood.HOP -> 0.16f
        LumiMood.SLEEPY -> 0.05f
        else -> 0.11f
    }
    val mouth = Path().apply {
        moveTo(w * 0.42f, h * mouthY)
        quadraticTo(w * 0.50f, h * (mouthY + curve), w * 0.58f, h * mouthY)
    }
    drawPath(mouth, color = color, style = Stroke(w * 0.022f, cap = StrokeCap.Round))
}

private fun DrawScope.drawLumiExtras(
    frame: LayerFrame,
    style: EqCompanionStyle,
    mood: LumiMood,
    colors: EqColors,
) {
    val k = frame.kick
    val w = size.width
    val h = size.height
    when (mood) {
        LumiMood.DRINK -> drawLumiDrink(frame, colors)

        LumiMood.SLEEPY -> drawLumiSleepy(colors)

        else -> when (style) {
            EqCompanionStyle.BLOB, EqCompanionStyle.CLOUD, EqCompanionStyle.MOON -> {
                if (k > 0.02f) drawLumiSparkles(k, w, h, colors)
            }

            else -> {
                drawCompanionStyleExtras(frame, style, colors)
            }
        }
    }
}

private fun DrawScope.drawLumiDrink(
    frame: LayerFrame,
    colors: EqColors,
) {
    val water = colors.data.water
    val w = size.width
    val h = size.height
    val dropY = h * 0.62f + 0.02f * h * sin(frame.phase * 2f * PI.toFloat())
    val drop = dropShape(w * 0.12f, h * 0.16f)
    translate(left = w * 0.55f, top = dropY - h * 0.08f) {
        drawPath(drop, color = water.deep)
    }
    val k = frame.kick
    if (k > 0.02f) {
        drawCircle(
            color = water.deep.copy(alpha = (k * 0.5f).coerceIn(0f, 1f)),
            radius = w * 0.12f * (1f + (1f - k.coerceIn(0f, 1f))),
            center = Offset(w * 0.5f, h * 0.68f),
            style = Stroke(w * 0.014f),
        )
    }
}

private fun DrawScope.drawLumiSleepy(colors: EqColors) {
    val w = size.width
    val h = size.height
    val color = colors.data.sleep.deep
    drawPath(starShape(Offset(w * 0.78f, h * 0.24f), w * 0.05f), color = color.copy(alpha = 0.85f))
    drawPath(starShape(Offset(w * 0.20f, h * 0.32f), w * 0.035f), color = color.copy(alpha = 0.6f))
    drawCircle(color = color.copy(alpha = 0.5f), radius = w * 0.018f, center = Offset(w * 0.82f, h * 0.42f))
}

private fun DrawScope.drawLumiSparkles(
    k: Float,
    w: Float,
    h: Float,
    colors: EqColors,
) {
    val color = colors.accent
    val alpha = (k * 0.9f).coerceIn(0f, 1f)
    val spread = 0.36f + 0.10f * (1f - k.coerceIn(0f, 1f))
    val positions = listOf(
        Offset(w * (0.5f - spread), h * 0.28f),
        Offset(w * (0.5f + spread), h * 0.30f),
        Offset(w * 0.22f, h * 0.62f),
    )
    positions.forEachIndexed { index, point ->
        drawPath(starShape(point, w * (0.04f + 0.015f * index)), color = color.copy(alpha = alpha))
    }
}
