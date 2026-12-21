package com.equilux.core.domain.nutrition

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class MacroTargets(
    val caloriesKcal: Double,
    val proteinG: Double,
    val fatG: Double,
    val carbsG: Double,
    val fiberG: Double,
    val waterMl: Int,
    val stepGoal: Int,
    val safetyNote: String? = null,
)

private data class MacroSplit(
    val proteinG: Double,
    val fatG: Double,
    val carbsG: Double,
)

fun computeMacroTargets(
    sex: Sex,
    ageYears: Int,
    heightCm: Double,
    weightKg: Double,
    activity: ActivityLevel,
    goal: Goal,
    weeklyRateKg: Double,
    workoutLogged: Boolean = false,
): MacroTargets {
    require(ageYears > 0) { "ageYears must be positive" }
    require(heightCm > 0.0) { "heightCm must be positive" }
    require(weightKg > 0.0) { "weightKg must be positive" }
    val bmr = bmrKcal(sex, ageYears, heightCm, weightKg)
    val tdee = planningTdeeKcal(bmr, activity)
    val currentBmi = bmi(weightKg, heightCm)
    val effectiveGoal = if (goal == Goal.LOSE && !allowsLossGoal(currentBmi)) Goal.MAINTAIN else goal
    val rawCalories = rawCaloriesForGoal(tdee, weightKg, effectiveGoal, weeklyRateKg)
    val floored = applyCalorieFloor(rawCalories, sex, bmr, effectiveGoal)
    val split = macroSplit(floored.kcal, weightKg, heightCm, effectiveGoal, ageYears)
    val notes = buildList {
        if (effectiveGoal != goal) add(ScienceConstants.SAFETY_BMI_NOTE)
        floored.safetyNote?.let(::add)
    }
    return MacroTargets(
        caloriesKcal = floored.kcal,
        proteinG = split.proteinG,
        fatG = split.fatG,
        carbsG = split.carbsG,
        fiberG = ScienceConstants.FIBER_G_PER_1000_KCAL * floored.kcal / 1000.0,
        waterMl = waterTargetMl(weightKg, workoutLogged),
        stepGoal = activity.defaultStepGoal,
        safetyNote = notes.takeIf { it.isNotEmpty() }?.joinToString(" "),
    )
}

private fun rawCaloriesForGoal(
    tdee: Double,
    weightKg: Double,
    goal: Goal,
    weeklyRateKg: Double,
): Double {
    val rate = cappedWeeklyRateKg(weightKg, goal, weeklyRateKg)
    return when (goal) {
        Goal.MAINTAIN -> {
            tdee
        }

        Goal.LOSE -> {
            val dailyDeficit = min(
                rate * ScienceConstants.KCAL_PER_KG_FAT / 7.0,
                tdee * ScienceConstants.MAX_LOSS_DEFICIT_OF_TDEE,
            )
            tdee - dailyDeficit
        }

        Goal.GAIN -> {
            tdee + rate * ScienceConstants.KCAL_PER_KG_FAT / 7.0
        }
    }
}

private fun macroSplit(
    kcal: Double,
    weightKg: Double,
    heightCm: Double,
    goal: Goal,
    ageYears: Int,
): MacroSplit {
    val proteinWeight = adjustedWeightForProtein(weightKg, heightCm)
    val baseProteinPerKg = when (goal) {
        Goal.LOSE -> 2.2
        Goal.MAINTAIN -> 1.6
        Goal.GAIN -> 2.0
    }
    val ageBonus = if (ageYears >= 50) 0.2 else 0.0
    val proteinPerKg = baseProteinPerKg + ageBonus
    val proteinCap = ScienceConstants.PROTEIN_CAP_G_PER_KG * proteinWeight
    val proteinTarget = min(proteinPerKg * proteinWeight, proteinCap)
    val fatMin = max(kcal * ScienceConstants.FAT_FLOOR_FRACTION / 9.0, weightKg * ScienceConstants.FAT_MIN_G_PER_KG)
    val fatInitial =
        max(kcal * ScienceConstants.FAT_TARGET_FRACTION / 9.0, weightKg * ScienceConstants.FAT_MIN_G_PER_KG)
    val carbsInitial = (kcal - proteinTarget * 4.0 - fatInitial * 9.0) / 4.0
    if (carbsInitial >= ScienceConstants.CARBS_MIN_G) {
        return MacroSplit(proteinTarget, fatInitial, carbsInitial)
    }
    return adjustForCarbsFloor(kcal, proteinWeight, proteinTarget, fatMin)
}

private fun adjustForCarbsFloor(
    kcal: Double,
    proteinWeight: Double,
    proteinTarget: Double,
    fatMin: Double,
): MacroSplit {
    val carbsMin = ScienceConstants.CARBS_MIN_G
    val fatForCarbsFloor = (kcal - proteinTarget * 4.0 - carbsMin * 4.0) / 9.0
    if (fatForCarbsFloor >= fatMin) {
        return MacroSplit(proteinTarget, fatForCarbsFloor, carbsMin)
    }
    val proteinFloor = min(ScienceConstants.PROTEIN_FLOOR_G_PER_KG * proteinWeight, proteinTarget)
    val proteinForCarbsFloor = (kcal - fatMin * 9.0 - carbsMin * 4.0) / 4.0
    val proteinG = proteinForCarbsFloor.coerceAtLeast(proteinFloor).coerceAtMost(proteinTarget)
    val carbsG = ((kcal - proteinG * 4.0 - fatMin * 9.0) / 4.0).coerceAtLeast(0.0)
    return MacroSplit(proteinG, fatMin, carbsG)
}

private fun waterTargetMl(
    weightKg: Double,
    workoutLogged: Boolean,
): Int {
    val base = (ScienceConstants.WATER_ML_PER_KG * weightKg)
        .coerceIn(ScienceConstants.WATER_MIN_ML, ScienceConstants.WATER_MAX_ML)
    val bonus = if (workoutLogged) ScienceConstants.WORKOUT_WATER_BONUS_ML else 0
    return base.roundToInt() + bonus
}
