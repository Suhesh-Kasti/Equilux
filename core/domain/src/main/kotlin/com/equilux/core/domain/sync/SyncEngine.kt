package com.equilux.core.domain.sync

import com.equilux.core.domain.data.SyncState
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

class SyncEngine(
    private val local: SyncLocalStore,
    private val remote: SyncRemote,
    private val session: SyncSessionProvider,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    suspend fun sync(): SyncResult {
        val token = session.currentToken() ?: return SyncResult.NeedsSignIn
        return try {
            runSync(token)
        } catch (_: SyncRemoteException.Unauthorized) {
            retryAfterRefresh()
        } catch (error: SyncRemoteException) {
            fail(error)
        }
    }

    private suspend fun retryAfterRefresh(): SyncResult {
        val refreshed = session.refreshToken() ?: return SyncResult.NeedsSignIn
        return try {
            runSync(refreshed)
        } catch (_: SyncRemoteException.Unauthorized) {
            SyncResult.NeedsSignIn
        } catch (error: SyncRemoteException) {
            fail(error)
        }
    }

    private suspend fun runSync(token: String): SyncResult {
        val ownerId = session.currentUserId() ?: return SyncResult.NeedsSignIn
        var pushed = 0
        var pulled = 0
        for (collection in SyncCollection.entries) {
            val counts = syncCollection(token, ownerId, collection)
            pushed += counts.first
            pulled += counts.second
        }
        return SyncResult.Synced(pushed = pushed, pulled = pulled)
    }

    private suspend fun syncCollection(
        token: String,
        ownerId: String,
        collection: SyncCollection,
    ): Pair<Int, Int> {
        val pulled = pullCollection(token, collection)
        val pushed = pushCollection(token, ownerId, collection)
        val cursor = local.getCursor(collection)
        local.saveCursor(collection, cursor?.cursorUpdated, cursor?.cursorId, clock())
        return pushed to pulled
    }

    private suspend fun pullCollection(
        token: String,
        collection: SyncCollection,
    ): Int {
        var pulled = 0
        var cursor = local.getCursor(collection)
        var hasMore = true
        while (hasMore) {
            val records = remote.pull(token, collection, cursor?.cursorUpdated, cursor?.cursorId, PAGE_SIZE)
            if (records.isEmpty()) {
                hasMore = false
            } else {
                pulled += applyRemotePage(collection, records)
                val last = records.last()
                cursor = SyncState(collection.remoteName, last.updated, last.id)
                local.saveCursor(collection, last.updated, last.id, clock())
                hasMore = records.size >= PAGE_SIZE
            }
        }
        return pulled
    }

    private suspend fun applyRemotePage(
        collection: SyncCollection,
        records: List<RemoteSyncRecord>,
    ): Int {
        var applied = 0
        for (record in records) {
            val localRow = local.getRecord(collection, record.id)
            val keepLocal = localRow != null && localRow.dirty && localRow.clientUpdated > record.clientUpdated
            if (!keepLocal) {
                local.applyRemote(collection, record)
                applied++
            }
        }
        return applied
    }

    private suspend fun pushCollection(
        token: String,
        ownerId: String,
        collection: SyncCollection,
    ): Int {
        val dirtyRows = local.dirtyRecords(collection)
        var pushed = 0
        for (chunk in dirtyRows.chunked(PUSH_CHUNK_SIZE)) {
            val items = chunk.map { row ->
                PushSyncItem(
                    collection = collection,
                    id = row.id,
                    clientUpdated = row.clientUpdated,
                    deleted = row.deleted,
                    fields = JsonObject(row.fields + ("owner" to JsonPrimitive(ownerId))),
                )
            }
            val results = remote.push(token, items).associateBy { it.id }
            for (row in chunk) {
                if (row.deleted) {
                    local.purge(collection, row.id)
                } else {
                    local.markSynced(collection, row.id, results[row.id]?.updated)
                }
                pushed++
            }
        }
        return pushed
    }

    private suspend fun fail(error: SyncRemoteException): SyncResult {
        val message = when (error) {
            is SyncRemoteException.Offline -> error.message ?: "Couldn't reach the server."
            is SyncRemoteException.Server -> error.message ?: "Sync failed."
            is SyncRemoteException.Unauthorized -> "Sign in again."
        }
        for (collection in SyncCollection.entries) local.saveError(collection, message)
        return SyncResult.Failed(message)
    }

    private companion object {
        const val PAGE_SIZE = 200
        const val PUSH_CHUNK_SIZE = 50
    }
}
