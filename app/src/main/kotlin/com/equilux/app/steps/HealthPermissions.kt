package com.equilux.app.steps

import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.BodyFatRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord

object HealthPermissions {
    val steps: String = HealthPermission.getReadPermission(StepsRecord::class)
    val sleep: String = HealthPermission.getReadPermission(SleepSessionRecord::class)
    val exercise: String = HealthPermission.getReadPermission(ExerciseSessionRecord::class)
    val distance: String = HealthPermission.getReadPermission(DistanceRecord::class)
    val activeCalories: String = HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class)
    val heartRate: String = HealthPermission.getReadPermission(HeartRateRecord::class)
    val weight: String = HealthPermission.getReadPermission(WeightRecord::class)
    val bodyFat: String = HealthPermission.getReadPermission(BodyFatRecord::class)

    val all: List<String> = listOf(steps, sleep, exercise, distance, activeCalories, heartRate, weight, bodyFat)
}
