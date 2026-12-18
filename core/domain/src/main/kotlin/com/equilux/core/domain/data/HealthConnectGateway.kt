package com.equilux.core.domain.data

import java.time.LocalDate

data class HealthAvailability(
    val available: Boolean,
    val updateRequired: Boolean,
)

data class StepDayAggregate(
    val localDate: LocalDate,
    val steps: Long,
    val distanceMeters: Double,
    val activeKcal: Double,
)

data class HealthSleepRecord(
    val localDate: LocalDate,
    val bedtimeMinutes: Int,
    val wakeMinutes: Int,
    val deepMinutes: Int,
    val remMinutes: Int,
)

data class StepChanges(
    val changedDates: Set<LocalDate>,
    val nextToken: String?,
    val expired: Boolean,
)

interface HealthConnectGateway {
    fun availability(): HealthAvailability

    suspend fun hasStepsPermission(): Boolean

    suspend fun readDaily(
        startDate: LocalDate,
        endDateInclusive: LocalDate,
    ): List<StepDayAggregate>

    suspend fun readHourly(date: LocalDate): List<Int>

    suspend fun hasSleepPermission(): Boolean

    suspend fun readSleep(
        startDate: LocalDate,
        endDateInclusive: LocalDate,
    ): List<HealthSleepRecord>

    suspend fun readChanges(token: String?): StepChanges
}

fun StepDayAggregate.toStepDay(
    goalAtTime: Int,
    source: StepSource = StepSource.HC,
    clientUpdated: Long = System.currentTimeMillis(),
): StepDay =
    StepDay(
        localDate = localDate.toString(),
        steps = steps.coerceAtLeast(0).toInt(),
        distanceM = distanceMeters.coerceAtLeast(0.0),
        activeKcal = activeKcal.coerceAtLeast(0.0),
        source = source,
        goalAtTime = goalAtTime,
        clientUpdated = clientUpdated,
        dirty = true,
    )
