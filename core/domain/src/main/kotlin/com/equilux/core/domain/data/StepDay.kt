package com.equilux.core.domain.data

import kotlinx.coroutines.flow.Flow

enum class StepSource { HC, SENSOR, MANUAL }

data class StepDay(
    val localDate: String,
    val steps: Int,
    val distanceM: Double,
    val activeKcal: Double,
    val source: StepSource = StepSource.SENSOR,
    val goalAtTime: Int,
    val clientUpdated: Long = 0L,
    val deleted: Boolean = false,
    val dirty: Boolean = true,
    val serverUpdated: String? = null,
)

interface StepDayRepository {
    fun observeDay(localDate: String): Flow<StepDay?>

    fun observeDays(
        startDate: String,
        endDate: String,
    ): Flow<List<StepDay>>

    suspend fun getDay(localDate: String): StepDay?

    suspend fun saveDay(day: StepDay): StepDay

    suspend fun deleteDay(localDate: String)
}
