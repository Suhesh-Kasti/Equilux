package com.equilux.core.design.tokens

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

@Immutable
class EqMotion(
    val reduced: Boolean,
) {
    fun <T> snappy(): FiniteAnimationSpec<T> =
        if (reduced) tween(durationMillis = 120) else spring(dampingRatio = 0.85f, stiffness = 700f)

    fun <T> smooth(): FiniteAnimationSpec<T> =
        if (reduced) tween(durationMillis = 120) else spring(dampingRatio = 1.0f, stiffness = 300f)

    fun <T> bouncy(): FiniteAnimationSpec<T> =
        if (reduced) tween(durationMillis = 120) else spring(dampingRatio = 0.65f, stiffness = 400f)

    fun moment(): FiniteAnimationSpec<Float> =
        tween(
            durationMillis = if (reduced) 120 else 950,
            easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f),
        )

    val fadeShort: FiniteAnimationSpec<Float>
        get() = tween(durationMillis = if (reduced) 120 else 150)

    val emphasized: FiniteAnimationSpec<Float>
        get() = tween(
            durationMillis = if (reduced) 120 else 400,
            easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f),
        )

    val ringFill: FiniteAnimationSpec<Float>
        get() = tween(durationMillis = if (reduced) 120 else 900)
}

val LocalEqMotion = staticCompositionLocalOf { EqMotion(reduced = false) }

val LocalCalmMode = staticCompositionLocalOf { false }
