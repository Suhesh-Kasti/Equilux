package com.equilux.core.domain.nutrition

object ScienceConstants {
    const val KCAL_PER_G_FAT: Double = 7.7
    const val KCAL_PER_KG_FAT: Double = 7700.0
    const val KCAL_PER_G_LEAN: Double = 1.8
    const val BASELINE_ACTIVITY_FACTOR: Double = 1.2
    const val WALKING_KCAL_PER_KG_KM: Double = 0.5
    const val ACTIVE_FRACTION: Double = 0.7
    const val STRIDE_FACTOR_MALE: Double = 0.415
    const val STRIDE_FACTOR_FEMALE: Double = 0.413
    const val STRIDE_FACTOR_UNSPECIFIED: Double = 0.414
    const val PROTEIN_CAP_G_PER_KG: Double = 2.2
    const val PROTEIN_FLOOR_G_PER_KG: Double = 1.6
    const val FAT_TARGET_FRACTION: Double = 0.27
    const val FAT_FLOOR_FRACTION: Double = 0.20
    const val FAT_MIN_G_PER_KG: Double = 0.6
    const val CARBS_MIN_G: Double = 130.0
    const val FIBER_G_PER_1000_KCAL: Double = 14.0
    const val WATER_ML_PER_KG: Double = 35.0
    const val WATER_MIN_ML: Double = 1800.0
    const val WATER_MAX_ML: Double = 4000.0
    const val WORKOUT_WATER_BONUS_ML: Int = 500
    const val MAX_LOSS_RATE_PCT_PER_WEEK: Double = 0.01
    const val MAX_GAIN_RATE_PCT_PER_WEEK: Double = 0.005
    const val MAX_LOSS_DEFICIT_OF_TDEE: Double = 0.25
    const val BMI_LOSS_GUARD: Double = 18.5
    const val BMI_WEIGHT_ADJUST_THRESHOLD: Double = 30.0
    const val ADJUSTED_BMI: Double = 27.0
    const val CALORIE_FLOOR_FEMALE: Double = 1200.0
    const val CALORIE_FLOOR_MALE: Double = 1500.0
    const val CALORIE_FLOOR_UNSPECIFIED: Double = 1350.0
    const val SAFETY_FLOOR_NOTE: String = "We keep targets above this level for safety."
    const val SAFETY_BMI_NOTE: String = "We suggest maintaining while BMI is below 18.5."
    const val PROTEIN_FACTOR_REFERENCE: Double = 1.6
    const val MUSCLE_POTENTIAL_DAYS: Double = 30.0
    const val GYM_MINUTES_PER_HOUR: Double = 60.0
    const val MIN_AGE_YEARS: Int = 18
    const val SLEEP_DURATION_MAX_SCORE: Double = 50.0
    const val SLEEP_CONSISTENCY_MAX_SCORE: Double = 30.0
    const val SLEEP_CONTINUITY_MAX_SCORE: Double = 20.0
    const val SLEEP_UNKNOWN_STAGES_CONTINUITY: Double = 14.0
    const val SLEEP_MIN_NIGHTS_CONSISTENCY: Int = 4
    const val SLEEP_NAP_MIN_START_HOUR: Int = 9
    const val SLEEP_NAP_MAX_START_HOUR: Int = 20
    const val SLEEP_NAP_MAX_MINUTES: Long = 90
    const val SLEEP_MERGE_GAP_MINUTES: Long = 30
}
