package com.equilux.core.domain.data

import com.equilux.core.domain.nutrition.ActivityLevel
import com.equilux.core.domain.nutrition.Experience
import com.equilux.core.domain.nutrition.Goal
import com.equilux.core.domain.nutrition.Sex
import com.equilux.core.domain.wellness.InsightEngine
import com.equilux.core.domain.wellness.InsightInput
import com.equilux.core.domain.wellness.MealEntry
import com.equilux.core.domain.wellness.SleepEntry
import com.equilux.core.domain.wellness.WellnessSnapshot
import com.equilux.core.domain.wellness.WorkoutEntry
import com.equilux.core.domain.wellness.bedtimeStdDevMinutes
import com.equilux.core.domain.wellness.buildWeeklyRecap
import com.equilux.core.domain.wellness.calculateBalance
import com.equilux.core.domain.wellness.companionReactionForStreak
import com.equilux.core.domain.wellness.stepStreaks
import com.equilux.core.domain.wellness.stickerForStreak
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BalanceAndDelightTest {
    private val profile = UserProfile(
        id = "u",
        sex = Sex.FEMALE,
        birthDate = "1996-01-01",
        heightCm = 165.0,
        weightKg = 60.0,
        activityLevel = ActivityLevel.LIGHT,
        goal = Goal.MAINTAIN,
        targetWeightKg = null,
        weeklyRateKg = 0.0,
        experience = Experience.BEGINNER,
        stepGoal = 8000,
        kcalTarget = 1900.0,
        proteinTargetG = 100.0,
        carbsTargetG = 220.0,
        fatTargetG = 55.0,
        waterGoalMl = 2100,
    )

    @Test
    fun balanceReportContainsBurnIntakeAndBodyEstimates() {
        val report =
            calculateBalance(
                profile,
                ageYears = 30,
                intakeKcal = 1800.0,
                todaySteps = 8000,
                workoutMinutes = 40,
                sessionsLast7Days = 3,
                proteinG = 100.0,
            )
        assertTrue(report.totalBurnKcal > report.baselineBurnKcal)
        assertTrue(report.stepBurnKcal > 0.0)
        assertTrue(report.gymBurnKcal > 0.0)
        assertEquals(1800.0, report.intakeKcal, 0.001)
        assertTrue(report.musclePotentialG > 0.0)
    }

    @Test
    fun insightsRespectToneAndBannedPhrases() {
        val insights = InsightEngine.generate(InsightInput(0, 8000, 200, 2100, 0, 0.0, 100.0, 300, 0))
        assertTrue(insights.isNotEmpty())
        for (insight in insights) {
            for (banned in InsightEngine.bannedPhrases()) {
                assertFalse(insight.contains(banned, ignoreCase = true))
            }
        }
    }

    @Test
    fun streaksStickersAndReactionsFollowThresholds() {
        val today = LocalDate.of(2026, 12, 18)
        val days = (0..2).map { offset ->
            StepDay(today.minusDays(offset.toLong()).toString(), 9000, 0.0, 0.0, goalAtTime = 8000)
        }
        val streaks = stepStreaks(days, today, 8000)
        assertEquals(3, streaks.currentStepsStreak)
        assertEquals(3, streaks.bestStepsStreak)
        assertEquals("three_leaf", stickerForStreak(3))
        assertEquals("week_spark", stickerForStreak(7))
        assertEquals("happy", companionReactionForStreak(4))
        assertEquals("proud", companionReactionForStreak(9))
    }

    @Test
    fun bedtimeConsistencyComputesStandardDeviationAcrossMidnight() {
        val nights = listOf(
            SleepEntry("1", "2026-12-15", 23 * 60, 7 * 60),
            SleepEntry("2", "2026-12-16", 23 * 60 + 15, 7 * 60),
            SleepEntry("3", "2026-12-17", 22 * 60 + 45, 7 * 60),
            SleepEntry("4", "2026-12-18", 23 * 60 + 15, 7 * 60),
        )
        val deviation = bedtimeStdDevMinutes(nights)
        assertEquals(12.4, deviation ?: 0.0, 0.5)
        assertEquals(null, bedtimeStdDevMinutes(nights.take(3)))
    }

    @Test
    fun weeklyRecapAggregatesRealWeek() {
        val today = LocalDate.of(2026, 12, 18)
        val days = listOf(
            StepDay(today.toString(), 7000, 0.0, 0.0, goalAtTime = 8000),
            StepDay(today.minusDays(1).toString(), 9000, 0.0, 0.0, goalAtTime = 8000),
        )
        val wellness = WellnessSnapshot(
            meals = listOf(MealEntry("m", today.toString(), "lunch", "Lunch", 600)),
            workouts = listOf(WorkoutEntry("w", today.toString(), "Push", durationMinutes = 40)),
            sleep = listOf(SleepEntry("s", today.toString(), 23 * 60, 7 * 60)),
            waterByDate = mapOf(today.toString() to 2000),
        )
        val recap = buildWeeklyRecap(days, wellness, today)
        assertEquals(16000, recap.totalSteps)
        assertEquals(8000, recap.averageSteps)
        assertEquals(1, recap.workouts)
        assertEquals(600, recap.totalCaloriesKcal)
        assertEquals(8.0, recap.averageSleepHours, 0.01)
        assertTrue(recap.headline.isNotBlank())
    }
}
