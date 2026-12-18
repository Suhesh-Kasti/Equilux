package com.equilux.core.domain.sync

import com.equilux.core.domain.data.SyncState
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncEngineTest {
    @Test
    fun pullsRemoteAndKeepsNewerLocalConflictThenPushes() =
        runTest {
            val local = FakeLocalStore()
            local.put(
                SyncCollection.PROFILES,
                LocalSyncRecord(
                    collection = SyncCollection.PROFILES,
                    id = "aaa",
                    clientUpdated = 200,
                    deleted = false,
                    dirty = true,
                    serverUpdated = null,
                    fields = fields("weight_kg", 61),
                ),
            )
            val remote = FakeRemote()
            remote.put(
                SyncCollection.PROFILES,
                RemoteSyncRecord(
                    id = "aaa",
                    updated = "u1",
                    clientUpdated = 100,
                    deleted = false,
                    fields = fields("weight_kg", 60),
                ),
            )
            remote.put(
                SyncCollection.PROFILES,
                RemoteSyncRecord(
                    id = "bbb",
                    updated = "u2",
                    clientUpdated = 50,
                    deleted = false,
                    fields = fields("weight_kg", 70),
                ),
            )
            val engine = SyncEngine(local, remote, FakeSession(), clock = { 9_000L })
            val result = engine.sync()
            assertEquals(SyncResult.Synced(pushed = 1, pulled = 1), result)
            val pushedA = remote.pushed.last().first { it.id == "aaa" }
            assertEquals("user-1", pushedA.fields["owner"].toString().trim('"'))
            assertEquals(true, pushedA.fields.containsKey("weight_kg"))
            val kept = local.getRecord(SyncCollection.PROFILES, "aaa")!!
            assertFalse(kept.dirty)
            assertEquals("srv-aaa-200", kept.serverUpdated)
            val applied = local.getRecord(SyncCollection.PROFILES, "bbb")!!
            assertFalse(applied.dirty)
            assertEquals(70, applied.fields["weight_kg"].toString().toIntOrNull())
            assertEquals("u2", local.getCursor(SyncCollection.PROFILES)?.cursorUpdated)
        }

    @Test
    fun remoteNewerReplacesStaleDirtyLocal() =
        runTest {
            val local = FakeLocalStore()
            local.put(
                SyncCollection.PROFILES,
                LocalSyncRecord(
                    collection = SyncCollection.PROFILES,
                    id = "ccc",
                    clientUpdated = 100,
                    deleted = false,
                    dirty = true,
                    serverUpdated = null,
                    fields = fields("weight_kg", 60),
                ),
            )
            val remote = FakeRemote()
            remote.put(
                SyncCollection.PROFILES,
                RemoteSyncRecord(
                    id = "ccc",
                    updated = "u3",
                    clientUpdated = 150,
                    deleted = false,
                    fields = fields("weight_kg", 75),
                ),
            )
            val result = SyncEngine(local, remote, FakeSession()).sync()
            assertEquals(SyncResult.Synced(pushed = 0, pulled = 1), result)
            val row = local.getRecord(SyncCollection.PROFILES, "ccc")!!
            assertFalse(row.dirty)
            assertEquals(75, row.fields["weight_kg"].toString().toIntOrNull())
            assertTrue(remote.pushed.isEmpty())
        }

    @Test
    fun deletedTombstonePushesAndPurgesLocally() =
        runTest {
            val local = FakeLocalStore()
            local.put(
                SyncCollection.USER_PREFS,
                LocalSyncRecord(
                    collection = SyncCollection.USER_PREFS,
                    id = "ddd",
                    clientUpdated = 300,
                    deleted = true,
                    dirty = true,
                    serverUpdated = null,
                    fields = JsonObject(emptyMap()),
                ),
            )
            val remote = FakeRemote()
            val result = SyncEngine(local, remote, FakeSession()).sync()
            assertEquals(SyncResult.Synced(pushed = 1, pulled = 0), result)
            assertTrue(
                remote.pushed
                    .single()
                    .single()
                    .deleted,
            )
            assertNull(local.getRecord(SyncCollection.USER_PREFS, "ddd"))
        }

    @Test
    fun unauthorizedTriggersOneRefreshRetry() =
        runTest {
            val local = FakeLocalStore()
            val remote = FakeRemote(validToken = "refreshed-token")
            val session = FakeSession(initialToken = "expired-token", refreshedToken = "refreshed-token")
            val result = SyncEngine(local, remote, session).sync()
            assertEquals(SyncResult.Synced(pushed = 0, pulled = 0), result)
            assertEquals(1, session.refreshCount)
        }

    @Test
    fun failedRefreshNeedsSignIn() =
        runTest {
            val remote = FakeRemote(validToken = "refreshed-token")
            val session = FakeSession(initialToken = "expired-token", refreshedToken = null)
            val result = SyncEngine(FakeLocalStore(), remote, session).sync()
            assertEquals(SyncResult.NeedsSignIn, result)
        }

    @Test
    fun offlineRecordsErrorAndKeepsDirtyRows() =
        runTest {
            val local = FakeLocalStore()
            local.put(
                SyncCollection.PROFILES,
                LocalSyncRecord(
                    collection = SyncCollection.PROFILES,
                    id = "eee",
                    clientUpdated = 10,
                    deleted = false,
                    dirty = true,
                    serverUpdated = null,
                    fields = fields("weight_kg", 60),
                ),
            )
            val remote = FakeRemote(failOffline = true)
            val result = SyncEngine(local, remote, FakeSession(), clock = { 5_000L }).sync()
            assertEquals(SyncResult.Failed("Couldn't reach the server."), result)
            assertEquals("Couldn't reach the server.", local.getCursor(SyncCollection.PROFILES)?.lastError)
            assertTrue(local.getRecord(SyncCollection.PROFILES, "eee")!!.dirty)
        }

    @Test
    fun pullPaginatesWithStableCursor() =
        runTest {
            val local = FakeLocalStore()
            val remote = FakeRemote()
            repeat(205) { index ->
                val id = "id" + index.toString().padStart(3, '0')
                remote.put(
                    SyncCollection.PROFILES,
                    RemoteSyncRecord(
                        id = id,
                        updated = "2026-12-17 00:%02d:%02d.000Z".format(index / 60, index % 60),
                        clientUpdated = index.toLong(),
                        deleted = false,
                        fields = fields("weight_kg", index),
                    ),
                )
            }
            val result = SyncEngine(local, remote, FakeSession()).sync()
            assertEquals(205, (result as SyncResult.Synced).pulled)
            assertEquals(2, remote.pullCalls.count { it.first == SyncCollection.PROFILES })
            assertEquals("id204", local.getCursor(SyncCollection.PROFILES)?.cursorId)
        }

    private fun fields(
        key: String,
        value: Int,
    ): JsonObject = buildJsonObject { put(key, JsonPrimitive(value)) }

    private class FakeSession(
        private val initialToken: String? = "token-1",
        private val refreshedToken: String? = "token-2",
    ) : SyncSessionProvider {
        var refreshCount = 0

        override suspend fun currentToken(): String? = if (refreshCount == 0) initialToken else refreshedToken

        override suspend fun currentUserId(): String = "user-1"

        override suspend fun refreshToken(): String? {
            refreshCount++
            return refreshedToken
        }
    }

    private class FakeLocalStore : SyncLocalStore {
        private val rows = mutableMapOf<SyncCollection, MutableMap<String, LocalSyncRecord>>()
        private val cursors = mutableMapOf<SyncCollection, SyncState>()

        fun put(
            collection: SyncCollection,
            record: LocalSyncRecord,
        ) {
            rows.getOrPut(collection) { mutableMapOf() }[record.id] = record
        }

        override suspend fun dirtyRecords(collection: SyncCollection): List<LocalSyncRecord> =
            rows[collection]?.values?.filter { it.dirty } ?: emptyList()

        override suspend fun getRecord(
            collection: SyncCollection,
            id: String,
        ): LocalSyncRecord? = rows[collection]?.get(id)

        override suspend fun applyRemote(
            collection: SyncCollection,
            record: RemoteSyncRecord,
        ) {
            val map = rows.getOrPut(collection) { mutableMapOf() }
            if (record.deleted) {
                map.remove(record.id)
            } else {
                map[record.id] = LocalSyncRecord(
                    collection = collection,
                    id = record.id,
                    clientUpdated = record.clientUpdated,
                    deleted = false,
                    dirty = false,
                    serverUpdated = record.updated,
                    fields = record.fields,
                )
            }
        }

        override suspend fun markSynced(
            collection: SyncCollection,
            id: String,
            serverUpdated: String?,
        ) {
            val row = rows[collection]?.get(id) ?: return
            rows[collection]?.set(id, row.copy(dirty = false, serverUpdated = serverUpdated))
        }

        override suspend fun purge(
            collection: SyncCollection,
            id: String,
        ) {
            rows[collection]?.remove(id)
        }

        override suspend fun getCursor(collection: SyncCollection): SyncState? = cursors[collection]

        override suspend fun saveCursor(
            collection: SyncCollection,
            cursorUpdated: String?,
            cursorId: String?,
            syncedAt: Long,
        ) {
            cursors[collection] = SyncState(collection.remoteName, cursorUpdated, cursorId, syncedAt, null)
        }

        override suspend fun saveError(
            collection: SyncCollection,
            message: String,
        ) {
            val old = cursors[collection]
            cursors[collection] = SyncState(
                collection.remoteName,
                old?.cursorUpdated,
                old?.cursorId,
                old?.lastSuccessAt,
                message,
            )
        }
    }

    private class FakeRemote(
        private val validToken: String = "token-1",
        private val failOffline: Boolean = false,
    ) : SyncRemote {
        private val remoteRows = mutableMapOf<SyncCollection, MutableMap<String, RemoteSyncRecord>>()
        val pushed = mutableListOf<List<PushSyncItem>>()
        val pullCalls = mutableListOf<Pair<SyncCollection, String?>>()

        fun put(
            collection: SyncCollection,
            record: RemoteSyncRecord,
        ) {
            remoteRows.getOrPut(collection) { mutableMapOf() }[record.id] = record
        }

        override suspend fun push(
            token: String,
            items: List<PushSyncItem>,
        ): List<PushSyncResult> {
            checkToken(token)
            if (failOffline) throw SyncRemoteException.Offline()
            pushed += items
            return items.map { item ->
                remoteRows.getOrPut(item.collection) { mutableMapOf() }[item.id] = RemoteSyncRecord(
                    id = item.id,
                    updated = "srv-${item.id}-${item.clientUpdated}",
                    clientUpdated = item.clientUpdated,
                    deleted = item.deleted,
                    fields = item.fields,
                )
                PushSyncResult(item.id, "srv-${item.id}-${item.clientUpdated}")
            }
        }

        override suspend fun pull(
            token: String,
            collection: SyncCollection,
            cursorUpdated: String?,
            cursorId: String?,
            limit: Int,
        ): List<RemoteSyncRecord> {
            checkToken(token)
            if (failOffline) throw SyncRemoteException.Offline()
            pullCalls += collection to cursorUpdated
            val all = (remoteRows[collection]?.values ?: emptyList())
                .sortedWith(compareBy<RemoteSyncRecord> { it.updated }.thenBy { it.id })
            val filtered = if (cursorUpdated == null) {
                all
            } else {
                all.filter {
                    it.updated > cursorUpdated ||
                        (it.updated == cursorUpdated && (cursorId == null || it.id > cursorId))
                }
            }
            return filtered.take(limit)
        }

        private fun checkToken(token: String) {
            if (token != validToken) throw SyncRemoteException.Unauthorized()
        }
    }
}
