package com.equilux.core.design.scene

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneReactionTest {
    @Test
    fun eachTriggerHasDistinctMotionSignature() {
        val sampleSeconds = 0.02f
        val tap = transformFor(SceneTrigger.Tap, sampleSeconds)
        val add = transformFor(SceneTrigger.Add, sampleSeconds)
        val success = transformFor(SceneTrigger.Success, sampleSeconds)
        val complete = transformFor(SceneTrigger.Complete, sampleSeconds)

        assertNotEquals(tap.scale, add.scale)
        assertTrue(add.offsetY < -1f)
        assertTrue(success.offsetX > 1f)
        assertTrue(success.rotationZ != 0f)
        assertTrue(complete.rotationZ != success.rotationZ)
        assertTrue(complete.scale > tap.scale)
        assertTrue(tap.offsetY > 0f)
    }

    @Test
    fun triggersStayActiveThroughTheirDurationThenSettle() {
        val earlyTap = sceneReactionPulse(SceneTrigger.Tap, 0.02f)
        val earlyAdd = sceneReactionPulse(SceneTrigger.Add, 0.02f)
        val earlySuccess = sceneReactionPulse(SceneTrigger.Success, 0.02f)
        val earlyComplete = sceneReactionPulse(SceneTrigger.Complete, 0.02f)
        val afterComplete = sceneReactionPulse(SceneTrigger.Complete, 2.8f)
        assertNotEquals(0f, earlyTap)
        assertNotEquals(0f, earlyAdd)
        assertNotEquals(0f, earlySuccess)
        assertNotEquals(0f, earlyComplete)
        assertEquals(0f, afterComplete)
    }

    private fun transformFor(
        trigger: SceneTrigger,
        elapsedSeconds: Float,
    ): SceneReactionTransform {
        val pulse = sceneReactionPulse(trigger, elapsedSeconds)
        val reactions = when (trigger) {
            SceneTrigger.Tap -> SceneReactions(tap = pulse)
            SceneTrigger.Add -> SceneReactions(add = pulse)
            SceneTrigger.Success -> SceneReactions(success = pulse)
            SceneTrigger.Complete -> SceneReactions(complete = pulse)
            SceneTrigger.Error -> SceneReactions(error = pulse)
        }
        return sceneReactionTransform(reactions, 0.6f)
    }
}
