package com.equilux.app.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.equilux.core.data.ai.LlmHttpClient
import com.equilux.core.data.db.EquiluxDatabaseManager
import com.equilux.core.data.health.HealthConnectGatewayImpl
import com.equilux.core.data.health.StepSensorFallback
import com.equilux.core.data.network.AuthSyncSessionProvider
import com.equilux.core.data.network.KtorPocketBaseAuthApi
import com.equilux.core.data.network.PocketBaseAuthApi
import com.equilux.core.data.network.PocketBaseAuthRepository
import com.equilux.core.data.network.PocketBaseHttp
import com.equilux.core.data.network.createPocketBaseHttpClient
import com.equilux.core.data.preferences.DataStoreOnboardingRepository
import com.equilux.core.data.preferences.DataStoreProfileHistoryRepository
import com.equilux.core.data.preferences.DataStoreServerSettingsRepository
import com.equilux.core.data.preferences.DataStoreThemeSettingsRepository
import com.equilux.core.data.preferences.DataStoreTodayLayoutRepository
import com.equilux.core.data.repository.PrefsWellnessRepository
import com.equilux.core.data.repository.RoomProfileRepository
import com.equilux.core.data.repository.RoomStepDayRepository
import com.equilux.core.data.repository.RoomSyncStateRepository
import com.equilux.core.data.repository.RoomUserPrefsRepository
import com.equilux.core.data.security.DatabasePassphraseProvider
import com.equilux.core.data.security.KeystoreAead
import com.equilux.core.data.security.KeystoreSecretStore
import com.equilux.core.data.sync.KtorSyncRemote
import com.equilux.core.data.sync.RoomSyncLocalStore
import com.equilux.core.data.wallpaper.LocalWallpaperRepository
import com.equilux.core.domain.account.AuthRepository
import com.equilux.core.domain.account.OnboardingRepository
import com.equilux.core.domain.account.ServerSettingsRepository
import com.equilux.core.domain.data.HealthConnectGateway
import com.equilux.core.domain.data.ProfileHistoryRepository
import com.equilux.core.domain.data.ProfileRepository
import com.equilux.core.domain.data.StepDayRepository
import com.equilux.core.domain.data.SyncStateRepository
import com.equilux.core.domain.data.TodayLayoutRepository
import com.equilux.core.domain.data.UserPrefsRepository
import com.equilux.core.domain.preferences.ThemeSettingsRepository
import com.equilux.core.domain.preferences.WallpaperRepository
import com.equilux.core.domain.security.SecretStore
import com.equilux.core.domain.sync.SyncEngine
import com.equilux.core.domain.sync.SyncLocalStore
import com.equilux.core.domain.sync.SyncRemote
import com.equilux.core.domain.wellness.WellnessRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import kotlinx.coroutines.Dispatchers
import javax.inject.Singleton

private val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore(name = "equilux_prefs")
private val Context.secretsDataStore: DataStore<Preferences> by preferencesDataStore(name = "equilux_secrets")

