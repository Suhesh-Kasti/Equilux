package com.equilux.core.data.db

import com.equilux.core.domain.data.StepDay
import com.equilux.core.domain.data.StepSource
import com.equilux.core.domain.data.SyncState
import com.equilux.core.domain.data.Units
import com.equilux.core.domain.data.UserPrefs
import com.equilux.core.domain.data.UserProfile
import com.equilux.core.domain.nutrition.ActivityLevel
import com.equilux.core.domain.nutrition.Experience
import com.equilux.core.domain.nutrition.Goal
import com.equilux.core.domain.nutrition.Sex

private inline fun <reified T : Enum<T>> enumFromDb(value: String): T = enumValueOf(value.uppercase())

private fun Enum<*>.toDb(): String = name.lowercase()

internal fun UserProfile.toEntity(): UserProfileEntity =
    UserProfileEntity(
        id = id,
        sex = sex.toDb(),
        birthDate = birthDate,
        heightCm = heightCm,
        weightKg = weightKg,
        activityLevel = activityLevel.toDb(),
        goal = goal.toDb(),
        targetWeightKg = targetWeightKg,
        weeklyRateKg = weeklyRateKg,
        experience = experience.toDb(),
        stepGoal = stepGoal,
        kcalTarget = kcalTarget,
        proteinTargetG = proteinTargetG,
        carbsTargetG = carbsTargetG,
        fatTargetG = fatTargetG,
        waterGoalMl = waterGoalMl,
        units = units.toDb(),
        targetsOverrideJson = targetsOverrideJson,
        clientUpdated = clientUpdated,
        deleted = deleted,
        dirty = dirty,
        serverUpdated = serverUpdated,
    )

internal fun UserProfileEntity.toDomain(): UserProfile =
    UserProfile(
        id = id,
        sex = enumFromDb<Sex>(sex),
        birthDate = birthDate,
        heightCm = heightCm,
        weightKg = weightKg,
        activityLevel = enumFromDb<ActivityLevel>(activityLevel),
        goal = enumFromDb<Goal>(goal),
        targetWeightKg = targetWeightKg,
        weeklyRateKg = weeklyRateKg,
        experience = enumFromDb<Experience>(experience),
        stepGoal = stepGoal,
        kcalTarget = kcalTarget,
        proteinTargetG = proteinTargetG,
        carbsTargetG = carbsTargetG,
        fatTargetG = fatTargetG,
        waterGoalMl = waterGoalMl,
        units = enumFromDb<Units>(units),
        targetsOverrideJson = targetsOverrideJson,
        clientUpdated = clientUpdated,
        deleted = deleted,
        dirty = dirty,
        serverUpdated = serverUpdated,
    )

internal fun StepDay.toEntity(): StepDayEntity =
    StepDayEntity(
        localDate = localDate,
        steps = steps,
        distanceM = distanceM,
        activeKcal = activeKcal,
        source = source.toDb(),
        goalAtTime = goalAtTime,
        clientUpdated = clientUpdated,
        deleted = deleted,
        dirty = dirty,
        serverUpdated = serverUpdated,
    )

internal fun StepDayEntity.toDomain(): StepDay =
    StepDay(
        localDate = localDate,
        steps = steps,
        distanceM = distanceM,
        activeKcal = activeKcal,
        source = enumFromDb<StepSource>(source),
        goalAtTime = goalAtTime,
        clientUpdated = clientUpdated,
        deleted = deleted,
        dirty = dirty,
        serverUpdated = serverUpdated,
    )

internal fun SyncState.toEntity(): SyncStateEntity =
    SyncStateEntity(
        collection = collection,
        cursorUpdated = cursorUpdated,
        cursorId = cursorId,
        lastSuccessAt = lastSuccessAt,
        lastError = lastError,
    )

internal fun SyncStateEntity.toDomain(): SyncState =
    SyncState(
        collection = collection,
        cursorUpdated = cursorUpdated,
        cursorId = cursorId,
        lastSuccessAt = lastSuccessAt,
        lastError = lastError,
    )

internal fun UserPrefs.toEntity(): UserPrefsEntity =
    UserPrefsEntity(
        id = id,
        prefsJson = prefsJson,
        clientUpdated = clientUpdated,
        deleted = deleted,
        dirty = dirty,
        serverUpdated = serverUpdated,
    )

internal fun UserPrefsEntity.toDomain(): UserPrefs =
    UserPrefs(
        id = id,
        prefsJson = prefsJson,
        clientUpdated = clientUpdated,
        deleted = deleted,
        dirty = dirty,
        serverUpdated = serverUpdated,
    )
