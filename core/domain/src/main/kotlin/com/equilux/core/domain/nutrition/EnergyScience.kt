package com.equilux.core.domain.nutrition

import kotlin.math.max
import kotlin.math.min

fun bmrKcal(
    sex: Sex,
    ageYears: Int,
    heightCm: Double,
    weightKg: Double,
): Double {
    require(ageYears > 0) { "ageYears must be positive" }
    require(heightCm > 0.0) { "heightCm must be positive" }
    require(weightKg > 0.0) { "weightKg must be positive" }
    val base = 10.0 * weightKg + 6.25 * heightCm - 5.0 * ageYears
    return when (sex) {
        Sex.MALE -> base + 5.0
        Sex.FEMALE -> base - 161.0
        Sex.UNSPECIFIED -> base - 78.0
    }
}

fun katchMcArdleKcal(leanMassKg: Double): Double = 370.0 + 21.6 * leanMassKg

fun planningTdeeKcal(
    bmrKcal: Double,
    activity: ActivityLevel,
): Double = bmrKcal * activity.factor

fun strideMeters(
    sex: Sex,
    heightCm: Double,
): Double {
    val factor = when (sex) {
        Sex.MALE -> ScienceConstants.STRIDE_FACTOR_MALE
        Sex.FEMALE -> ScienceConstants.STRIDE_FACTOR_FEMALE
        Sex.UNSPECIFIED -> ScienceConstants.STRIDE_FACTOR_UNSPECIFIED
    }
    return heightCm * factor / 100.0
}

fun stepDistanceKm(
    steps: Int,
    sex: Sex,
    heightCm: Double,
): Double = steps.coerceAtLeast(0) * strideMeters(sex, heightCm) / 1000.0

fun stepKcal(
    steps: Int,
    sex: Sex,
    heightCm: Double,
    weightKg: Double,
): Double = ScienceConstants.WALKING_KCAL_PER_KG_KM * weightKg * stepDistanceKm(steps, sex, heightCm)

fun gymKcal(
    intensity: WorkoutIntensity,
    weightKg: Double,
    durationMinutes: Double,
): Double {
    require(durationMinutes >= 0.0) { "durationMinutes must not be negative" }
    val hours = durationMinutes / ScienceConstants.GYM_MINUTES_PER_HOUR
    val netMet = (intensity.met - 1.0).coerceAtLeast(0.0)
    return netMet * weightKg * hours * ScienceConstants.ACTIVE_FRACTION
}

data class EnergyBalance(
    val baselineKcal: Double,
    val stepKcal: Double,
    val gymKcal: Double,
    val burnKcal: Double,
    val intakeKcal: Double,
    val balanceKcal: Double,
)

fun energyBalance(
    bmrKcal: Double,
    stepKcal: Double,
    gymKcal: Double,
    intakeKcal: Double,
): EnergyBalance {
    val baseline = bmrKcal * ScienceConstants.BASELINE_ACTIVITY_FACTOR
    val burn = baseline + stepKcal + gymKcal
    return EnergyBalance(
        baselineKcal = baseline,
        stepKcal = stepKcal,
        gymKcal = gymKcal,
        burnKcal = burn,
        intakeKcal = intakeKcal,
        balanceKcal = intakeKcal - burn,
    )
}

data class CalorieFloorResult(
    val kcal: Double,
    val floorApplied: Boolean,
    val safetyNote: String?,
)

fun calorieFloorKcal(
    sex: Sex,
    bmrKcal: Double,
    goal: Goal,
): Double {
    val sexFloor = when (sex) {
        Sex.MALE -> ScienceConstants.CALORIE_FLOOR_MALE
        Sex.FEMALE -> ScienceConstants.CALORIE_FLOOR_FEMALE
        Sex.UNSPECIFIED -> ScienceConstants.CALORIE_FLOOR_UNSPECIFIED
    }
    val lossBmrFloor = if (goal == Goal.LOSE) bmrKcal else 0.0
    return max(sexFloor, lossBmrFloor)
}

fun applyCalorieFloor(
    computedKcal: Double,
    sex: Sex,
    bmrKcal: Double,
    goal: Goal,
): CalorieFloorResult {
    val floor = calorieFloorKcal(sex, bmrKcal, goal)
    if (computedKcal >= floor) return CalorieFloorResult(computedKcal, false, null)
    return CalorieFloorResult(floor, true, ScienceConstants.SAFETY_FLOOR_NOTE)
}

fun bmi(
    weightKg: Double,
    heightCm: Double,
): Double {
    val heightM = heightCm / 100.0
    return weightKg / (heightM * heightM)
}

fun allowsLossGoal(bmi: Double): Boolean = bmi >= ScienceConstants.BMI_LOSS_GUARD

fun adjustedWeightForProtein(
    weightKg: Double,
    heightCm: Double,
): Double {
    val currentBmi = bmi(weightKg, heightCm)
    if (currentBmi <= ScienceConstants.BMI_WEIGHT_ADJUST_THRESHOLD) return weightKg
    val heightM = heightCm / 100.0
    return ScienceConstants.ADJUSTED_BMI * heightM * heightM
}

fun cappedWeeklyRateKg(
    weightKg: Double,
    goal: Goal,
    requestedRateKg: Double,
): Double {
    val rate = requestedRateKg.coerceAtLeast(0.0)
    return when (goal) {
        Goal.LOSE -> min(rate, weightKg * ScienceConstants.MAX_LOSS_RATE_PCT_PER_WEEK)
        Goal.GAIN -> min(rate, weightKg * ScienceConstants.MAX_GAIN_RATE_PCT_PER_WEEK)
        Goal.MAINTAIN -> 0.0
    }
}
