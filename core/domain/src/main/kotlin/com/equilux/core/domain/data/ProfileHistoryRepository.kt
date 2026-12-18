package com.equilux.core.domain.data

import kotlinx.coroutines.flow.Flow

data class TargetSnapshot(
    val recordedAt: Long,
    val kcal: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val waterMl: Int,
    val stepGoal: Int,
    val goal: String,
    val weightKg: Double,
)

interface ProfileHistoryRepository {
    val history: Flow<List<TargetSnapshot>>

    suspend fun record(snapshot: TargetSnapshot)
}
