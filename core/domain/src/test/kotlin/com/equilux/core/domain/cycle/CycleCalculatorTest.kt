package com.equilux.core.domain.cycle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class CycleCalculatorTest {
    private val start = LocalDate.of(2026, 12, 1)

    @Test
    fun menstrualPhaseOnDayTwo() {
        val result = CycleCalculator.predict(start, 28, 5, LocalDate.of(2026, 12, 2))!!
        assertEquals(2, result.cycleDay)
        assertEquals(CyclePhase.MENSTRUAL, result.phase)
        assertEquals(LocalDate.of(2026, 12, 29), result.nextPeriodDate)
        assertEquals(27L, result.daysUntilNextPeriod)
    }

    @Test
    fun ovulationWindowIsEstimateAroundMidCycle() {
        val result = CycleCalculator.predict(start, 28, 5, LocalDate.of(2026, 12, 15))!!
        assertEquals(15, result.cycleDay)
        assertEquals(CyclePhase.OVULATION, result.phase)
        assertEquals(LocalDate.of(2026, 12, 13), result.fertileStart)
        assertEquals(LocalDate.of(2026, 12, 16), result.fertileEnd)
    }

    @Test
    fun rollsOverToNextCycleAndLutealPhase() {
        val result = CycleCalculator.predict(start, 28, 5, LocalDate.of(2026, 12, 23))!!
        assertEquals(23, result.cycleDay)
        assertEquals(CyclePhase.LUTEAL, result.phase)
        assertEquals(LocalDate.of(2026, 12, 29), result.nextPeriodDate)

        val nextCycle = CycleCalculator.predict(start, 28, 5, LocalDate.of(2026, 12, 30))!!
        assertEquals(2, nextCycle.cycleDay)
        assertEquals(CyclePhase.MENSTRUAL, nextCycle.phase)
        assertEquals(LocalDate.of(2027, 1, 26), nextCycle.nextPeriodDate)
    }

    @Test
    fun rejectsInvalidInputs() {
        assertNull(CycleCalculator.predict(start, 10, 5, LocalDate.of(2026, 12, 2)))
        assertNull(CycleCalculator.predict(start, 28, 28, LocalDate.of(2026, 12, 2)))
        assertNull(CycleCalculator.predict(start, 28, 5, LocalDate.of(2026, 11, 30)))
    }
}
