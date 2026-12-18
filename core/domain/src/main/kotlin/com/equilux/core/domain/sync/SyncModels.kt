package com.equilux.core.domain.sync

import com.equilux.core.domain.data.SyncState
import kotlinx.serialization.json.JsonObject

enum class SyncCollection(
    val remoteName: String,
) {
    PROFILES("profiles"),
    USER_PREFS("user_prefs"),
    STEP_DAYS("step_days"),
}

data class LocalSyncRecord(
    val collection: SyncCollection,
    val id: String,
    val clientUpdated: Long,
    val deleted: Boolean,
    val dirty: Boolean,
    val serverUpdated: String?,
    val fields: JsonObject,
)

data class PushSyncItem(
    val collection: SyncCollection,
    val id: String,
    val clientUpdated: Long,
    val deleted: Boolean,
    val fields: JsonObject,
)

data class PushSyncResult(
    val id: String,
    val updated: String?,
)

data class RemoteSyncRecord(
    val id: String,
    val updated: String,
    val clientUpdated: Long,
    val deleted: Boolean,
    val fields: JsonObject,
)

sealed class SyncRemoteException(
    message: String,
) : Exception(message) {
    class Unauthorized : SyncRemoteException("Sign in again.")

    class Offline(
        message: String = "Couldn't reach the server.",
    ) : SyncRemoteException(message)

    class Server(
        message: String = "Sync failed.",
    ) : SyncRemoteException(message)
}

interface SyncRemote {
    suspend fun push(
        token: String,
        items: List<PushSyncItem>,
    ): List<PushSyncResult>

    suspend fun pull(
        token: String,
        collection: SyncCollection,
        cursorUpdated: String?,
        cursorId: String?,
        limit: Int,
    ): List<RemoteSyncRecord>
}

interface SyncLocalStore {
    suspend fun dirtyRecords(collection: SyncCollection): List<LocalSyncRecord>

    suspend fun getRecord(
        collection: SyncCollection,
        id: String,
    ): LocalSyncRecord?

    suspend fun applyRemote(
        collection: SyncCollection,
        record: RemoteSyncRecord,
    )

    suspend fun markSynced(
        collection: SyncCollection,
        id: String,
        serverUpdated: String?,
    )

    suspend fun purge(
        collection: SyncCollection,
        id: String,
    )

    suspend fun getCursor(collection: SyncCollection): SyncState?

    suspend fun saveCursor(
        collection: SyncCollection,
        cursorUpdated: String?,
        cursorId: String?,
        syncedAt: Long,
    )

    suspend fun saveError(
        collection: SyncCollection,
        message: String,
    )
}

interface SyncSessionProvider {
    suspend fun currentToken(): String?

    suspend fun currentUserId(): String?

    suspend fun refreshToken(): String?
}

sealed interface SyncResult {
    data class Synced(
        val pushed: Int,
        val pulled: Int,
    ) : SyncResult

    data object NeedsSignIn : SyncResult

    data class Failed(
        val message: String,
    ) : SyncResult
}
