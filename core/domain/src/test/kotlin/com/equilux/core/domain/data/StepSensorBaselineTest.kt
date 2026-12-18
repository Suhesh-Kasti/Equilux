package com.equilux.core.domain.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class StepSensorBaselineTest {
    @Test
    fun firstReadingStartsAtZeroSteps() {
        val next = StepSensorCalculator.next(null, "boot-1", rawValue = 4200)
        assertEquals("boot-1", next.bootId)
        assertEquals(4200L, next.baseline)
        assertEquals(0L, next.stepsSinceBoot())
    }

    @Test
    fun sameBootAccumulatesSinceBaseline() {
        val start = StepSensorCalculator.next(null, "boot-1", rawValue = 4200)
        val later = StepSensorCalculator.next(start, "boot-1", rawValue = 4800)
        assertEquals(4200L, later.baseline)
        assertEquals(600L, later.stepsSinceBoot())
    }

    @Test
    fun rebootRebasesCounter() {
        val start = StepSensorCalculator.next(null, "boot-1", rawValue = 4800)
        val rebooted = StepSensorCalculator.next(start, "boot-2", rawValue = 900)
        assertEquals("boot-2", rebooted.bootId)
        assertEquals(900L, rebooted.baseline)
        assertEquals(0L, rebooted.stepsSinceBoot())
    }

    @Test
    fun counterResetOnSameBootRebases() {
        val start = StepSensorCalculator.next(null, "boot-1", rawValue = 9000)
        val reset = StepSensorCalculator.next(start, "boot-1", rawValue = 100)
        assertEquals(100L, reset.baseline)
        assertEquals(0L, reset.stepsSinceBoot())
    }

    @Test
    fun aggregateMapsToLocalDateAndClampsNegatives() {
        val aggregate = StepDayAggregate(LocalDate.of(2026, 12, 17), 6500, 4400.0, 210.0)
        val day = aggregate.toStepDay(goalAtTime = 8000, clientUpdated = 123L)
        assertEquals("2026-12-17", day.localDate)
        assertEquals(6500, day.steps)
        assertEquals(4400.0, day.distanceM, 0.001)
        assertEquals(StepSource.HC, day.source)
        assertEquals(123L, day.clientUpdated)
        val negative = StepDayAggregate(LocalDate.of(2026, 12, 17), -5, -1.0, -2.0)
        assertEquals(0, negative.toStepDay(8000).steps)
    }
}
