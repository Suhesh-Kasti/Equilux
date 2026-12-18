package com.equilux.core.data.preferences

import com.equilux.core.data.repository.PrefsWellnessRepository
import com.equilux.core.domain.data.UserPrefs
import com.equilux.core.domain.data.UserPrefsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

private class FakePrefsRepository : UserPrefsRepository {
    private val state = MutableStateFlow<UserPrefs?>(null)

    override fun observePrefs(): Flow<UserPrefs?> = state

    override suspend fun getPrefs(): UserPrefs? = state.value

    override suspend fun savePrefs(prefs: UserPrefs): UserPrefs {
        state.value = prefs
        return prefs
    }

    override suspend fun deletePrefs(id: String) {
        state.value = null
    }
}

class PrefsWellnessRepositoryTest {
    @Test
    fun updatesPersistAcrossRepositoryInstances() =
        runTest {
            val prefs = FakePrefsRepository()
            val first = PrefsWellnessRepository(prefs)
            val today = LocalDate.now().toString()
            first.update {
                it.copy(
                    waterByDate = mapOf(today to 750),
                    sleepGoalHours = 7.5f,
                    lastInsight = "Good protein",
                )
            }
            first.update { snapshot ->
                snapshot.copy(
                    sleep =
                        snapshot.sleep + com.equilux.core.domain.wellness
                            .SleepEntry("s1", today, 23 * 60, 7 * 60),
                )
            }
            val second = PrefsWellnessRepository(prefs)
            val snapshot = second.snapshot.first()
            assertEquals(750, snapshot.waterFor(today))
            assertEquals(7.5f, snapshot.sleepGoalHours, 0.001f)
            assertEquals("Good protein", snapshot.lastInsight)
            assertEquals(1, snapshot.sleep.size)
            assertTrue(snapshot.sleep.first().source == "manual")
        }
}
