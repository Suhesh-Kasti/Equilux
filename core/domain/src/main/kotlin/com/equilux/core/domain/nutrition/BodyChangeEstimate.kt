package com.equilux.core.domain.nutrition

import kotlin.math.abs

data class BodyChangeEstimate(
    val leanGainG: Double,
    val fatChangeG: Double,
    val leanChangeG: Double,
)

fun musclePotentialDailyG(
    weightKg: Double,
    experience: Experience,
    sex: Sex,
): Double {
    val sexFactor = when (sex) {
        Sex.MALE -> 1.0
        Sex.FEMALE -> 0.5
        Sex.UNSPECIFIED -> 0.75
    }
    return weightKg * 1000.0 * experience.monthlyPct / ScienceConstants.MUSCLE_POTENTIAL_DAYS * sexFactor
}

fun trainingFactor(sessionsLast7Days: Int): Double =
    when {
        sessionsLast7Days <= 0 -> 0.05
        sessionsLast7Days == 1 -> 0.4
        sessionsLast7Days == 2 -> 0.8
        else -> 1.0
    }

fun proteinFactor(proteinGPerKg: Double): Double =
    (proteinGPerKg / ScienceConstants.PROTEIN_FACTOR_REFERENCE).coerceIn(0.0, 1.0)

fun energyFactor(
    balanceKcal: Double,
    burnKcal: Double,
    experience: Experience,
): Double {
    if (burnKcal <= 0.0) return 0.0
    val ratio = balanceKcal / burnKcal
    return when {
        ratio >= 0.05 -> 1.0

        abs(ratio) <= 0.05 -> when (experience) {
            Experience.BEGINNER -> 0.6
            Experience.INTERMEDIATE -> 0.3
            Experience.ADVANCED -> 0.1
        }

        else -> when (experience) {
            Experience.BEGINNER -> 0.25
            Experience.INTERMEDIATE -> 0.05
            Experience.ADVANCED -> 0.0
        }
    }
}

fun estimateBodyChange(
    potentialG: Double,
    trainingFactor: Double,
    proteinFactor: Double,
    energyFactor: Double,
    balanceKcal: Double,
): BodyChangeEstimate {
    val leanGain = potentialG * trainingFactor * proteinFactor * energyFactor
    if (balanceKcal < 0.0) {
        val deficit = -balanceKcal
        val fatShare = if (proteinFactor >= 0.9 && trainingFactor >= 0.6) 1.0 else 0.85
        val fatChange = -(deficit * fatShare) / ScienceConstants.KCAL_PER_G_FAT -
            (leanGain * ScienceConstants.KCAL_PER_G_LEAN) / ScienceConstants.KCAL_PER_G_FAT
        val leanChange = leanGain - deficit * (1.0 - fatShare) / ScienceConstants.KCAL_PER_G_LEAN
        return BodyChangeEstimate(leanGain, fatChange, leanChange)
    }
    val fatChange = (balanceKcal - leanGain * ScienceConstants.KCAL_PER_G_LEAN) / ScienceConstants.KCAL_PER_G_FAT
    return BodyChangeEstimate(leanGain, fatChange, leanGain)
}
