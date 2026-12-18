package com.equilux.core.data.sync

import com.equilux.core.data.network.KtorPocketBaseAuthApi
import com.equilux.core.data.network.PocketBaseAuthRepository
import com.equilux.core.data.network.PocketBaseHttp
import com.equilux.core.data.network.createPocketBaseHttpClient
import com.equilux.core.domain.account.AuthResult
import com.equilux.core.domain.account.AuthSession
import com.equilux.core.domain.account.ServerSettingsRepository
import com.equilux.core.domain.data.SyncState
import com.equilux.core.domain.ids.Ids
import com.equilux.core.domain.security.SecretStore
import com.equilux.core.domain.sync.LocalSyncRecord
import com.equilux.core.domain.sync.RemoteSyncRecord
import com.equilux.core.domain.sync.SyncCollection
import com.equilux.core.domain.sync.SyncEngine
import com.equilux.core.domain.sync.SyncLocalStore
import com.equilux.core.domain.sync.SyncResult
import com.equilux.core.domain.sync.SyncSessionProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

class PocketBaseSyncIntegrationTest {
    private val baseUrl: String? = System.getenv("EQ_PB_TEST_URL")
    private val email: String? = System.getenv("EQ_PB_TEST_EMAIL")
    private val password: String? = System.getenv("EQ_PB_TEST_PASSWORD")

    @Test
    fun authRepositorySignsInRefreshesAndSignsOut() =
        runBlocking {
            assumeTrue("Set EQ_PB_TEST_URL/EMAIL/PASSWORD to run", baseUrl != null && email != null && password != null)
            val url = baseUrl.orEmpty()
            val mail = email.orEmpty()
            val pass = password.orEmpty()
            val client = createPocketBaseHttpClient()
            val auth = buildAuth(client, url)
            val signIn = auth.signInWithPassword(mail, pass)
            assertTrue(signIn is AuthResult.Success)
            val session = (signIn as AuthResult.Success).value
            assertEquals(session, auth.restoreSession())
            val refreshed = auth.refreshSession()
            assertTrue(refreshed is AuthResult.Success)
            assertNotNull((refreshed as AuthResult.Success).value.token)
            auth.signOut()
            assertNull(auth.restoreSession())
            client.close()
        }

    @Test
    fun syncPushesRestoresConflictsAndTombstones() =
        runBlocking {
            assumeTrue("Set EQ_PB_TEST_URL/EMAIL/PASSWORD to run", baseUrl != null && email != null && password != null)
            val url = baseUrl.orEmpty()
            val mail = email.orEmpty()
            val pass = password.orEmpty()
            val client = createPocketBaseHttpClient()
            val http = PocketBaseHttp(client)
            val settings = MemoryServerSettings(url)
            val auth = buildAuth(client, url)
            val active = (auth.signInWithPassword(mail, pass) as AuthResult.Success).value
            val ids = seededIds()
            val local = MemoryLocalStore()
            seedInto(local, ids)
            val engine = SyncEngine(local, KtorSyncRemote(http, settings), Session(active))
            val firstSync = engine.sync()
            assertTrue("first sync failed: $firstSync", firstSync is SyncResult.Synced)
            assertFalse(local.getRecord(SyncCollection.PROFILES, ids.profileId)!!.dirty)
            assertNotNull(local.getRecord(SyncCollection.PROFILES, ids.profileId)!!.serverUpdated)

            val fresh = MemoryLocalStore()
            val restore = SyncEngine(fresh, KtorSyncRemote(http, settings), Session(active)).sync()
            assertTrue("restore failed: $restore", restore is SyncResult.Synced)
            verifyRestored(fresh, ids)
            verifyConflictAndTombstone(local, fresh, settings, http, active, ids)
            auth.signOut()
            client.close()
        }

    private fun seededIds(): SeededIds = SeededIds(Ids.newId(), Ids.newId())

    private fun seedInto(
        local: MemoryLocalStore,
        ids: SeededIds,
    ) {
        local.put(
            LocalSyncRecord(
                collection = SyncCollection.PROFILES,
                id = ids.profileId,
                clientUpdated = 1_000L,
                deleted = false,
                dirty = true,
                serverUpdated = null,
                fields = profileFields(weight = 60.0),
            ),
        )
        local.put(
            LocalSyncRecord(
                collection = SyncCollection.USER_PREFS,
                id = ids.prefsId,
                clientUpdated = 1_000L,
                deleted = false,
                dirty = true,
                serverUpdated = null,
                fields = buildJsonObject {
                    put("prefs_json", buildJsonObject { put("themePack", JsonPrimitive("CLOUD")) })
                },
            ),
        )
    }

