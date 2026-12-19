package com.equilux.core.domain.wellness

import com.equilux.core.domain.data.StepDay
import com.equilux.core.domain.data.UserProfile
import com.equilux.core.domain.nutrition.WorkoutIntensity
import com.equilux.core.domain.nutrition.bmrKcal
import com.equilux.core.domain.nutrition.energyBalance
import com.equilux.core.domain.nutrition.energyFactor
import com.equilux.core.domain.nutrition.estimateBodyChange
import com.equilux.core.domain.nutrition.gymKcal
import com.equilux.core.domain.nutrition.musclePotentialDailyG
import com.equilux.core.domain.nutrition.proteinFactor
import com.equilux.core.domain.nutrition.stepKcal
import com.equilux.core.domain.nutrition.trainingFactor
import java.time.LocalDate
import java.time.Period

data class BalanceReport(
    val baselineBurnKcal: Double,
    val stepBurnKcal: Double,
    val gymBurnKcal: Double,
    val totalBurnKcal: Double,
    val intakeKcal: Double,
    val balanceKcal: Double,
    val fatChangeG: Double,
    val leanChangeG: Double,
    val musclePotentialG: Double,
)

fun calculateBalance(
    profile: UserProfile,
    ageYears: Int,
    intakeKcal: Double,
    todaySteps: Int,
    workoutMinutes: Int,
    sessionsLast7Days: Int,
    proteinG: Double,
): BalanceReport {
    val bmr = bmrKcal(profile.sex, ageYears.coerceAtLeast(1), profile.heightCm, profile.weightKg)
    val stepBurn = stepKcal(todaySteps, profile.sex, profile.heightCm, profile.weightKg)
    val gymBurn = if (workoutMinutes > 0) {
        gymKcal(WorkoutIntensity.MODERATE, profile.weightKg, workoutMinutes.toDouble())
    } else {
        0.0
    }
    val energy = energyBalance(bmr, stepBurn, gymBurn, intakeKcal)
    val potential = musclePotentialDailyG(profile.weightKg, profile.experience, profile.sex)
    val proteinPerKg = if (profile.weightKg > 0) proteinG / profile.weightKg else 0.0
    val body = estimateBodyChange(
        potentialG = potential,
        trainingFactor = trainingFactor(sessionsLast7Days),
        proteinFactor = proteinFactor(proteinPerKg),
        energyFactor = energyFactor(energy.balanceKcal, energy.burnKcal, profile.experience),
        balanceKcal = energy.balanceKcal,
    )
    return BalanceReport(
        baselineBurnKcal = energy.baselineKcal,
        stepBurnKcal = energy.stepKcal,
        gymBurnKcal = energy.gymKcal,
        totalBurnKcal = energy.burnKcal,
        intakeKcal = energy.intakeKcal,
        balanceKcal = energy.balanceKcal,
        fatChangeG = body.fatChangeG,
        leanChangeG = body.leanChangeG,
        musclePotentialG = potential,
    )
}

fun ageFromBirthDate(
    birthDate: String,
    today: LocalDate = LocalDate.now(),
): Int = runCatching { Period.between(LocalDate.parse(birthDate), today).years }.getOrDefault(25)

data class InsightInput(
    val steps: Int,
    val stepGoal: Int,
    val waterMl: Int,
    val waterGoalMl: Int,
    val caloriesKcal: Int,
    val proteinG: Double,
    val proteinGoalG: Double,
    val sleepMinutes: Int,
    val workouts: Int,
)

object InsightEngine {
    private val bannedPhrases = listOf("lazy", "cheat", "bad", "should have", "guilty", "failure", "failed")

    fun generate(input: InsightInput): List<String> {
        val insights = mutableListOf<String>()
        val stepPct = if (input.stepGoal > 0) input.steps * 100 / input.stepGoal else 0
        when {
            input.steps <= 0 -> insights += "No steps logged yet. A short walk when you are ready counts."
            stepPct >= 100 -> insights += "Step goal reached today with ${input.steps} steps. Nice steady work."
            else -> insights += "You are at $stepPct percent of your step goal. A short walk can close the gap."
        }
        if (input.waterGoalMl > 0) {
            val waterPct = input.waterMl * 100 / input.waterGoalMl
            if (waterPct < 60) {
                insights += "Water is at $waterPct percent of your goal. Keep a glass nearby."
            } else {
                insights += "Hydration is on track at $waterPct percent of your goal."
            }
        }
        if (input.proteinGoalG > 0 && input.caloriesKcal > 0 && input.proteinG < input.proteinGoalG * 0.7) {
            insights += "Protein is a little under target today. A protein-rich snack can help."
        }
        if (input.sleepMinutes > 0 && input.sleepMinutes < 420) {
            insights += "Sleep was under seven hours. A calmer evening can help tonight."
        }
        if (input.workouts > 0) {
            insights += "Workout logged today. Leave a little room for recovery."
        }
        return insights.filter { text -> bannedPhrases.none { text.contains(it, ignoreCase = true) } }
    }

