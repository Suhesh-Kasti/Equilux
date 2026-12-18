package com.equilux.core.data.sync

import com.equilux.core.data.network.PocketBaseHttp
import com.equilux.core.data.network.PocketBaseHttpException
import com.equilux.core.domain.account.ServerSettingsRepository
import com.equilux.core.domain.sync.PushSyncItem
import com.equilux.core.domain.sync.PushSyncResult
import com.equilux.core.domain.sync.RemoteSyncRecord
import com.equilux.core.domain.sync.SyncCollection
import com.equilux.core.domain.sync.SyncRemote
import com.equilux.core.domain.sync.SyncRemoteException
import io.ktor.http.HttpMethod
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

class KtorSyncRemote(
    private val http: PocketBaseHttp,
    private val serverSettings: ServerSettingsRepository,
) : SyncRemote {
    override suspend fun push(
        token: String,
        items: List<PushSyncItem>,
    ): List<PushSyncResult> {
        val baseUrl = baseUrl()
        val body = buildJsonObject {
            put(
                "requests",
                buildJsonArray {
                    items.forEach { item ->
                        add(
                            buildJsonObject {
                                put("method", "PUT")
                                put("url", "/api/collections/${item.collection.remoteName}/records")
                                put("body", pushBody(item))
                            },
                        )
                    }
                },
            )
        }
        return try {
            val response = http.request(HttpMethod.Post, baseUrl, "/api/batch", token = token, body = body)
            parseBatchResponse(response.jsonArray)
        } catch (error: PocketBaseHttpException) {
            throw error.toSyncError()
        }
    }

    override suspend fun pull(
        token: String,
        collection: SyncCollection,
        cursorUpdated: String?,
        cursorId: String?,
        limit: Int,
    ): List<RemoteSyncRecord> {
        val query = mutableMapOf(
            "perPage" to limit.toString(),
            "sort" to "updated,id",
            "skipTotal" to "1",
        )
        if (!cursorUpdated.isNullOrBlank()) query["filter"] = cursorFilter(cursorUpdated, cursorId)
        return try {
            val response = http.request(
                method = HttpMethod.Get,
                baseUrl = baseUrl(),
                path = "/api/collections/${collection.remoteName}/records",
                token = token,
                query = query,
            )
            val items = response.jsonObject["items"]?.jsonArray ?: return emptyList()
            items.mapNotNull(::toRemoteRecord)
        } catch (error: PocketBaseHttpException) {
            throw error.toSyncError()
        }
    }

    private fun pushBody(item: PushSyncItem): JsonObject =
        buildJsonObject {
            put("id", item.id)
            put("client_updated", item.clientUpdated)
            put("deleted", item.deleted)
            item.fields.forEach { (key, value) -> put(key, value) }
        }

    private fun parseBatchResponse(array: JsonArray): List<PushSyncResult> =
        array.mapNotNull { element ->
            val entry = element.jsonObject
            val status = entry["status"]?.jsonPrimitive?.intOrNull ?: 0
            if (status !in 200..299) {
                throw SyncRemoteException.Server()
            }
            val record = entry["body"]?.jsonObject ?: return@mapNotNull null
            val id = record["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            PushSyncResult(id = id, updated = record["updated"]?.jsonPrimitive?.contentOrNull)
        }

    private fun toRemoteRecord(element: kotlinx.serialization.json.JsonElement): RemoteSyncRecord? {
        val obj = element.jsonObject
        val id = obj["id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
        val updated = obj["updated"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
        if (id == null || updated == null) return null
        return RemoteSyncRecord(
            id = id,
            updated = updated,
            clientUpdated = obj["client_updated"]?.jsonPrimitive?.longOrNull ?: 0L,
            deleted = obj["deleted"]?.jsonPrimitive?.booleanOrNull ?: false,
            fields = obj,
        )
    }

    private fun cursorFilter(
        updated: String,
        id: String?,
    ): String {
        val escapedUpdated = updated.replace("\"", "\\\"")
        if (id.isNullOrBlank()) return "(updated>\"$escapedUpdated\")"
        val escapedId = id.replace("\"", "\\\"")
        return "(updated>\"$escapedUpdated\" || (updated=\"$escapedUpdated\" && id>\"$escapedId\"))"
    }

    private suspend fun baseUrl(): String =
        serverSettings.serverUrl.first()?.takeIf { it.isNotBlank() }
            ?: throw SyncRemoteException.Offline("Add your server URL first.")

    private fun PocketBaseHttpException.toSyncError(): SyncRemoteException =
        when (kind) {
            PocketBaseHttpException.Kind.UNAUTHORIZED -> SyncRemoteException.Unauthorized()
            PocketBaseHttpException.Kind.UNAVAILABLE -> SyncRemoteException.Offline()
            PocketBaseHttpException.Kind.SERVER -> SyncRemoteException.Server()
        }
}
