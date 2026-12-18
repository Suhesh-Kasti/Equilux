package com.equilux.app.feature.history

import com.equilux.core.domain.data.StepDay
import com.equilux.core.domain.sleep.sleepScore
import com.equilux.core.domain.wellness.MealEntry
import com.equilux.core.domain.wellness.MoodEntry
import com.equilux.core.domain.wellness.SleepEntry
import com.equilux.core.domain.wellness.WellnessSnapshot
import com.equilux.core.domain.wellness.WorkoutEntry
import com.equilux.core.domain.wellness.sleepMinutes
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

data class DayHistorySummary(
    val date: LocalDate,
    val steps: Int,
    val stepGoal: Int,
    val distanceM: Double,
    val activeKcal: Double,
    val meals: List<MealEntry>,
    val caloriesKcal: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Double,
    val waterMl: Int,
    val sleep: SleepEntry?,
    val sleepScore: Int?,
    val workouts: List<WorkoutEntry>,
    val mood: MoodEntry?,
) {
    val stepPercent: Int get() = if (stepGoal > 0) (steps * 100f / stepGoal).roundToInt() else 0
    val sleepMinutes: Int get() = sleep?.let { sleepMinutes(it.bedtimeMinutes, it.wakeMinutes) } ?: 0
}

data class MonthHistorySummary(
    val daysWithSteps: Int,
    val totalSteps: Int,
    val averageSteps: Int,
    val totalCaloriesKcal: Int,
    val averageCaloriesKcal: Int,
    val workoutCount: Int,
    val averageSleepHours: Double,
    val averageWaterMl: Int,
)

fun buildDaySummary(
    date: LocalDate,
    stepDay: StepDay?,
    wellness: WellnessSnapshot,
    defaultStepGoal: Int,
    sleepGoalHours: Float = wellness.sleepGoalHours,
): DayHistorySummary {
    val key = date.toString()
    val meals = wellness.meals.filter { it.localDate == key }
    val sleep = wellness.sleep.lastOrNull { it.localDate == key }
    val sleepHours = sleep?.let { sleepMinutes(it.bedtimeMinutes, it.wakeMinutes) / 60.0 }
    val score = sleepHours?.let {
        sleepScore(
            totalHours = it,
            goalHours = sleepGoalHours.toDouble().coerceAtLeast(1.0),
            bedtimeStdDevMinutes = null,
            nightsWithBedtimes = 0,
            stagesKnown = sleep.deepMinutes + sleep.remMinutes > 0,
            awakeShare = 0.05,
        )
    }
    return DayHistorySummary(
        date = date,
        steps = stepDay?.steps ?: 0,
        stepGoal = stepDay?.goalAtTime?.takeIf { it > 0 } ?: defaultStepGoal,
        distanceM = stepDay?.distanceM ?: 0.0,
        activeKcal = stepDay?.activeKcal ?: 0.0,
        meals = meals.reversed(),
        caloriesKcal = meals.sumOf { it.kcal },
        proteinG = meals.sumOf { it.proteinG },
        carbsG = meals.sumOf { it.carbsG },
        fatG = meals.sumOf { it.fatG },
        fiberG = meals.sumOf { it.fiberG },
        waterMl = wellness.waterFor(key),
        sleep = sleep,
        sleepScore = score,
        workouts = wellness.workouts.filter { it.localDate == key }.reversed(),
        mood = wellness.moods.lastOrNull { it.localDate == key },
    )
}

fun buildMonthSummary(
    month: YearMonth,
    stepDays: List<StepDay>,
    wellness: WellnessSnapshot,
): MonthHistorySummary {
    val start = month.atDay(1).toString()
    val end = month.atEndOfMonth().toString()
    val days = stepDays.filter { it.localDate in start..end }
    val activeStepDays = days.filter { it.steps > 0 }
    val meals = wellness.meals.filter { it.localDate in start..end }
    val mealsByDay = meals.groupBy { it.localDate }
    val sleep = wellness.sleep.filter { it.localDate in start..end }
    val water = wellness.waterByDate.filterKeys { it in start..end }
    return MonthHistorySummary(
        daysWithSteps = activeStepDays.size,
        totalSteps = days.sumOf { it.steps },
        averageSteps = if (activeStepDays.isEmpty()) 0 else days.sumOf { it.steps } / activeStepDays.size,
        totalCaloriesKcal = meals.sumOf { it.kcal },
        averageCaloriesKcal = if (mealsByDay.isEmpty()) 0 else meals.sumOf { it.kcal } / mealsByDay.size,
        workoutCount = wellness.workouts.count { it.localDate in start..end },
        averageSleepHours = if (sleep.isEmpty()) {
            0.0
        } else {
            sleep.sumOf { sleepMinutes(it.bedtimeMinutes, it.wakeMinutes) } / sleep.size / 60.0
        },
        averageWaterMl = if (water.isEmpty()) 0 else water.values.sum() / water.size,
    )
}
