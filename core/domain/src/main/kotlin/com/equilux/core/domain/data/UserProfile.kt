package com.equilux.core.domain.data

import com.equilux.core.domain.nutrition.ActivityLevel
import com.equilux.core.domain.nutrition.Experience
import com.equilux.core.domain.nutrition.Goal
import com.equilux.core.domain.nutrition.Sex
import kotlinx.coroutines.flow.Flow

enum class Units { METRIC, IMPERIAL }

data class UserProfile(
    val id: String,
    val sex: Sex,
    val birthDate: String,
    val heightCm: Double,
    val weightKg: Double,
    val activityLevel: ActivityLevel,
    val goal: Goal,
    val targetWeightKg: Double?,
    val weeklyRateKg: Double,
    val experience: Experience,
    val stepGoal: Int,
    val kcalTarget: Double,
    val proteinTargetG: Double,
    val carbsTargetG: Double,
    val fatTargetG: Double,
    val waterGoalMl: Int,
    val units: Units = Units.METRIC,
    val targetsOverrideJson: String? = null,
    val clientUpdated: Long = 0L,
    val deleted: Boolean = false,
    val dirty: Boolean = true,
    val serverUpdated: String? = null,
)

interface ProfileRepository {
    fun observeProfile(): Flow<UserProfile?>

    suspend fun getProfile(): UserProfile?

    suspend fun saveProfile(profile: UserProfile): UserProfile

    suspend fun deleteProfile(id: String)
}