    fun bannedPhrases(): List<String> = bannedPhrases
}

data class StreakSummary(
    val currentStepsStreak: Int,
    val bestStepsStreak: Int,
    val loggingStreak: Int,
)

fun stepStreaks(
    days: List<StepDay>,
    today: LocalDate,
    defaultGoal: Int,
): StreakSummary =
    StreakSummary(
        currentStepsStreak = currentStepStreak(days, today, defaultGoal),
        bestStepsStreak = bestStepStreak(days, defaultGoal),
        loggingStreak = loggingStreak(days, today),
    )

private fun bestStepStreak(
    days: List<StepDay>,
    defaultGoal: Int,
): Int {
    val parsed = days
        .mapNotNull { day ->
            runCatching { LocalDate.parse(day.localDate) }.getOrNull()?.let { it to day }
        }.sortedBy { it.first }
    var best = 0
    var run = 0
    var previous: LocalDate? = null
    for ((date, day) in parsed) {
        val goal = day.goalAtTime.takeIf { it > 0 } ?: defaultGoal
        val met = day.steps >= goal && day.steps > 0
        run = if (met) {
            if (previous != null && date == previous.plusDays(1)) run + 1 else 1
        } else {
            0
        }
        best = maxOf(best, run)
        previous = date
    }
    return best
}

private fun currentStepStreak(
    days: List<StepDay>,
    today: LocalDate,
    defaultGoal: Int,
): Int {
    val byDate = days.associateBy { it.localDate }
    var current = 0
    var cursor = today
    var keepGoing = true
    while (keepGoing) {
        val day = byDate[cursor.toString()]
        if (day == null) {
            keepGoing = false
        } else {
            val goal = day.goalAtTime.takeIf { it > 0 } ?: defaultGoal
            if (day.steps < goal || day.steps <= 0) {
                keepGoing = false
            } else {
                current++
                cursor = cursor.minusDays(1)
            }
        }
    }
    return current
}

private fun loggingStreak(
    days: List<StepDay>,
    today: LocalDate,
): Int {
    val byDate = days.associateBy { it.localDate }
    var logging = 0
    var cursor = today
    while (byDate.containsKey(cursor.toString())) {
        logging++
        cursor = cursor.minusDays(1)
    }
    return logging
}

fun stickerForStreak(days: Int): String? =
    when {
        days >= 30 -> "month_mountain"
        days >= 7 -> "week_spark"
        days >= 3 -> "three_leaf"
        else -> null
    }

fun companionReactionForStreak(streak: Int): String =
    when {
        streak >= 7 -> "proud"
        streak >= 3 -> "happy"
        else -> "calm"
    }

data class WeeklyRecap(
    val totalSteps: Int,
    val averageSteps: Int,
    val daysWithSteps: Int,
    val workouts: Int,
    val totalCaloriesKcal: Int,
    val averageCaloriesKcal: Int,
    val averageSleepHours: Double,
    val averageWaterMl: Int,
    val headline: String,
)

fun buildWeeklyRecap(
    days: List<StepDay>,
    wellness: WellnessSnapshot,
    today: LocalDate,
): WeeklyRecap {
    val start = today.minusDays(6).toString()
    val end = today.toString()
    val weekDays = days.filter { it.localDate in start..end }
    val active = weekDays.filter { it.steps > 0 }
    val totalSteps = weekDays.sumOf { it.steps }
    val meals = wellness.meals.filter { it.localDate in start..end }
    val mealsByDay = meals.groupBy { it.localDate }
    val sleep = wellness.sleep.filter { it.localDate in start..end }.distinctBy { it.localDate }
    val water = wellness.waterByDate.filterKeys { it in start..end }
    val avgSleep = if (sleep.isEmpty()) {
        0.0
    } else {
        sleep.sumOf { sleepMinutes(it.bedtimeMinutes, it.wakeMinutes) } /
            sleep.size /
            60.0
    }
    val workouts = wellness.workouts.count { it.localDate in start..end }
    val headline = when {
        active.isEmpty() && workouts == 0 -> "A fresh week is ready when you are."
        workouts >= 3 -> "Strong week: $workouts workouts and $totalSteps steps."
        totalSteps >= 7000 * 5 -> "Steady week with $totalSteps steps logged."
        else -> "Keep building: $totalSteps steps and $workouts workouts this week."
    }
    return WeeklyRecap(
        totalSteps = totalSteps,
        averageSteps = if (active.isEmpty()) 0 else totalSteps / active.size,
        daysWithSteps = active.size,
        workouts = workouts,
        totalCaloriesKcal = meals.sumOf { it.kcal },
        averageCaloriesKcal = if (mealsByDay.isEmpty()) 0 else meals.sumOf { it.kcal } / mealsByDay.size,
        averageSleepHours = avgSleep,
        averageWaterMl = if (water.isEmpty()) 0 else water.values.sum() / water.size,
        headline = headline,
    )
}
