package com.equilux.core.domain.wellness

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable

@Serializable
data class SleepEntry(
    val id: String,
    val localDate: String,
    val bedtimeMinutes: Int,
    val wakeMinutes: Int,
    val deepMinutes: Int = 0,
    val remMinutes: Int = 0,
    val source: String = "manual",
)

@Serializable
data class MoodEntry(
    val localDate: String,
    val mood: Int,
    val energy: Int,
)

@Serializable
data class WorkoutEntry(
    val id: String,
    val localDate: String,
    val name: String,
    val muscleGroups: List<String> = emptyList(),
    val durationMinutes: Int,
    val intensity: String = "moderate",
    val kcalEstimate: Int = 0,
    val startedAt: Long = 0L,
    val finishedAt: Long = 0L,
)

@Serializable
data class MealEntry(
    val id: String,
    val localDate: String,
    val mealType: String = "snack",
    val title: String,
    val kcal: Int,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val source: String = "manual",
    val needsReview: Boolean = false,
    val fiberG: Double = 0.0,
    val micronutrients: Map<String, Double> = emptyMap(),
    val itemsJson: String = "",
)

@Serializable
data class WorkoutPlan(
    val id: String,
    val weekday: Int,
    val name: String,
    val muscles: List<String> = emptyList(),
    val restDay: Boolean = false,
)

@Serializable
data class AiSettings(
    val protocol: String = "openai",
    val baseUrl: String = "https://api.openai.com/v1",
    val model: String = "",
    val dailyCap: Int = 20,
    val usedToday: Int = 0,
    val usedDate: String = "",
    val consentAccepted: Boolean = false,
)

@Serializable
data class LivePillSettings(
    val enabled: Boolean = false,
    val slots: Map<String, String> = emptyMap(),
    val calorieStartMinute: Int = 6 * 60,
    val calorieEndMinute: Int = 18 * 60,
    val stepsStartMinute: Int = 18 * 60,
    val stepsEndMinute: Int = 6 * 60,
    val defaultMode: String = "STEPS",
    val showSleepTimer: Boolean = true,
    val showWorkoutTimer: Boolean = true,
)

@Serializable
data class PillReminder(
    val id: String,
    val name: String,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean = true,
)

@Serializable
data class WellnessSnapshot(
    val sleep: List<SleepEntry> = emptyList(),
    val moods: List<MoodEntry> = emptyList(),
    val workouts: List<WorkoutEntry> = emptyList(),
    val meals: List<MealEntry> = emptyList(),
    val waterByDate: Map<String, Int> = emptyMap(),
    val plans: List<WorkoutPlan> = emptyList(),
    val activeWorkoutId: String? = null,
    val activeWorkoutStartedAt: Long? = null,
    val activeWorkoutName: String? = null,
    val aiSettings: AiSettings = AiSettings(),
    val livePill: LivePillSettings = LivePillSettings(),
    val lastInsight: String = "",
    val sleepGoalHours: Float = 8f,
    val sleepStartedAt: Long? = null,
    val pillReminders: List<PillReminder> = emptyList(),
    val plannedExercises: List<PlannedExercise> = emptyList(),
    val workoutAdvice: String = "",
    val workoutAdviceDate: String = "",
) {
    fun waterFor(localDate: String): Int = waterByDate[localDate] ?: 0

    fun mealsFor(localDate: String): List<MealEntry> = meals.filter { it.localDate == localDate }

    fun sleepFor(localDate: String): SleepEntry? = sleep.lastOrNull { it.localDate == localDate }
}

interface WellnessRepository {
    val snapshot: Flow<WellnessSnapshot>

    suspend fun update(transform: (WellnessSnapshot) -> WellnessSnapshot)
}

fun sleepMinutes(
    bedtimeMinutes: Int,
    wakeMinutes: Int,
): Int {
    val bed = Math.floorMod(bedtimeMinutes, MINUTES_PER_DAY)
    val wake = Math.floorMod(wakeMinutes, MINUTES_PER_DAY)
    val diff = wake - bed
    return if (diff > 0) diff else diff + MINUTES_PER_DAY
}

fun waterTargetProgress(
    waterMl: Int,
    goalMl: Int,
): Float = if (goalMl > 0) (waterMl.toFloat() / goalMl).coerceIn(0f, 1f) else 0f

private const val MINUTES_PER_DAY = 24 * 60
