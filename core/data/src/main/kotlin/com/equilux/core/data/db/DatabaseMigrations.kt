package com.equilux.core.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2: Migration = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `user_prefs` (" +
                "`id` TEXT NOT NULL, `prefs_json` TEXT NOT NULL, `client_updated` INTEGER NOT NULL, " +
                "`deleted` INTEGER NOT NULL, `dirty` INTEGER NOT NULL, `server_updated` TEXT, " +
                "PRIMARY KEY(`id`))",
        )
    }
}
