package com.equilux.core.domain.data

import com.equilux.core.domain.wellness.LivePillContent
import com.equilux.core.domain.wellness.LivePillMetric
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LivePillContentTest {
    @Test
    fun earlyMorningShowsSleepAndScore() {
        val pill = LivePillContent.build(3, 0, 8000, 0, 2000, 0, 2500, 450, 88, null, null)
        assertEquals(LivePillMetric.SLEEP, pill.metric)
        assertEquals("7h30m", pill.compact)
        assertTrue(pill.title.contains("Sleep"))
        assertTrue(pill.headline.contains("88"))
        assertTrue(pill.summary.contains("Steps 0 / 8000"))
        assertEquals(93, pill.progressPercent)
    }

    @Test
    fun daytimeShowsCaloriesAndOverGoalState() {
        val normal = LivePillContent.build(13, 5000, 8000, 1450, 2000, 1200, 2500, 450, 88, null, null)
        assertEquals(LivePillMetric.CALORIES, normal.metric)
        assertEquals("1450 kcal", normal.compact)
        assertEquals("550 kcal left of 2000 kcal", normal.headline)
        assertFalse(normal.overGoal)
        val over = LivePillContent.build(13, 5000, 8000, 2300, 2000, 1200, 2500, 450, 88, null, null)
        assertTrue(over.overGoal)
        assertEquals("Over goal by 300 kcal", over.headline)
        assertEquals(62, over.progressPercent)
        val empty = LivePillContent.build(13, 0, 8000, 0, 2000, 0, 2500, 0, 0, null, null)
        assertEquals("0 kcal", empty.compact)
    }

    @Test
    fun eveningShowsStepsProgress() {
        val pill = LivePillContent.build(19, 6420, 8000, 1800, 2000, 2250, 2500, 450, 88, null, null)
        assertEquals(LivePillMetric.STEPS, pill.metric)
        assertEquals("6420", pill.compact)
        assertEquals(80, pill.progressPercent)
        assertTrue(pill.title.contains("6420 of 8000"))
        assertTrue(pill.summary.contains("Calories 1800 / 2000 kcal"))
    }

    @Test
    fun activeWorkoutTakesPriorityWithChronometer() {
        val pill = LivePillContent.build(19, 6420, 8000, 1800, 2000, 2250, 2500, 450, 88, "Push day", 1234L)
        assertEquals(LivePillMetric.WORKOUT, pill.metric)
        assertEquals("Gym", pill.compact)
        assertEquals("Push day", pill.headline)
        assertEquals(1234L, pill.chronometerStartedAt)
    }
}
