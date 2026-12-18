package com.equilux.core.data.preferences

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.equilux.core.domain.preferences.CompanionStyle
import com.equilux.core.domain.preferences.FontChoice
import com.equilux.core.domain.preferences.IconLook
import com.equilux.core.domain.preferences.MotionPreference
import com.equilux.core.domain.preferences.SurfaceStyle
import com.equilux.core.domain.preferences.ThemeMode
import com.equilux.core.domain.preferences.ThemePack
import com.equilux.core.domain.preferences.ThemeSettings
import com.equilux.core.domain.preferences.WallpaperKind
import com.equilux.core.domain.preferences.WallpaperSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class DataStoreThemeSettingsRepositoryTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun emptyStoreEmitsDefaults() =
        runTest {
            val file = File(tempFolder.root, "defaults.preferences_pb")
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler) + Job())
            val store = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
            val repository = DataStoreThemeSettingsRepository(store)
            assertEquals(ThemeSettings(), repository.settings.first())
            scope.cancel()
        }

    @Test
    fun updatePersistsEveryFieldAcrossRecreation() =
        runTest {
            val file = File(tempFolder.root, "persist.preferences_pb")
            val updated = ThemeSettings(
                themeMode = ThemeMode.DARK,
                themePack = ThemePack.MINT,
                dynamicColor = true,
                customSeedArgb = 0xFF336699,
                fontChoice = FontChoice.LORA,
                surfaceStyle = SurfaceStyle.LIQUID,
                pureBlack = true,
                calmMode = true,
                motion = MotionPreference.REDUCED,
                iconLook = IconLook.MIDNIGHT,
                companionEnabled = false,
                companionName = "Mochi",
                companionStyle = CompanionStyle.MOON,
                wallpaper = WallpaperSettings(
                    kind = WallpaperKind.ONLINE,
                    localPath = "/data/user/0/com.equilux.app/files/wallpapers/online_abc.jpg",
                    sourceUrl = "https://wallhaven.cc/w/abc",
                    title = "1440x2560",
                    author = "nightowl",
                ),
                displayName = "Alex",
            )
            val firstScope = CoroutineScope(StandardTestDispatcher(testScheduler) + Job())
            val firstStore = PreferenceDataStoreFactory.create(scope = firstScope, produceFile = { file })
            val firstRepository = DataStoreThemeSettingsRepository(firstStore)
            firstRepository.update { updated }
            assertEquals(updated, firstRepository.settings.first())
            firstScope.cancel()
            testScheduler.advanceUntilIdle()

            val secondScope = CoroutineScope(StandardTestDispatcher(testScheduler) + Job())
            val secondStore = PreferenceDataStoreFactory.create(scope = secondScope, produceFile = { file })
            val secondRepository = DataStoreThemeSettingsRepository(secondStore)
            assertEquals(updated, secondRepository.settings.first())
            secondScope.cancel()
        }

    @Test
    fun transformReceivesCurrentSettings() =
        runTest {
            val file = File(tempFolder.root, "transform.preferences_pb")
            val scope = CoroutineScope(StandardTestDispatcher(testScheduler) + Job())
            val store = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
            val repository = DataStoreThemeSettingsRepository(store)
            repository.update { it.copy(themeMode = ThemeMode.LIGHT) }
            repository.update { it.copy(pureBlack = true) }
            val result = repository.settings.first()
            assertEquals(ThemeMode.LIGHT, result.themeMode)
            assertEquals(true, result.pureBlack)
            scope.cancel()
        }
}
