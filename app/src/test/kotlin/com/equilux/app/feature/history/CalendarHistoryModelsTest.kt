package com.equilux.app.feature.history

import com.equilux.core.domain.data.StepDay
import com.equilux.core.domain.wellness.MealEntry
import com.equilux.core.domain.wellness.SleepEntry
import com.equilux.core.domain.wellness.WellnessSnapshot
import com.equilux.core.domain.wellness.WorkoutEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class CalendarHistoryModelsTest {
    private val date = LocalDate.of(2026, 9, 12)

    @Test
    fun daySummaryCombinesEveryMetricForOneDate() {
        val wellness = WellnessSnapshot(
            sleep = listOf(SleepEntry("s", "2026-09-12", 23 * 60, 7 * 60, deepMinutes = 90, remMinutes = 100)),
            workouts = listOf(WorkoutEntry("w", "2026-09-12", "Push day", listOf("Chest"), 45, "moderate", 310)),
            meals = listOf(
                MealEntry("m1", "2026-09-12", "lunch", "Rice bowl", 520, 25.0, 60.0, 14.0, fiberG = 6.0),
                MealEntry("m2", "2026-09-12", "snack", "Curd", 150, 8.0, 12.0, 5.0),
            ),
            waterByDate = mapOf("2026-09-12" to 1750),
        )
        val summary =
            buildDaySummary(date, StepDay("2026-09-12", 9000, 6858.0, 360.0, goalAtTime = 8000), wellness, 8000)
        assertEquals(9000, summary.steps)
        assertEquals(113, summary.stepPercent)
        assertEquals(670, summary.caloriesKcal)
        assertEquals(33.0, summary.proteinG, 0.001)
        assertEquals(6.0, summary.fiberG, 0.001)
        assertEquals(1750, summary.waterMl)
        assertEquals(480, summary.sleepMinutes)
        assertNotNull(summary.sleepScore)
        assertEquals(1, summary.workouts.size)
        assertEquals(2, summary.meals.size)
    }

    @Test
    fun monthSummaryAggregatesOnlySelectedMonth() {
        val month = YearMonth.of(2026, 9)
        val steps = listOf(
            StepDay("2026-09-01", 4000, 0.0, 120.0, goalAtTime = 8000),
            StepDay("2026-09-12", 8000, 0.0, 240.0, goalAtTime = 8000),
            StepDay("2026-10-01", 500, 0.0, 10.0, goalAtTime = 8000),
        )
        val wellness = WellnessSnapshot(
            meals = listOf(
                MealEntry("a", "2026-09-12", "lunch", "A", 600),
                MealEntry("b", "2026-09-13", "dinner", "B", 400),
                MealEntry("c", "2026-10-01", "lunch", "C", 999),
            ),
            workouts = listOf(
                WorkoutEntry("w1", "2026-09-12", "Push", durationMinutes = 40),
                WorkoutEntry("w2", "2026-10-02", "Pull", durationMinutes = 30),
            ),
            waterByDate = mapOf("2026-09-12" to 2000, "2026-09-13" to 1000, "2026-10-01" to 500),
            sleep = listOf(SleepEntry("s", "2026-09-12", 23 * 60, 7 * 60)),
        )
        val summary = buildMonthSummary(month, steps, wellness)
        assertEquals(2, summary.daysWithSteps)
        assertEquals(12000, summary.totalSteps)
        assertEquals(6000, summary.averageSteps)
        assertEquals(1000, summary.totalCaloriesKcal)
        assertEquals(500, summary.averageCaloriesKcal)
        assertEquals(1, summary.workoutCount)
        assertEquals(1500, summary.averageWaterMl)
        assertEquals(8.0, summary.averageSleepHours, 0.01)
    }
}
