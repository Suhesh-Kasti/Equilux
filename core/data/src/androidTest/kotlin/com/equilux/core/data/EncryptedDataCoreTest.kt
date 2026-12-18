package com.equilux.core.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.equilux.core.data.db.EquiluxDatabaseManager
import com.equilux.core.data.repository.RoomProfileRepository
import com.equilux.core.data.repository.RoomStepDayRepository
import com.equilux.core.data.repository.RoomSyncStateRepository
import com.equilux.core.data.repository.RoomUserPrefsRepository
import com.equilux.core.data.security.DatabasePassphraseProvider
import com.equilux.core.data.security.KeystoreAead
import com.equilux.core.data.security.KeystoreSecretStore
import com.equilux.core.domain.data.StepDay
import com.equilux.core.domain.data.StepSource
import com.equilux.core.domain.data.SyncState
import com.equilux.core.domain.data.Units
import com.equilux.core.domain.data.UserPrefs
import com.equilux.core.domain.data.UserProfile
import com.equilux.core.domain.nutrition.ActivityLevel
import com.equilux.core.domain.nutrition.Experience
import com.equilux.core.domain.nutrition.Goal
import com.equilux.core.domain.nutrition.Sex
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class EncryptedDataCoreTest {
    @Test
    fun repositoriesPersistAndDatabaseFileIsEncrypted() =
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val suffix = System.nanoTime().toString()
            val dbName = "test_equilux_$suffix.db"
            val prefsFile = File(context.cacheDir, "test_db_prefs_$suffix.preferences_pb")
            val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
            val prefs = PreferenceDataStoreFactory.create(scope = scope, produceFile = { prefsFile })
            val keyAlias = "test_db_key_$suffix"
            val aead = KeystoreAead(keyAlias)
            val passphraseProvider = DatabasePassphraseProvider(prefs, aead)
            val manager = EquiluxDatabaseManager(
                context = context,
                passphraseProvider = passphraseProvider,
                databaseName = dbName,
            )
            val profiles = RoomProfileRepository(manager) { 1_000L }
            val steps = RoomStepDayRepository(manager) { 2_000L }
            val sync = RoomSyncStateRepository(manager)
            val prefsRepo = RoomUserPrefsRepository(manager) { 3_000L }

            val profile = sampleProfile()
            val savedProfile = profiles.saveProfile(profile)
            assertEquals(1_000L, savedProfile.clientUpdated)
            assertEquals(savedProfile, profiles.getProfile())
            assertEquals(savedProfile, profiles.observeProfile().first())

            val day = StepDay(
                localDate = "2026-12-17",
                steps = 8420,
                distanceM = 6100.0,
                activeKcal = 320.0,
                source = StepSource.HC,
                goalAtTime = 8000,
            )
            val savedDay = steps.saveDay(day)
            assertEquals(2_000L, savedDay.clientUpdated)
            assertEquals(savedDay, steps.getDay("2026-12-17"))
            assertEquals(listOf(savedDay), steps.observeDays("2026-12-01", "2026-12-31").first())

            sync.save(SyncState(collection = "profiles", cursorUpdated = "2026-12-17 00:00:00.000Z", cursorId = "abc"))
            assertEquals("2026-12-17 00:00:00.000Z", sync.get("profiles")?.cursorUpdated)

            val savedPrefs = prefsRepo.savePrefs(
                UserPrefs(id = "prefs0000000001", prefsJson = "{\"themePack\":\"CLOUD\"}"),
            )
            assertEquals(3_000L, savedPrefs.clientUpdated)
            assertEquals(savedPrefs, prefsRepo.getPrefs())

            val dbFile = context.getDatabasePath(dbName)
            assertFalse(!dbFile.exists())
            val header = ByteArray(16).also { bytes -> dbFile.inputStream().use { it.read(bytes) } }
            assertNotEquals("SQLite format 3\u0000", String(header, Charsets.US_ASCII))

            manager.close()
            context.deleteDatabase(dbName)
            prefsFile.delete()
            aead.deleteKey()
            scope.cancel()
        }

    @Test
    fun secretStoreEncryptsRoundTripsAndDeletes() =
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val suffix = System.nanoTime().toString()
            val prefsFile = File(context.cacheDir, "test_secret_prefs_$suffix.preferences_pb")
            val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
            val prefs = PreferenceDataStoreFactory.create(scope = scope, produceFile = { prefsFile })
            val aead = KeystoreAead("test_secret_key_$suffix")
            val store = KeystoreSecretStore(prefs, aead)

            val key = "sk-test-secret-value".toByteArray()
            store.put("ai_api_key", key)
            assertArrayEquals(key, store.get("ai_api_key"))
            assertNull(store.get("missing"))

            val updated = "sk-updated-secret".toByteArray()
            store.put("ai_api_key", updated)
            assertArrayEquals(updated, store.get("ai_api_key"))

            // Raw DataStore content must not contain plaintext or the raw key bytes.
            val raw = prefsFile.readBytes()
            assertFalse(String(raw, Charsets.ISO_8859_1).contains("sk-updated-secret"))

            store.delete("ai_api_key")
            assertNull(store.get("ai_api_key"))
            store.clearAll()
            prefsFile.delete()
            scope.cancel()
        }

    private fun sampleProfile(): UserProfile =
        UserProfile(
            id = "abcdefghijklmno",
            sex = Sex.FEMALE,
            birthDate = "1996-04-12",
            heightCm = 165.0,
            weightKg = 60.0,
            activityLevel = ActivityLevel.LIGHT,
            goal = Goal.MAINTAIN,
            targetWeightKg = 60.0,
            weeklyRateKg = 0.25,
            experience = Experience.BEGINNER,
            stepGoal = 8000,
            kcalTarget = 1900.0,
            proteinTargetG = 96.0,
            carbsTargetG = 220.0,
            fatTargetG = 57.0,
            waterGoalMl = 2100,
            units = Units.METRIC,
        )
}
