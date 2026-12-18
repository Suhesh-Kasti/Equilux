package com.equilux.core.data.sync

import com.equilux.core.data.db.EquiluxDatabaseManager
import com.equilux.core.data.db.StepDayEntity
import com.equilux.core.data.db.SyncStateEntity
import com.equilux.core.data.db.UserPrefsEntity
import com.equilux.core.data.db.UserProfileEntity
import com.equilux.core.data.db.toDomain
import com.equilux.core.domain.data.SyncState
import com.equilux.core.domain.sync.LocalSyncRecord
import com.equilux.core.domain.sync.RemoteSyncRecord
import com.equilux.core.domain.sync.StepDaySync
import com.equilux.core.domain.sync.SyncCollection
import com.equilux.core.domain.sync.SyncLocalStore
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

class RoomSyncLocalStore(
    private val database: EquiluxDatabaseManager,
) : SyncLocalStore {
    override suspend fun dirtyRecords(collection: SyncCollection): List<LocalSyncRecord> =
        when (collection) {
            SyncCollection.PROFILES -> {
                database
                    .database()
                    .profileDao()
                    .dirtyRecords()
                    .map { it.toSyncRecord() }
            }

            SyncCollection.USER_PREFS -> {
                database
                    .database()
                    .userPrefsDao()
                    .dirtyRecords()
                    .map { it.toSyncRecord() }
            }

            SyncCollection.STEP_DAYS -> {
                database
                    .database()
                    .stepDayDao()
                    .dirtyRecords()
                    .map { it.toStepSyncRecord() }
            }
        }

    override suspend fun getRecord(
        collection: SyncCollection,
        id: String,
    ): LocalSyncRecord? =
        when (collection) {
            SyncCollection.PROFILES -> {
                database
                    .database()
                    .profileDao()
                    .getById(id)
                    ?.toSyncRecord()
            }

            SyncCollection.USER_PREFS -> {
                database
                    .database()
                    .userPrefsDao()
                    .getById(id)
                    ?.toSyncRecord()
            }

            SyncCollection.STEP_DAYS -> {
                StepDaySync.localDateFromId(id)?.let { date ->
                    database
                        .database()
                        .stepDayDao()
                        .getAnyDay(date)
                        ?.toStepSyncRecord()
                }
            }
        }

    override suspend fun applyRemote(
        collection: SyncCollection,
        record: RemoteSyncRecord,
    ) {
        when (collection) {
            SyncCollection.PROFILES -> applyProfile(record)
            SyncCollection.USER_PREFS -> applyUserPrefs(record)
            SyncCollection.STEP_DAYS -> applyStepDay(record)
        }
    }

    override suspend fun markSynced(
        collection: SyncCollection,
        id: String,
        serverUpdated: String?,
    ) {
        when (collection) {
            SyncCollection.PROFILES -> database.database().profileDao().markSynced(id, serverUpdated)

            SyncCollection.USER_PREFS -> database.database().userPrefsDao().markSynced(id, serverUpdated)

            SyncCollection.STEP_DAYS -> StepDaySync.localDateFromId(id)?.let { date ->
                database.database().stepDayDao().markSynced(date, serverUpdated)
            }
        }
    }

    override suspend fun purge(
        collection: SyncCollection,
        id: String,
    ) {
        when (collection) {
            SyncCollection.PROFILES -> database.database().profileDao().deleteById(id)

            SyncCollection.USER_PREFS -> database.database().userPrefsDao().deleteById(id)

            SyncCollection.STEP_DAYS -> StepDaySync.localDateFromId(id)?.let { date ->
                database.database().stepDayDao().deleteById(date)
            }
        }
    }

    override suspend fun getCursor(collection: SyncCollection): SyncState? =
        database
            .database()
            .syncStateDao()
            .get(collection.remoteName)
            ?.toDomain()

    override suspend fun saveCursor(
        collection: SyncCollection,
        cursorUpdated: String?,
        cursorId: String?,
        syncedAt: Long,
    ) {
        database.database().syncStateDao().upsert(
            SyncStateEntity(
                collection = collection.remoteName,
                cursorUpdated = cursorUpdated,
                cursorId = cursorId,
                lastSuccessAt = syncedAt,
                lastError = null,
            ),
        )
    }

    override suspend fun saveError(
        collection: SyncCollection,
        message: String,
    ) {
        val dao = database.database().syncStateDao()
        val existing = dao.get(collection.remoteName)
        dao.upsert(
            SyncStateEntity(
                collection = collection.remoteName,
                cursorUpdated = existing?.cursorUpdated,
                cursorId = existing?.cursorId,
                lastSuccessAt = existing?.lastSuccessAt,
                lastError = message,
            ),
        )
    }

    private suspend fun applyProfile(record: RemoteSyncRecord) {
        val dao = database.database().profileDao()
        if (record.deleted) {
            dao.deleteById(record.id)
            return
        }
        val fields = record.fields
        val targetWeight = fields["target_weight_kg"]?.jsonPrimitive?.doubleOrNull?.takeIf { it > 0.0 }
        val overrideJson = fields["targets_override"]?.let { if (it is JsonNull) null else it.toString() }
        dao.upsert(
            UserProfileEntity(
                id = record.id,
                sex = fields.text("sex", "unspecified"),
                birthDate = fields.text("birth_date", ""),
                heightCm = fields.number("height_cm"),
                weightKg = fields.number("weight_kg"),
                activityLevel = fields.text("activity_level", "sedentary"),
                goal = fields.text("goal", "maintain"),
                targetWeightKg = targetWeight,
                weeklyRateKg = fields.number("weekly_rate_kg"),
                experience = fields.text("experience", "beginner"),
                stepGoal = fields.integer("step_goal"),
                kcalTarget = fields.number("kcal_target"),
                proteinTargetG = fields.number("protein_target_g"),
                carbsTargetG = fields.number("carbs_target_g"),
                fatTargetG = fields.number("fat_target_g"),
                waterGoalMl = fields.integer("water_goal_ml"),
                units = fields.text("units", "metric"),
                targetsOverrideJson = overrideJson,
                clientUpdated = record.clientUpdated,
                deleted = false,
                dirty = false,
                serverUpdated = record.updated,
            ),
        )
    }

    private suspend fun applyUserPrefs(record: RemoteSyncRecord) {
        val dao = database.database().userPrefsDao()
        if (record.deleted) {
            dao.deleteById(record.id)
            return
        }
        val prefs = record.fields["prefs_json"]?.let { element ->
            if (element is JsonNull) "{}" else element.toString()
        } ?: "{}"
        dao.upsert(
            UserPrefsEntity(
                id = record.id,
                prefsJson = prefs,
                clientUpdated = record.clientUpdated,
                deleted = false,
                dirty = false,
                serverUpdated = record.updated,
            ),
        )
    }

    private fun UserProfileEntity.toSyncRecord(): LocalSyncRecord =
        LocalSyncRecord(
            collection = SyncCollection.PROFILES,
            id = id,
            clientUpdated = clientUpdated,
            deleted = deleted,
            dirty = dirty,
            serverUpdated = serverUpdated,
            fields = buildJsonObject {
                put("sex", JsonPrimitive(sex))
                put("birth_date", JsonPrimitive(birthDate))
                put("height_cm", JsonPrimitive(heightCm))
                put("weight_kg", JsonPrimitive(weightKg))
                put("activity_level", JsonPrimitive(activityLevel))
                put("goal", JsonPrimitive(goal))
                targetWeightKg?.let { put("target_weight_kg", JsonPrimitive(it)) }
                put("weekly_rate_kg", JsonPrimitive(weeklyRateKg))
                put("experience", JsonPrimitive(experience))
                put("step_goal", JsonPrimitive(stepGoal))
                put("kcal_target", JsonPrimitive(kcalTarget))
                put("protein_target_g", JsonPrimitive(proteinTargetG))
                put("carbs_target_g", JsonPrimitive(carbsTargetG))
                put("fat_target_g", JsonPrimitive(fatTargetG))
                put("water_goal_ml", JsonPrimitive(waterGoalMl))
                put("units", JsonPrimitive(units))
                targetsOverrideJson?.let { put("targets_override", parseJsonOrEmpty(it)) }
            },
        )

    private fun UserPrefsEntity.toSyncRecord(): LocalSyncRecord =
        LocalSyncRecord(
            collection = SyncCollection.USER_PREFS,
            id = id,
            clientUpdated = clientUpdated,
            deleted = deleted,
            dirty = dirty,
            serverUpdated = serverUpdated,
            fields = buildJsonObject {
                put("prefs_json", parseJsonOrEmpty(prefsJson))
            },
        )

    private suspend fun applyStepDay(record: RemoteSyncRecord) {
        val dao = database.database().stepDayDao()
        val fields = record.fields
        val localDate = fields.text("local_date", StepDaySync.localDateFromId(record.id).orEmpty())
        if (localDate.isBlank()) return
        if (record.deleted) {
            dao.deleteById(localDate)
            return
        }
        dao.upsert(
            StepDayEntity(
                localDate = localDate,
                steps = fields.integer("steps").coerceAtLeast(0),
                distanceM = fields.number("distance_m").coerceAtLeast(0.0),
                activeKcal = fields.number("active_kcal").coerceAtLeast(0.0),
                source = fields.text("source", "sensor"),
                goalAtTime = fields.integer("goal_at_time").coerceAtLeast(0),
                clientUpdated = record.clientUpdated,
                deleted = false,
                dirty = false,
                serverUpdated = record.updated,
            ),
        )
    }

    private fun StepDayEntity.toStepSyncRecord(): LocalSyncRecord =
        LocalSyncRecord(
            collection = SyncCollection.STEP_DAYS,
            id = StepDaySync.idFor(localDate),
            clientUpdated = clientUpdated,
            deleted = deleted,
            dirty = dirty,
            serverUpdated = serverUpdated,
            fields = buildJsonObject {
                put("local_date", JsonPrimitive(localDate))
                put("steps", JsonPrimitive(steps))
                put("distance_m", JsonPrimitive(distanceM))
                put("active_kcal", JsonPrimitive(activeKcal))
                put("source", JsonPrimitive(source))
                put("goal_at_time", JsonPrimitive(goalAtTime))
            },
        )

    private fun parseJsonOrEmpty(raw: String): JsonElement =
        try {
            Json.parseToJsonElement(raw).takeIf { it is JsonObject } ?: JsonObject(emptyMap())
        } catch (_: IllegalArgumentException) {
            JsonObject(emptyMap())
        }

    private fun JsonObject.text(
        key: String,
        default: String,
    ): String = this[key]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: default

    private fun JsonObject.number(key: String): Double = this[key]?.jsonPrimitive?.doubleOrNull ?: 0.0

    private fun JsonObject.integer(key: String): Int = this[key]?.jsonPrimitive?.intOrNull ?: 0
}