@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    @Provides
    @Singleton
    fun provideThemeDataStore(
        @ApplicationContext context: Context,
    ): DataStore<Preferences> = context.themeDataStore

    @Provides
    @Singleton
    fun provideThemeSettingsRepository(dataStore: DataStore<Preferences>): ThemeSettingsRepository =
        DataStoreThemeSettingsRepository(dataStore)

    @Provides
    @Singleton
    fun provideWallpaperRepository(
        @ApplicationContext context: Context,
    ): WallpaperRepository = LocalWallpaperRepository(context, Dispatchers.IO)

    @Provides
    @Singleton
    fun provideDatabasePassphraseProvider(
        @ApplicationContext context: Context,
    ): DatabasePassphraseProvider =
        DatabasePassphraseProvider(
            dataStore = context.themeDataStore,
            aead = KeystoreAead(keyAlias = "equilux_db_passphrase_key"),
            ioDispatcher = Dispatchers.IO,
        )

    @Provides
    @Singleton
    fun provideDatabaseManager(
        @ApplicationContext context: Context,
        passphraseProvider: DatabasePassphraseProvider,
    ): EquiluxDatabaseManager =
        EquiluxDatabaseManager(
            context = context,
            passphraseProvider = passphraseProvider,
            ioDispatcher = Dispatchers.IO,
        )

    @Provides
    @Singleton
    fun provideSecretStore(
        @ApplicationContext context: Context,
    ): SecretStore =
        KeystoreSecretStore(
            dataStore = context.secretsDataStore,
            aead = KeystoreAead(keyAlias = "equilux_secret_store_key"),
            ioDispatcher = Dispatchers.IO,
        )

    @Provides
    @Singleton
    fun provideProfileRepository(database: EquiluxDatabaseManager): ProfileRepository = RoomProfileRepository(database)

    @Provides
    @Singleton
    fun provideStepDayRepository(database: EquiluxDatabaseManager): StepDayRepository = RoomStepDayRepository(database)

    @Provides
    @Singleton
    fun provideSyncStateRepository(database: EquiluxDatabaseManager): SyncStateRepository =
        RoomSyncStateRepository(database)

    @Provides
    @Singleton
    fun provideUserPrefsRepository(database: EquiluxDatabaseManager): UserPrefsRepository =
        RoomUserPrefsRepository(database)

    @Provides
    @Singleton
    fun provideWellnessRepository(userPrefsRepository: UserPrefsRepository): WellnessRepository =
        PrefsWellnessRepository(userPrefsRepository)

    @Provides
    @Singleton
    fun provideServerSettingsRepository(
        @ApplicationContext context: Context,
    ): ServerSettingsRepository = DataStoreServerSettingsRepository(context.themeDataStore)

    @Provides
    @Singleton
    fun provideHealthConnectGateway(
        @ApplicationContext context: Context,
    ): HealthConnectGateway = HealthConnectGatewayImpl(context)

    @Provides
    @Singleton
    fun provideStepSensorFallback(
        @ApplicationContext context: Context,
    ): StepSensorFallback = StepSensorFallback(context)

    @Provides
    @Singleton
    fun provideTodayLayoutRepository(
        @ApplicationContext context: Context,
    ): TodayLayoutRepository = DataStoreTodayLayoutRepository(context.themeDataStore)

    @Provides
    @Singleton
    fun provideProfileHistoryRepository(
        @ApplicationContext context: Context,
    ): ProfileHistoryRepository = DataStoreProfileHistoryRepository(context.themeDataStore)

    @Provides
    @Singleton
    fun provideOnboardingRepository(
        @ApplicationContext context: Context,
    ): OnboardingRepository = DataStoreOnboardingRepository(context.themeDataStore)

    @Provides
    @Singleton
    fun provideLlmHttpClient(): LlmHttpClient = LlmHttpClient()

    @Provides
    @Singleton
    fun provideHttpClient(): HttpClient = createPocketBaseHttpClient()

    @Provides
    @Singleton
    fun providePocketBaseHttp(client: HttpClient): PocketBaseHttp = PocketBaseHttp(client)

    @Provides
    @Singleton
    fun providePocketBaseAuthApi(http: PocketBaseHttp): PocketBaseAuthApi = KtorPocketBaseAuthApi(http)

    @Provides
    @Singleton
    fun provideAuthRepository(
        secretStore: SecretStore,
        serverSettings: ServerSettingsRepository,
        authApi: PocketBaseAuthApi,
    ): AuthRepository =
        PocketBaseAuthRepository(
            secretStore = secretStore,
            serverSettings = serverSettings,
            api = authApi,
            ioDispatcher = Dispatchers.IO,
        )

    @Provides
    @Singleton
    fun provideSyncRemote(
        http: PocketBaseHttp,
        serverSettings: ServerSettingsRepository,
    ): SyncRemote = KtorSyncRemote(http, serverSettings)

    @Provides
    @Singleton
    fun provideSyncLocalStore(database: EquiluxDatabaseManager): SyncLocalStore = RoomSyncLocalStore(database)

    @Provides
    @Singleton
    fun provideSyncEngine(
        local: SyncLocalStore,
        remote: SyncRemote,
        authRepository: AuthRepository,
    ): SyncEngine = SyncEngine(local, remote, AuthSyncSessionProvider(authRepository))
}
