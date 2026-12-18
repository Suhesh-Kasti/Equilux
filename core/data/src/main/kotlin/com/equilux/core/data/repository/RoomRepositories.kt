package com.equilux.core.data.repository

import com.equilux.core.data.db.EquiluxDatabaseManager
import com.equilux.core.data.db.toDomain
import com.equilux.core.data.db.toEntity
import com.equilux.core.domain.data.ProfileRepository
import com.equilux.core.domain.data.StepDay
import com.equilux.core.domain.data.StepDayRepository
import com.equilux.core.domain.data.SyncState
import com.equilux.core.domain.data.SyncStateRepository
import com.equilux.core.domain.data.UserPrefs
import com.equilux.core.domain.data.UserPrefsRepository
import com.equilux.core.domain.data.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

class RoomProfileRepository(
    private val database: EquiluxDatabaseManager,
    private val clock: () -> Long = System::currentTimeMillis,
) : ProfileRepository {
    override fun observeProfile(): Flow<UserProfile?> =
        flow {
            val dao = database.database().profileDao()
            emitAll(dao.observe().map { it?.toDomain() })
        }

    override suspend fun getProfile(): UserProfile? =
        database
            .database()
            .profileDao()
            .get()
            ?.toDomain()

    override suspend fun saveProfile(profile: UserProfile): UserProfile {
        val stamped = profile.copy(clientUpdated = clock(), deleted = false, dirty = true)
        database.database().profileDao().upsert(stamped.toEntity())
        return stamped
    }

    override suspend fun deleteProfile(id: String) {
        database.database().profileDao().softDelete(id, clock())
    }
}

class RoomStepDayRepository(
    private val database: EquiluxDatabaseManager,
    private val clock: () -> Long = System::currentTimeMillis,
) : StepDayRepository {
    override fun observeDay(localDate: String): Flow<StepDay?> =
        flow {
            val dao = database.database().stepDayDao()
            emitAll(dao.observeDay(localDate).map { it?.toDomain() })
        }

    override fun observeDays(
        startDate: String,
        endDate: String,
    ): Flow<List<StepDay>> =
        flow {
            val dao = database.database().stepDayDao()
            emitAll(dao.observeRange(startDate, endDate).map { list -> list.map { it.toDomain() } })
        }

    override suspend fun getDay(localDate: String): StepDay? =
        database
            .database()
            .stepDayDao()
            .getDay(localDate)
            ?.toDomain()

    override suspend fun saveDay(day: StepDay): StepDay {
        val stamped = day.copy(clientUpdated = clock(), deleted = false, dirty = true)
        database.database().stepDayDao().upsert(stamped.toEntity())
        return stamped
    }

    override suspend fun deleteDay(localDate: String) {
        database.database().stepDayDao().softDelete(localDate, clock())
    }
}

class RoomSyncStateRepository(
    private val database: EquiluxDatabaseManager,
) : SyncStateRepository {
    override fun observeAll(): Flow<List<SyncState>> =
        flow {
            val dao = database.database().syncStateDao()
            emitAll(dao.observeAll().map { list -> list.map { it.toDomain() } })
        }

    override suspend fun get(collection: String): SyncState? =
        database
            .database()
            .syncStateDao()
            .get(collection)
            ?.toDomain()

    override suspend fun save(state: SyncState) {
        database.database().syncStateDao().upsert(state.toEntity())
    }

    override suspend fun delete(collection: String) {
        database.database().syncStateDao().delete(collection)
    }
}

class RoomUserPrefsRepository(
    private val database: EquiluxDatabaseManager,
    private val clock: () -> Long = System::currentTimeMillis,
) : UserPrefsRepository {
    override fun observePrefs(): Flow<UserPrefs?> =
        flow {
            val dao = database.database().userPrefsDao()
            emitAll(dao.observe().map { it?.toDomain() })
        }

    override suspend fun getPrefs(): UserPrefs? =
        database
            .database()
            .userPrefsDao()
            .get()
            ?.toDomain()

    override suspend fun savePrefs(prefs: UserPrefs): UserPrefs {
        val stamped = prefs.copy(clientUpdated = clock(), deleted = false, dirty = true)
        database.database().userPrefsDao().upsert(stamped.toEntity())
        return stamped
    }

    override suspend fun deletePrefs(id: String) {
        database.database().userPrefsDao().softDelete(id, clock())
    }
}
