package com.equilux.app.feature.today

import com.equilux.core.design.components.WeekBarEntry

data class TodayUiState(
    val greeting: String = "",
    val steps: Int = 0,
    val stepGoal: Int = 8000,
    val distanceText: String = "0.0 km",
    val stepKcalText: String = "0 kcal",
    val caloriesEaten: Int = 0,
    val calorieGoal: Int = 2000,
    val proteinCurrent: Float = 0f,
    val proteinGoal: Float = 0f,
    val carbsCurrent: Float = 0f,
    val carbsGoal: Float = 0f,
    val fatCurrent: Float = 0f,
    val fatGoal: Float = 0f,
    val waterLitres: Float = 0f,
    val waterGoalLitres: Float = 2.5f,
    val planTitle: String = "",
    val planSubtitle: String = "",
    val planMetric: String = "",
    val planProgress: String = "",
    val sleepText: String = "",
    val sleepScore: Int = 0,
    val insightTitle: String = "",
    val insightBody: String = "",
    val insightAction: String = "",
    val weekEntries: List<WeekBarEntry> = emptyList(),
    val weekDaysMet: Int = 0,
    val dailyBalanceKcal: Int = 0,
    val workoutMinutesToday: Int = 0,
    val workoutLoggedToday: Boolean = false,
    val weekMetrics: List<TodayDayMetrics> = emptyList(),
) {
    val stepProgress: Float
        get() = if (stepGoal > 0) steps.toFloat() / stepGoal else 0f
}

data class TodayDayMetrics(
    val localDate: String,
    val label: String,
    val steps: Int,
    val stepGoal: Int,
    val caloriesKcal: Int,
    val sleepMinutes: Int,
    val workoutMinutes: Int,
)
