package com.equilux.core.domain.nutrition

enum class Sex {
    MALE,
    FEMALE,
    UNSPECIFIED,
}

enum class ActivityLevel(
    val factor: Double,
    val defaultStepGoal: Int,
) {
    SEDENTARY(1.2, 6000),
    LIGHT(1.375, 8000),
    MODERATE(1.55, 10000),
    VERY_ACTIVE(1.725, 12000),
}

enum class Goal { LOSE, MAINTAIN, GAIN }

enum class Experience(
    val monthlyPct: Double,
) {
    BEGINNER(0.01),
    INTERMEDIATE(0.005),
    ADVANCED(0.0025),
}

enum class WorkoutIntensity(
    val met: Double,
) {
    LIGHT(3.0),
    MODERATE(4.5),
    HARD(6.0),
}
