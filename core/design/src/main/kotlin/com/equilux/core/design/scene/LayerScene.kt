package com.equilux.core.design.scene

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.equilux.core.design.tokens.LocalCalmMode
import com.equilux.core.design.tokens.LocalEqMotion
import kotlinx.coroutines.isActive

@Composable
fun LayerScene(
    state: LayerSceneState,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: LayerSceneScope.() -> Unit,
) {
    val motion = LocalEqMotion.current
    val calm = LocalCalmMode.current
    val reduced = calm || motion.reduced
    val animate = !reduced
    val scope = remember { LayerSceneScope() }
    scope.layers.clear()
    scope.content()

    SceneClock(animate = animate, state = state)
    SceneGyroscope(animate = animate, state = state)

    val tapModifier = Modifier.pointerInput(onClick) {
        detectTapGestures(
            onPress = {
                state.pressed.value = true
                tryAwaitRelease()
                state.pressed.value = false
            },
            onTap = {
                state.trigger(SceneTrigger.Tap)
                onClick?.invoke()
            },
        )
    }
    val dragModifier = if (animate) {
        Modifier.pointerInput(state) {
            detectDragGestures(
                onDragStart = { state.dragging = true },
                onDragEnd = { state.endDrag() },
                onDragCancel = { state.endDrag() },
                onDrag = { change, dragAmount ->
                    change.consume()
                    state.addDrag(
                        dx = dragAmount.x / 140.dp.toPx(),
                        dy = dragAmount.y / 140.dp.toPx(),
                    )
                },
            )
        }
    } else {
        Modifier
    }
    Box(modifier = modifier.then(tapModifier).then(dragModifier)) {
        scope.layers.forEachIndexed { index, layer ->
            key(layer.id) {
                SceneLayerView(layer = layer, index = index, state = state, animate = animate)
            }
        }
    }
}

@Composable
private fun SceneClock(
    animate: Boolean,
    state: LayerSceneState,
) {
    LaunchedEffect(animate) {
        if (!animate) return@LaunchedEffect
        var last = withInfiniteAnimationFrameNanos { it }
        while (isActive) {
            withInfiniteAnimationFrameNanos { now ->
                val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
                last = now
                state.step(dt, now)
            }
        }
    }
}

@Composable
private fun SceneGyroscope(
    animate: Boolean,
    state: LayerSceneState,
) {
    val context = LocalContext.current
    DisposableEffect(animate, context) {
        if (!animate) return@DisposableEffect onDispose {}
        val manager =
            context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return@DisposableEffect onDispose {}
        val sensor = manager.getDefaultSensor(Sensor.TYPE_GYROSCOPE) ?: return@DisposableEffect onDispose {}
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                state.onGyro(event.values[0], event.values[1], event.timestamp)
            }

            override fun onAccuracyChanged(
                sensor: Sensor?,
                accuracy: Int,
            ) = Unit
        }
        manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose { manager.unregisterListener(listener) }
    }
}

@Composable
private fun SceneLayerView(
    layer: SceneLayer,
    index: Int,
    state: LayerSceneState,
    animate: Boolean,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val now = state.frameNanos.longValue
                val timeSeconds = now / 1_000_000_000f
                val phase = sceneIdlePhase(layer.idle, layer.id, index, timeSeconds)
                val idle = sceneIdleTransform(layer.idle, phase, animate)
                val reactions = if (animate) state.reactionsFor(layer, now) else SceneReactions.Zero
                val reaction = sceneReactionTransform(reactions, layer.depth)
                val tx = if (animate) state.tiltX() else 0f
                val ty = if (animate) state.tiltY() else 0f
                val press = if (state.pressed.value) 0.985f else 1f
                val baseScale = idle.scale * reaction.scale * press
                scaleX = baseScale
                scaleY = baseScale
                translationX = tx * layer.depth * 12.dp.toPx() + reaction.offsetX.dp.toPx()
                translationY = ty * layer.depth * 8.dp.toPx() +
                    idle.offsetY.toPx() +
                    reaction.offsetY.dp.toPx()
                rotationY = tx * layer.depth * 6f
                rotationX = -ty * layer.depth * 6f
                rotationZ = tx * layer.depth * 3f + idle.rotation + reaction.rotationZ
                alpha = idle.alpha
                cameraDistance = 12f * density
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val frame = state.frameFor(layer, index, reduced = !animate)
            layer.draw.invoke(this, frame)
        }
    }
}
