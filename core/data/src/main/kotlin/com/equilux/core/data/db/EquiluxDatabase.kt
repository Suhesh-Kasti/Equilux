package com.equilux.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [UserProfileEntity::class, StepDayEntity::class, SyncStateEntity::class, UserPrefsEntity::class],
    version = 2,
    exportSchema = true,
)
abstract class EquiluxDatabase : RoomDatabase() {
    abstract fun profileDao(): UserProfileDao

    abstract fun stepDayDao(): StepDayDao

    abstract fun syncStateDao(): SyncStateDao

    abstract fun userPrefsDao(): UserPrefsDao
}
