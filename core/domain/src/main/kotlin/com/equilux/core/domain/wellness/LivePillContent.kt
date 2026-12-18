package com.equilux.core.domain.wellness

import java.util.Locale
import kotlin.math.sqrt

enum class LivePillMetric { SLEEP, CALORIES, STEPS, WORKOUT }

data class LivePillPayload(
    val title: String,
    val compact: String,
    val headline: String,
    val summary: String,
    val details: String,
    val progressPercent: Int,
    val metric: LivePillMetric,
    val overGoal: Boolean = false,
    val chronometerStartedAt: Long? = null,
)

object LivePillContent {
    fun build(
        hour: Int,
        steps: Int,
        stepGoal: Int,
        caloriesKcal: Int,
        calorieGoal: Int,
        waterMl: Int,
        waterGoalMl: Int,
        sleepMinutes: Int,
        sleepScore: Int,
        activeWorkoutName: String?,
        workoutStartedAt: Long?,
    ): LivePillPayload {
        val safeStepGoal = stepGoal.coerceAtLeast(1)
        val safeCalorieGoal = calorieGoal.coerceAtLeast(1)
        val safeWaterGoal = waterGoalMl.coerceAtLeast(1)
        val sleepHours = sleepMinutes / 60
        val sleepMins = sleepMinutes % 60
        val sleepCompact = if (sleepMinutes > 0) "${sleepHours}h${sleepMins}m" else "0h"
        val waterLitres = String.format(Locale.US, "%.1f", waterMl / 1000f)
        val waterGoalLitres = String.format(Locale.US, "%.1f", safeWaterGoal / 1000f)
        val stepPercent = (steps * 100f / safeStepGoal).toInt().coerceIn(0, 999)
        val sleepPercent = (sleepMinutes * 100f / (8 * 60)).toInt().coerceIn(0, 100)
        val details = buildString {
            append("Steps: $steps of $safeStepGoal\n")
            append("Calories: $caloriesKcal of $safeCalorieGoal kcal\n")
            append("Water: $waterLitres of $waterGoalLitres L\n")
            append("Sleep: $sleepCompact")
            if (sleepMinutes > 0) append(" (score estimate $sleepScore)")
            if (!activeWorkoutName.isNullOrBlank()) append("\nWorkout: $activeWorkoutName")
        }
        if (!activeWorkoutName.isNullOrBlank() && workoutStartedAt != null) {
            return LivePillPayload(
                title = "Workout in progress",
                compact = "Gym",
                headline = activeWorkoutName,
                summary = "Steps $steps / $safeStepGoal  ·  Calories $caloriesKcal kcal  ·  Water $waterLitres L",
                details = details,
                progressPercent = 0,
                metric = LivePillMetric.WORKOUT,
                chronometerStartedAt = workoutStartedAt,
            )
        }
        return when (hour) {
            in 0..5 -> LivePillPayload(
                title = "Sleep · $sleepCompact",
                compact = sleepCompact,
                headline = if (sleepMinutes > 0) "Goal 8h · Score $sleepScore" else "No sleep logged yet",
                summary = "Steps $steps / $safeStepGoal  ·  Calories $caloriesKcal kcal  ·  " +
                    "Water $waterLitres / $waterGoalLitres L",
                details = details,
                progressPercent = sleepPercent,
                metric = LivePillMetric.SLEEP,
            )

            in 6..17 -> LivePillPayload(
                title = "Calories · $caloriesKcal kcal",
                compact = "$caloriesKcal kcal",
                headline = if (caloriesKcal > safeCalorieGoal) {
                    "Over goal by ${caloriesKcal - safeCalorieGoal} kcal"
                } else {
                    "${safeCalorieGoal - caloriesKcal} kcal left of $safeCalorieGoal kcal"
                },
                summary = "Steps $steps / $safeStepGoal  ·  Water $waterLitres / $waterGoalLitres L  ·  " +
                    "Sleep $sleepCompact",
                details = details,
                progressPercent = stepPercent.coerceAtMost(100),
                metric = LivePillMetric.CALORIES,
                overGoal = caloriesKcal > safeCalorieGoal,
            )

            else -> LivePillPayload(
                title = "Steps · $steps of $safeStepGoal",
                compact = steps.toString(),
                headline = if (steps >= safeStepGoal) {
                    "Daily step goal reached  ·  $stepPercent%"
                } else {
                    "${stepPercent.coerceAtMost(100)}% of goal · ${safeStepGoal - steps} steps to go"
                },
                summary = "Calories $caloriesKcal / $safeCalorieGoal kcal  ·  " +
                    "Water $waterLitres / $waterGoalLitres L  ·  Sleep $sleepCompact",
                details = details,
                progressPercent = stepPercent.coerceAtMost(100),
                metric = LivePillMetric.STEPS,
            )
        }
    }
}

fun bedtimeStdDevMinutes(sessions: List<SleepEntry>): Double? {
    if (sessions.size < 4) return null
    val adjusted = sessions.map { entry ->
        val minutes = entry.bedtimeMinutes.coerceIn(0, 1439)
        if (minutes < 720) minutes + 1440 else minutes
    }
    val mean = adjusted.average()
    val variance = adjusted.sumOf { value -> (value - mean) * (value - mean) } / adjusted.size
    return sqrt(variance)
}
