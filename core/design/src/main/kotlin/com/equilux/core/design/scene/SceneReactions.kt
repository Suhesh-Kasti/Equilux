package com.equilux.core.design.scene

import kotlin.math.cos
import kotlin.math.exp

internal data class SceneReactions(
    val tap: Float = 0f,
    val add: Float = 0f,
    val success: Float = 0f,
    val complete: Float = 0f,
    val error: Float = 0f,
) {
    val kick: Float
        get() = tap * 0.85f + add * 0.95f + success * 1.05f + complete * 1.15f + error * 0.6f

    companion object {
        val Zero = SceneReactions()
    }
}

internal data class SceneReactionTransform(
    val scale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val rotationZ: Float = 0f,
)

internal fun sceneReactions(
    triggers: Map<SceneTrigger, Long>,
    nowNanos: Long,
): SceneReactions {
    var tap = 0f
    var add = 0f
    var success = 0f
    var complete = 0f
    var error = 0f
    for ((trigger, start) in triggers) {
        val elapsed = (nowNanos - start) / 1_000_000_000f
        val value = sceneReactionPulse(trigger, elapsed)
        when (trigger) {
            SceneTrigger.Tap -> tap += value
            SceneTrigger.Add -> add += value
            SceneTrigger.Success -> success += value
            SceneTrigger.Complete -> complete += value
            SceneTrigger.Error -> error += value
        }
    }
    return SceneReactions(tap = tap, add = add, success = success, complete = complete, error = error)
}

private data class TriggerPulseSpec(
    val duration: Float,
    val decay: Float,
    val frequency: Float,
)

private fun triggerPulseSpec(trigger: SceneTrigger): TriggerPulseSpec =
    when (trigger) {
        SceneTrigger.Tap -> TriggerPulseSpec(duration = 1.1f, decay = 5.5f, frequency = 10f)
        SceneTrigger.Add -> TriggerPulseSpec(duration = 1.8f, decay = 2.2f, frequency = 5.5f)
        SceneTrigger.Success -> TriggerPulseSpec(duration = 2f, decay = 2f, frequency = 7f)
        SceneTrigger.Complete -> TriggerPulseSpec(duration = 2.6f, decay = 1.4f, frequency = 4.2f)
        SceneTrigger.Error -> TriggerPulseSpec(duration = 1.3f, decay = 4.8f, frequency = 11f)
    }

internal fun sceneReactionPulse(
    trigger: SceneTrigger,
    elapsedSeconds: Float,
): Float {
    val spec = triggerPulseSpec(trigger)
    if (elapsedSeconds !in 0f..spec.duration) return 0f
    return exp(-spec.decay * elapsedSeconds) * cos(spec.frequency * elapsedSeconds)
}

internal fun sceneReactionTransform(
    reactions: SceneReactions,
    depth: Float,
): SceneReactionTransform {
    val weight = 0.55f + depth.coerceIn(0f, 1f) * 0.55f
    val scale = 1f + (
        0.10f * reactions.tap +
            0.06f * reactions.add +
            0.07f * reactions.success +
            0.15f * reactions.complete -
            0.05f * reactions.error
    ) * weight
    val offsetX = (9f * reactions.success + 4f * reactions.complete - 5f * reactions.error) * weight
    val offsetY = (4f * reactions.tap - 16f * reactions.add - 22f * reactions.complete) * weight
    val rotationZ = (10f * reactions.success + 15f * reactions.complete + 8f * reactions.error) * weight
    return SceneReactionTransform(
        scale = scale,
        offsetX = offsetX,
        offsetY = offsetY,
        rotationZ = rotationZ,
    )
}
