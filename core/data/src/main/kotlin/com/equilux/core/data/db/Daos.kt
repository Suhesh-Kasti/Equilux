package com.equilux.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE deleted = 0 ORDER BY client_updated DESC LIMIT 1")
    fun observe(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE deleted = 0 ORDER BY client_updated DESC LIMIT 1")
    suspend fun get(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: UserProfileEntity)

    @Query("UPDATE user_profile SET deleted = 1, dirty = 1, client_updated = :updated WHERE id = :id")
    suspend fun softDelete(
        id: String,
        updated: Long,
    )

    @Query("SELECT * FROM user_profile WHERE dirty = 1")
    suspend fun dirtyRecords(): List<UserProfileEntity>

    @Query("SELECT * FROM user_profile WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): UserProfileEntity?

    @Query("UPDATE user_profile SET dirty = 0, server_updated = :serverUpdated WHERE id = :id")
    suspend fun markSynced(
        id: String,
        serverUpdated: String?,
    )

    @Query("DELETE FROM user_profile WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface StepDayDao {
    @Query("SELECT * FROM step_day WHERE local_date = :date AND deleted = 0 LIMIT 1")
    fun observeDay(date: String): Flow<StepDayEntity?>

    @Query(
        "SELECT * FROM step_day WHERE deleted = 0 AND local_date BETWEEN :startDate AND :endDate " +
            "ORDER BY local_date ASC",
    )
    fun observeRange(
        startDate: String,
        endDate: String,
    ): Flow<List<StepDayEntity>>

    @Query("SELECT * FROM step_day WHERE local_date = :date AND deleted = 0 LIMIT 1")
    suspend fun getDay(date: String): StepDayEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: StepDayEntity)

    @Query("UPDATE step_day SET deleted = 1, dirty = 1, client_updated = :updated WHERE local_date = :date")
    suspend fun softDelete(
        date: String,
        updated: Long,
    )

    @Query("SELECT * FROM step_day WHERE dirty = 1")
    suspend fun dirtyRecords(): List<StepDayEntity>

    @Query("SELECT * FROM step_day WHERE local_date = :date LIMIT 1")
    suspend fun getAnyDay(date: String): StepDayEntity?

    @Query("UPDATE step_day SET dirty = 0, server_updated = :serverUpdated WHERE local_date = :date")
    suspend fun markSynced(
        date: String,
        serverUpdated: String?,
    )

    @Query("DELETE FROM step_day WHERE local_date = :date")
    suspend fun deleteById(date: String)
}

@Dao
interface UserPrefsDao {
    @Query("SELECT * FROM user_prefs WHERE deleted = 0 ORDER BY client_updated DESC LIMIT 1")
    fun observe(): Flow<UserPrefsEntity?>

    @Query("SELECT * FROM user_prefs WHERE deleted = 0 ORDER BY client_updated DESC LIMIT 1")
    suspend fun get(): UserPrefsEntity?

    @Query("SELECT * FROM user_prefs WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): UserPrefsEntity?

    @Query("SELECT * FROM user_prefs WHERE dirty = 1")
    suspend fun dirtyRecords(): List<UserPrefsEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: UserPrefsEntity)

    @Query("UPDATE user_prefs SET deleted = 1, dirty = 1, client_updated = :updated WHERE id = :id")
    suspend fun softDelete(
        id: String,
        updated: Long,
    )

    @Query("UPDATE user_prefs SET dirty = 0, server_updated = :serverUpdated WHERE id = :id")
    suspend fun markSynced(
        id: String,
        serverUpdated: String?,
    )

    @Query("DELETE FROM user_prefs WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface SyncStateDao {
    @Query("SELECT * FROM sync_state ORDER BY collection ASC")
    fun observeAll(): Flow<List<SyncStateEntity>>

    @Query("SELECT * FROM sync_state WHERE collection = :collection LIMIT 1")
    suspend fun get(collection: String): SyncStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SyncStateEntity)

    @Query("DELETE FROM sync_state WHERE collection = :collection")
    suspend fun delete(collection: String)
}
