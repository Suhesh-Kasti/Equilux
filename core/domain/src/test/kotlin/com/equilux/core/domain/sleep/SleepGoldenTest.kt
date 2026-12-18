package com.equilux.core.domain.sleep

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.LocalTime

class SleepGoldenTest {
    @Test
    fun typicalNightScores94() {
        val score = sleepScore(
            totalHours = 7.5,
            goalHours = 8.0,
            bedtimeStdDevMinutes = 20.0,
            nightsWithBedtimes = 7,
            stagesKnown = true,
            awakeShare = 0.08,
        )
        assertEquals(94, score)
    }

    @Test
    fun shortNightWithoutStagesScores72() {
        val score = sleepScore(
            totalHours = 6.0,
            goalHours = 8.0,
            bedtimeStdDevMinutes = 60.0,
            nightsWithBedtimes = 7,
            stagesKnown = false,
            awakeShare = 0.0,
        )
        assertEquals(72, score)
    }

    @Test
    fun oversleepScores95() {
        val score = sleepScore(
            totalHours = 10.5,
            goalHours = 8.0,
            bedtimeStdDevMinutes = 30.0,
            nightsWithBedtimes = 7,
            stagesKnown = true,
            awakeShare = 0.05,
        )
        assertEquals(95, score)
    }

    @Test
    fun tooFewNightsGivesConsistency20() {
        assertEquals(20.0, sleepConsistencyScore(bedtimeStdDevMinutes = 10.0, nightsWithBedtimes = 3), 0.0)
    }

    @Test
    fun napRuleFlags80MinuteAfternoonSession() {
        assertTrue(isNap(LocalTime.of(14, 0), 80))
        assertFalse(isNap(LocalTime.of(22, 0), 80))
        assertFalse(isNap(LocalTime.of(14, 0), 90))
    }

    @Test
    fun overnightSessionsWithSmallGapMerge() {
        val start = LocalDateTime.of(2026, 12, 16, 23, 0)
        val sessions = listOf(
            SleepSessionSpan(start, LocalDateTime.of(2026, 12, 17, 2, 0)),
            SleepSessionSpan(LocalDateTime.of(2026, 12, 17, 2, 20), LocalDateTime.of(2026, 12, 17, 6, 30)),
        )
        val merged = mergeNightSessions(sessions)
        assertEquals(1, merged.size)
        assertEquals(450L, merged.first().durationMinutes)
    }
}
