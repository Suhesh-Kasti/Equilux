package com.equilux.core.design.scene

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun dropShape(
    w: Float,
    h: Float,
): Path =
    Path().apply {
        moveTo(w * 0.5f, h * 0.10f)
        cubicTo(w * 0.80f, h * 0.42f, w * 0.82f, h * 0.64f, w * 0.5f, h * 0.86f)
        cubicTo(w * 0.18f, h * 0.64f, w * 0.20f, h * 0.42f, w * 0.5f, h * 0.10f)
        close()
    }

internal fun flameShape(
    w: Float,
    h: Float,
    scale: Float = 1f,
): Path =
    Path().apply {
        val top = h * (0.50f - 0.38f * scale)
        moveTo(w * 0.5f, top)
        cubicTo(w * 0.76f, h * 0.34f, w * 0.84f, h * 0.56f, w * 0.68f, h * 0.78f)
        cubicTo(w * 0.62f, h * 0.88f, w * 0.38f, h * 0.88f, w * 0.32f, h * 0.78f)
        cubicTo(w * 0.16f, h * 0.56f, w * 0.24f, h * 0.36f, w * 0.35f, h * 0.28f)
        cubicTo(w * 0.38f, h * 0.40f, w * 0.44f, h * 0.34f, w * 0.5f, top)
        close()
    }

internal fun heartShape(
    w: Float,
    h: Float,
): Path =
    Path().apply {
        moveTo(w * 0.5f, h * 0.84f)
        cubicTo(w * 0.10f, h * 0.58f, w * 0.16f, h * 0.26f, w * 0.36f, h * 0.24f)
        cubicTo(w * 0.45f, h * 0.23f, w * 0.5f, h * 0.32f, w * 0.5f, h * 0.38f)
        cubicTo(w * 0.5f, h * 0.32f, w * 0.55f, h * 0.23f, w * 0.64f, h * 0.24f)
        cubicTo(w * 0.84f, h * 0.26f, w * 0.90f, h * 0.58f, w * 0.5f, h * 0.84f)
        close()
    }

internal fun crescentShape(
    w: Float,
    h: Float,
): Path =
    Path().apply {
        moveTo(w * 0.58f, h * 0.14f)
        cubicTo(w * 0.28f, h * 0.20f, w * 0.18f, h * 0.50f, w * 0.34f, h * 0.72f)
        cubicTo(w * 0.44f, h * 0.88f, w * 0.68f, h * 0.88f, w * 0.80f, h * 0.74f)
        cubicTo(w * 0.56f, h * 0.78f, w * 0.38f, h * 0.56f, w * 0.44f, h * 0.32f)
        cubicTo(w * 0.46f, h * 0.25f, w * 0.52f, h * 0.19f, w * 0.58f, h * 0.14f)
        close()
    }

internal fun starShape(
    center: Offset,
    radius: Float,
    innerRatio: Float = 0.38f,
    points: Int = 4,
): Path =
    Path().apply {
        val total = points * 2
        for (i in 0 until total) {
            val angle = (i * 360f / total - 90f) * PI.toFloat() / 180f
            val r = if (i % 2 == 0) radius else radius * innerRatio
            val x = center.x + cos(angle) * r
            val y = center.y + sin(angle) * r
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

internal fun blobShape(
    w: Float,
    h: Float,
): Path =
    Path().apply {
        moveTo(w * 0.50f, h * 0.16f)
        cubicTo(w * 0.76f, h * 0.14f, w * 0.86f, h * 0.36f, w * 0.84f, h * 0.56f)
        cubicTo(w * 0.82f, h * 0.80f, w * 0.62f, h * 0.88f, w * 0.48f, h * 0.86f)
        cubicTo(w * 0.28f, h * 0.84f, w * 0.14f, h * 0.70f, w * 0.16f, h * 0.48f)
        cubicTo(w * 0.17f, h * 0.28f, w * 0.30f, h * 0.18f, w * 0.50f, h * 0.16f)
        close()
    }

internal fun cloudShape(
    w: Float,
    h: Float,
): Path =
    Path().apply {
        moveTo(w * 0.22f, h * 0.66f)
        cubicTo(w * 0.18f, h * 0.50f, w * 0.30f, h * 0.38f, w * 0.42f, h * 0.42f)
        cubicTo(w * 0.46f, h * 0.24f, w * 0.68f, h * 0.24f, w * 0.70f, h * 0.43f)
        cubicTo(w * 0.84f, h * 0.42f, w * 0.88f, h * 0.64f, w * 0.72f, h * 0.70f)
        lineTo(w * 0.30f, h * 0.70f)
        cubicTo(w * 0.24f, h * 0.70f, w * 0.22f, h * 0.68f, w * 0.22f, h * 0.66f)
        close()
    }

internal fun shoeUpperShape(
    w: Float,
    h: Float,
): Path =
    Path().apply {
        moveTo(w * 0.14f, h * 0.66f)
        lineTo(w * 0.18f, h * 0.52f)
        cubicTo(w * 0.26f, h * 0.36f, w * 0.34f, h * 0.34f, w * 0.44f, h * 0.40f)
        cubicTo(w * 0.50f, h * 0.44f, w * 0.54f, h * 0.50f, w * 0.62f, h * 0.54f)
        cubicTo(w * 0.74f, h * 0.58f, w * 0.84f, h * 0.60f, w * 0.88f, h * 0.66f)
        lineTo(w * 0.86f, h * 0.74f)
        lineTo(w * 0.14f, h * 0.74f)
        close()
    }
