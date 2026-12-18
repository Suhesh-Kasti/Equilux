package com.equilux.core.domain.data

import kotlinx.coroutines.flow.Flow

data class SyncState(
    val collection: String,
    val cursorUpdated: String? = null,
    val cursorId: String? = null,
    val lastSuccessAt: Long? = null,
    val lastError: String? = null,
)

interface SyncStateRepository {
    fun observeAll(): Flow<List<SyncState>>

    suspend fun get(collection: String): SyncState?

    suspend fun save(state: SyncState)

    suspend fun delete(collection: String)
}