    private suspend fun verifyConflictAndTombstone(
        local: MemoryLocalStore,
        fresh: MemoryLocalStore,
        settings: MemoryServerSettings,
        http: PocketBaseHttp,
        active: AuthSession,
        ids: SeededIds,
    ) {
        val restoredProfile = fresh.getRecord(SyncCollection.PROFILES, ids.profileId)!!
        fresh.put(restoredProfile.copy(clientUpdated = 500L, dirty = true))
        local.put(
            local
                .getRecord(SyncCollection.PROFILES, ids.profileId)!!
                .copy(clientUpdated = 2_000L, dirty = true, fields = profileFields(weight = 63.0)),
        )
        val updateSync = SyncEngine(local, KtorSyncRemote(http, settings), Session(active)).sync()
        assertTrue("update sync failed: $updateSync", updateSync is SyncResult.Synced)
        val conflictSync = SyncEngine(fresh, KtorSyncRemote(http, settings), Session(active)).sync()
        assertTrue("conflict sync failed: $conflictSync", conflictSync is SyncResult.Synced)
        assertEquals(
            63.0,
            fresh
                .getRecord(
                    SyncCollection.PROFILES,
                    ids.profileId,
                )!!
                .fields["weight_kg"]!!
                .jsonPrimitive.content
                .toDouble(),
            0.001,
        )
        val row = local.getRecord(SyncCollection.PROFILES, ids.profileId)!!
        local.put(row.copy(clientUpdated = 3_000L, deleted = true, dirty = true))
        val deleteSync = SyncEngine(local, KtorSyncRemote(http, settings), Session(active)).sync()
        assertTrue("delete sync failed: $deleteSync", deleteSync is SyncResult.Synced)
        assertNull(local.getRecord(SyncCollection.PROFILES, ids.profileId))
    }

    private fun buildAuth(
        client: io.ktor.client.HttpClient,
        url: String,
    ): PocketBaseAuthRepository =
        PocketBaseAuthRepository(
            secretStore = MemorySecretStore(),
            serverSettings = MemoryServerSettings(url),
            api = KtorPocketBaseAuthApi(PocketBaseHttp(client)),
            ioDispatcher = Dispatchers.IO,
        )

    private class SeededIds(
        val profileId: String,
        val prefsId: String,
    )

    private suspend fun verifyRestored(
        fresh: MemoryLocalStore,
        ids: SeededIds,
    ) {
        val restoredProfile = fresh.getRecord(SyncCollection.PROFILES, ids.profileId)!!
        assertEquals(
            60.0,
            restoredProfile.fields["weight_kg"]!!
                .jsonPrimitive.content
                .toDouble(),
            0.001,
        )
        val restoredPrefs = fresh.getRecord(SyncCollection.USER_PREFS, ids.prefsId)!!
        assertEquals(
            "CLOUD",
            restoredPrefs.fields["prefs_json"]!!
                .jsonObject["themePack"]!!
                .jsonPrimitive.content,
        )
    }

    private fun profileFields(weight: Double): JsonObject =
        buildJsonObject {
            put("sex", JsonPrimitive("female"))
            put("birth_date", JsonPrimitive("1996-04-12"))
            put("height_cm", JsonPrimitive(165.0))
            put("weight_kg", JsonPrimitive(weight))
            put("activity_level", JsonPrimitive("light"))
            put("goal", JsonPrimitive("maintain"))
            put("weekly_rate_kg", JsonPrimitive(0.25))
            put("experience", JsonPrimitive("beginner"))
            put("step_goal", JsonPrimitive(8000))
            put("kcal_target", JsonPrimitive(1900.0))
            put("protein_target_g", JsonPrimitive(96.0))
            put("carbs_target_g", JsonPrimitive(220.0))
            put("fat_target_g", JsonPrimitive(57.0))
            put("water_goal_ml", JsonPrimitive(2100))
            put("units", JsonPrimitive("metric"))
            put("target_weight_kg", JsonPrimitive(60.0))
            put("targets_override", buildJsonObject {})
        }

    private class Session(
        private val authSession: AuthSession,
    ) : SyncSessionProvider {
        override suspend fun currentToken(): String = authSession.token

        override suspend fun currentUserId(): String = authSession.userId

        override suspend fun refreshToken(): String? = null
    }

    private class MemorySecretStore : SecretStore {
        private val values = mutableMapOf<String, ByteArray>()

        override suspend fun put(
            name: String,
            value: ByteArray,
        ) {
            values[name] = value
        }

        override suspend fun get(name: String): ByteArray? = values[name]

        override suspend fun delete(name: String) {
            values.remove(name)
        }
    }

    private class MemoryServerSettings(
        baseUrl: String,
    ) : ServerSettingsRepository {
        private val url = MutableStateFlow<String?>(baseUrl)
        private val emailFlow = MutableStateFlow<String?>(null)
        override val serverUrl: Flow<String?> = url
        override val lastUserEmail: Flow<String?> = emailFlow

        override suspend fun setServerUrl(url: String): String = url

        override suspend fun setLastUserEmail(email: String) {
            emailFlow.value = email
        }
    }

    private class MemoryLocalStore : SyncLocalStore {
        private val rows = mutableMapOf<SyncCollection, MutableMap<String, LocalSyncRecord>>()
        private val cursors = mutableMapOf<SyncCollection, SyncState>()

        fun put(record: LocalSyncRecord) {
            rows.getOrPut(record.collection) { mutableMapOf() }[record.id] = record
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
}
