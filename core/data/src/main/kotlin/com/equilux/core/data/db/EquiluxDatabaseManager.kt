package com.equilux.core.data.db

import android.content.Context
import androidx.room.Room
import com.equilux.core.data.security.DatabasePassphraseProvider
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

class EquiluxDatabaseManager(
    private val context: Context,
    private val passphraseProvider: DatabasePassphraseProvider,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val databaseName: String = DEFAULT_DATABASE_NAME,
    private val databaseFactory: (Context, String, ByteArray) -> EquiluxDatabase = ::buildEncryptedDatabase,
) {
    private val mutex = Mutex()
    private var database: EquiluxDatabase? = null
    private var passphraseBytes: ByteArray? = null

    suspend fun database(): EquiluxDatabase {
        mutex.lock()
        try {
            database?.let { return it }
            return openDatabaseLocked()
        } finally {
            mutex.unlock()
        }
    }

    suspend fun close() {
        mutex.lock()
        try {
            withContext(ioDispatcher) {
                database?.close()
                database = null
                passphraseBytes?.fill(0)
                passphraseBytes = null
            }
        } finally {
            mutex.unlock()
        }
    }

    private suspend fun openDatabaseLocked(): EquiluxDatabase =
        withContext(ioDispatcher) {
            val passphrase = passphraseProvider.getOrCreatePassphrase()
            var opened = false
            try {
                val db = databaseFactory(context.applicationContext, databaseName, passphrase.copyOf())
                db.openHelper.writableDatabase
                passphraseBytes?.fill(0)
                passphraseBytes = passphrase
                database = db
                opened = true
                db
            } finally {
                if (!opened) passphrase.fill(0)
            }
        }

    companion object {
        const val DEFAULT_DATABASE_NAME: String = "equilux.db"

        private fun buildEncryptedDatabase(
            context: Context,
            name: String,
            passphrase: ByteArray,
        ): EquiluxDatabase {
            System.loadLibrary("sqlcipher")
            val factory = SupportOpenHelperFactory(passphrase)
            return Room
                .databaseBuilder(context, EquiluxDatabase::class.java, name)
                .openHelperFactory(factory)
                .build()
        }
    }
}
