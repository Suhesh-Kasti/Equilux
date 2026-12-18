package com.equilux.core.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: String,
    val sex: String,
    @ColumnInfo(name = "birth_date") val birthDate: String,
    @ColumnInfo(name = "height_cm") val heightCm: Double,
    @ColumnInfo(name = "weight_kg") val weightKg: Double,
    @ColumnInfo(name = "activity_level") val activityLevel: String,
    val goal: String,
    @ColumnInfo(name = "target_weight_kg") val targetWeightKg: Double?,
    @ColumnInfo(name = "weekly_rate_kg") val weeklyRateKg: Double,
    val experience: String,
    @ColumnInfo(name = "step_goal") val stepGoal: Int,
    @ColumnInfo(name = "kcal_target") val kcalTarget: Double,
    @ColumnInfo(name = "protein_target_g") val proteinTargetG: Double,
    @ColumnInfo(name = "carbs_target_g") val carbsTargetG: Double,
    @ColumnInfo(name = "fat_target_g") val fatTargetG: Double,
    @ColumnInfo(name = "water_goal_ml") val waterGoalMl: Int,
    val units: String,
    @ColumnInfo(name = "targets_override_json") val targetsOverrideJson: String?,
    @ColumnInfo(name = "client_updated") val clientUpdated: Long,
    val deleted: Boolean,
    val dirty: Boolean,
    @ColumnInfo(name = "server_updated") val serverUpdated: String?,
)

@Entity(tableName = "step_day")
data class StepDayEntity(
    @PrimaryKey @ColumnInfo(name = "local_date") val localDate: String,
    val steps: Int,
    @ColumnInfo(name = "distance_m") val distanceM: Double,
    @ColumnInfo(name = "active_kcal") val activeKcal: Double,
    val source: String,
    @ColumnInfo(name = "goal_at_time") val goalAtTime: Int,
    @ColumnInfo(name = "client_updated") val clientUpdated: Long,
    val deleted: Boolean,
    val dirty: Boolean,
    @ColumnInfo(name = "server_updated") val serverUpdated: String?,
)

@Entity(tableName = "sync_state")
data class SyncStateEntity(
    @PrimaryKey val collection: String,
    @ColumnInfo(name = "cursor_updated") val cursorUpdated: String?,
    @ColumnInfo(name = "cursor_id") val cursorId: String?,
    @ColumnInfo(name = "last_success_at") val lastSuccessAt: Long?,
    @ColumnInfo(name = "last_error") val lastError: String?,
)

@Entity(tableName = "user_prefs")
data class UserPrefsEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "prefs_json") val prefsJson: String,
    @ColumnInfo(name = "client_updated") val clientUpdated: Long,
    val deleted: Boolean,
    val dirty: Boolean,
    @ColumnInfo(name = "server_updated") val serverUpdated: String?,
)
