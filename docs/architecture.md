# Architecture

## 1. System overview

```
                        +---------------------------+
  Health Connect  --->  |        Android app        |  ---> AI provider (user URL + key)
  Step sensor     --->  |  Compose UI               |  ---> Open Food Facts (barcode)
  Camera (ML Kit) --->  |  ViewModels / use cases   |
                        |  Room (SQLCipher) = truth |
                        |  Sync engine + outbox     |
                        +-------------+-------------+
                                      | HTTPS (JSON, bearer token)
                              +-------v--------+
                              | Caddy (TLS)    |  Oracle VPS, Ubuntu arm64, Docker
                              +-------+--------+
                              | PocketBase     |  SQLite in a Docker volume, daily backups
                              +----------------+
```

Principles: offline-first, local source of truth, secrets stay on device, small surface area on the server, every number traceable to a documented formula.

## 2. Decision log

| # | Decision | Reason | Rejected |
|---|---|---|---|
| A1 | Native Kotlin + Compose | Health Connect, Keystore, AGSL shaders, RenderEffect, notifications and icon switching are first-class. Best 120 Hz smoothness | Flutter, React Native (extra bridge, weaker glass and Health Connect support) |
| A2 | minSdk 33 | Material You, RenderEffect and AGSL need no fallbacks. Health Connect is a system module from 34 | minSdk 26 (untestable fallback paths) |
| A3 | Room + SQLCipher | Encrypted at rest, typed queries, Flow | Plain Room, raw SQLite |
| A4 | Offline-first sync with outbox | App works without server. Simple conflict model | Server as source of truth |
| A5 | AI called from the phone | Key never reaches the server. No proxy to secure | Server-side proxy |
| A6 | Local reminders (WorkManager + AlarmManager) | No Firebase, no push infrastructure | FCM, UnifiedPush |
| A7 | PocketBase records with client-generated ids | Idempotent upserts, batch API, no custom server code beyond hooks | Custom Go or Node API |
| A8 | Kyant0 backdrop for glass | One library for blur and liquid glass (AGSL), Compose native | Haze (blur only), custom shaders from scratch |
| A9 | MaterialKolor for accent schemes | Full M3 scheme from any seed color | Hand-built palettes |
| A10 | Ktor client | One HTTP stack for PocketBase, AI, Open Food Facts, with plugins | Retrofit |
| A11 | Tink or Keystore AES-GCM for secrets | security-crypto (EncryptedSharedPreferences) is deprecated | androidx.security:security-crypto |
| A12 | Live pill with tiers (promoted notification on Android 16+, ongoing notification otherwise) | Standard platform API, no OEM SDKs, works with OEM surfaces | Overlay windows, accessibility tricks |
| A13 | Credential Manager Google sign-in plus a PocketBase JS hook | Native one-tap UX, server issues the normal session | Browser OAuth redirect flow |
| A14 | Code-defined layered vector scenes | No asset licenses, themeable, tiny, per-layer animation | Lottie or Rive files |
| A15 | Strict phases with gates and per-feature sync | Keeps the base solid, no big-bang integration | Build everything then fix |

## 3. Gradle modules and layout

```
app/                 UI shell, navigation, feature packages, notifications, workers, Hilt wiring
core/design/         Theme packs, tokens, glass, motion, fonts, layered scenes, animated icons, companion, components
core/domain/         Pure Kotlin (no Android imports): models, calculators, use cases, repository interfaces
core/data/           Room, DataStore, SecretStore, PocketBase client, sync, Health Connect, AI clients, Open Food Facts
benchmark/           Macrobenchmark and baseline profile generator
server/  docs/  scripts/  gradle/libs.versions.toml
```

Dependency rule (enforced by Gradle): app -> design, domain, data. data -> domain. design and domain depend on no other project module. core:domain being pure Kotlin makes the science fast to unit test on the JVM.

App package layout (com.equilux.app):

```
navigation/   Routes (serializable), NavHost, bottom bar
feature/      onboarding, today, move (steps, sleep), fuel, train, balance, insights, quicklog, delight, settings, account
notifications/ channels, receivers, planner, smart rules, live pill, RemoteInput handling
work/         StepSyncWorker, SleepSyncWorker, SyncWorker, PlannerWorker, InsightWorker, MealParseWorker
di/           Hilt modules
```

## 4. Presentation layer

- Pattern: unidirectional data flow. `Screen(state, onEvent)` is stateless. `ViewModel` owns `StateFlow<UiState>` built from repository flows with `combine` and `stateIn(WhileSubscribed(5000))`. One-shot effects use a `Channel` exposed as a Flow.
- Navigation Compose, type-safe routes (kotlinx.serialization). Tab bar: Today, Move | Quick Log | Fuel, Train. Quick Log is a raised round center button (glass in Frosted and Liquid) that opens the Quick Log sheet from any tab. Move has a segmented control Steps | Sleep. Settings opens from the avatar on Today. Balance opens from the Today energy card.
- Predictive back enabled (`enableOnBackInvokedCallback`). Shared element transitions for card to detail.
- Compose performance rules: strong skipping on (default in current Kotlin), immutable UiState, stable keys, `derivedStateOf` for thresholds, defer state reads to draw or layout lambdas for animated values, no lambdas allocating per item without `remember`. Check Compose compiler reports once per phase.
- Charts: Vico for line and bar. Rings, calendar and water wave are custom Canvas for full control.

## 5. Domain layer

- Calculators (pure functions, unit tested): `BmrCalculator`, `TargetCalculator`, `StepEnergyCalculator`, `GymEnergyCalculator`, `EnergyBalanceCalculator`, `FatChangeEstimator`, `LeanMassEstimator`, `NutrientTargets`, `InsightRules`. Formulas in docs/nutrition-science.md.
- Use cases: `LogMealFromText`, `LogMealFromBarcode`, `SaveMeal`, `AddWater`, `StartWorkout`, `FinishWorkout`, `ComputeDailySummary`, `GenerateInsight`, `SyncNow`.
- Models use value classes for units where cheap (Grams, Milligrams, Kilocalories).

## 6. Data layer

- Room is the source of truth. Entities and PocketBase mapping in docs/data-model.md. DAOs return Flow. Writes in transactions.
- Encryption: SQLCipher via `SupportOpenHelperFactory`. The 32-byte passphrase is random, wrapped by an Android Keystore AES-256-GCM key (StrongBox when available) and stored in DataStore as ciphertext. See docs/security.md.
- Settings: Preferences DataStore for theme, font, accent, glass, icon, units, notification config. Secrets (AI key, tokens) in `SecretStore` (Keystore AEAD).
- Repositories expose domain models. Mapping lives in data.

### 6.1 Health Connect ingestion

- `HealthConnectGateway` wraps the client. Daily totals use the aggregate API (`aggregateGroupByPeriod` over local days) so overlapping sources are deduplicated by Health Connect. Never sum raw StepsRecord rows.
- Incremental updates: store a changes token and call `getChanges`. If the token expired, re-aggregate the last 30 days.
- Triggers: app resume, WorkManager periodic (15 min), and manual pull-to-refresh.
- Fallback: `StepSensorGateway` using `TYPE_STEP_COUNTER` with persisted baseline (handle reboot reset). Used only when Health Connect has no step data source.
- Details: docs/integrations.md section 1.

### 6.2 Nutrition pipeline

```
text -> MealParser (LlmClient) -> raw JSON -> Validator/Clamper -> NutritionEstimate -> Review sheet -> SaveMeal (Room)
barcode -> ML Kit -> OpenFoodFactsClient -> FoodCache -> portion picker -> SaveMeal
notification reply -> MealParseWorker -> SaveMeal(needs_review = true)
```

- Canonical nutrient keys and units live in `NutrientCatalog` (core:domain). Meal items store macros in columns and the long tail as a JSON map keyed by catalog keys.
- All AI output is untrusted: parse, validate, clamp, then show for review.

### 6.3 AI client abstraction

```kotlin
interface LlmClient {
    suspend fun complete(request: LlmRequest): LlmResult   // system, user, maxTokens, temperature, expectJson
    suspend fun listModels(): List<String>                  // best effort
}
```

- `OpenAiCompatClient`: POST {base}/chat/completions, `Authorization: Bearer`. `AnthropicClient`: POST {base}/v1/messages, `x-api-key`, `anthropic-version: 2023-06-01`. Details and presets in docs/integrations.md section 2.
- Shared behavior: 30 s timeout, up to 2 retries with exponential backoff on 429 and 5xx, cancellation-safe, response size cap (1 MB), redacted logging (never headers or bodies in release).
- Prompts and schemas: docs/ai-prompts.md. Prompt templates are versioned constants with unit tests.

## 7. Sync engine

Offline-first with an outbox. Full field list in docs/data-model.md.

- Every syncable row has: `id` (15 char [a-z0-9], doubles as the PocketBase record id), `client_updated` (epoch ms), `deleted` (bool tombstone), `dirty` (bool), `server_updated` (string cursor).
- Push: collect dirty rows per collection, send in chunks of up to 50 with the PocketBase batch endpoint using upsert. On success clear `dirty` and store `server_updated`.
- Pull: per collection, request records with `(updated, id)` greater than the stored cursor, sorted by `updated,id`, page size 200. Apply in a transaction.
- Conflict: if a local row is dirty and `local.client_updated > remote.client_updated` keep local (it will push). Otherwise take remote.
- Deletes: set `deleted = true` and `dirty = true`, hide in UI, push, then purge locally after the server acknowledges. Server purges tombstones older than 90 days (hook).
- Auth: email and password against the `users` auth collection. Store the token in SecretStore. Refresh on 401 once, then require sign in.
- Scheduling: debounce 5 s after local writes while foreground, WorkManager periodic every 15 min with network constraint, manual sync button. Exponential backoff on failure.
- Backfill on first sign in: push everything, then pull.
- Never block the UI on sync. Show a small status chip: Synced, Syncing, Offline, Needs sign in.

## 8. Server (PocketBase)

- Collections, rules and indexes: docs/data-model.md section 3. Created by JS migrations in server/pb_migrations (never by hand in the admin UI).
- Hooks (server/pb_hooks): force `owner` to the authenticated user on create, purge old tombstones daily, optional weekly report writer to the `notifications` collection.
- Deployment, hardening, backups: docs/backend-deploy.md.

## 9. Notifications and background work

Full spec: docs/live-and-smart-notifications.md (live pill, smart rules, background and battery strategy). Summary below.

- Channels (created at app start): water, meals, movement, workout, summary. Importance default or low. Lock screen visibility private.
- Scheduling: WorkManager for periodic checks plus `AlarmManager.setAndAllowWhileIdle` for meal and water reminder times (inexact, no exact-alarm permission). A `BOOT_COMPLETED` receiver reschedules everything.
- Actions: water buttons use broadcast PendingIntents (`FLAG_IMMUTABLE`). The inline reply uses `RemoteInput` and requires a mutable PendingIntent (`FLAG_MUTABLE`) with an explicit component. Receivers hand work to a Worker so they return fast.
- Workout timer: store `startedAt` in Room. Notification uses `setUsesChronometer(true)` and `setWhen(startedAt)`. No foreground service.
- Android 13+ `POST_NOTIFICATIONS` requested after onboarding, with rationale.
- OxygenOS battery behavior: some builds kill background work. In Settings add a "Reliable reminders" help screen that opens the battery optimization settings for the app. Never ask for `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` unless the human approves.

## 10. Theming architecture (summary, details in docs/design.md)

`ThemeSettings(mode, dynamicColor, seedColor, fontFamily, surfaceStyle, pureBlack, motion, iconVariant)` is persisted in DataStore and exposed as a StateFlow at the activity root. `EquiluxTheme(settings)` builds the ColorScheme (dynamic or MaterialKolor), Typography (font swap), Shapes, motion tokens, and a `LocalSurfaceStyle` composition local that components read. Icon variants switch with activity-alias components.

## 11. Build configuration

- Version catalog gradle/libs.versions.toml. Gradle wrapper 9.7.0 (AGP 9.5 needs >= 9.6.0; Kotlin 2.4.21 supports <= 9.7.0). AGP 9.5.3 with built-in Kotlin (do not apply org.jetbrains.kotlin.android). JDK 17. Kotlin 2.4.21 with the Compose compiler plugin (Hilt 2.61 supports metadata up to 2.4.0). KSP 2.3.15 for Room and Hilt. compileSdk 37.2 (compileSdk = 37, compileSdkMinor = 2), targetSdk 37, build-tools 36.0.0.
- Build types: `debug` (suffix .debug, debuggable, LeakCanary), `release` (R8 full mode, resource shrinking, baseline profile, signed with a local keystore referenced from keystore.properties, never committed), `benchmark` (release-like, debug-signed, not debuggable).
- Security flags: `allowBackup=false`, `dataExtractionRules` excluding everything, `usesCleartextTraffic=false`, network security config, all components `exported=false` except launcher aliases and the Health Connect rationale alias.
- Lint and style: detekt, ktlint (Spotless or plugin), Android lint with warnings as errors for security-related checks.
- Gradle dependency verification enabled (gradle/verification-metadata.xml).

## 12. Dependency checklist (resolve real versions before use)

| Purpose | Coordinates |
|---|---|
| Compose | androidx.compose:compose-bom, material3, ui-tooling (debug) |
| Navigation | androidx.navigation:navigation-compose |
| Lifecycle | androidx.lifecycle:lifecycle-runtime-compose, lifecycle-viewmodel-compose |
| DI | com.google.dagger:hilt-android, hilt-compiler (KSP), androidx.hilt:hilt-navigation-compose, androidx.hilt:hilt-work |
| DB | androidx.room:room-runtime, room-ktx, room-compiler (KSP); net.zetetic:sqlcipher-android; androidx.sqlite:sqlite-ktx |
| Prefs | androidx.datastore:datastore-preferences |
| Crypto | com.google.crypto.tink:tink-android (or plain Keystore AES-GCM) |
| Background | androidx.work:work-runtime-ktx |
| HTTP | io.ktor:ktor-client-okhttp, ktor-client-content-negotiation, ktor-serialization-kotlinx-json |
| JSON/time | org.jetbrains.kotlinx:kotlinx-serialization-json, kotlinx-datetime, kotlinx-coroutines-android |
| Health | androidx.health.connect:connect-client |
| Camera/barcode | androidx.camera:camera-camera2, camera-lifecycle, camera-view; com.google.mlkit:barcode-scanning (bundled model) |
| Images | io.coil-kt.coil3:coil-compose |
| Charts | com.patrykandpatrick.vico:compose-m3 |
| Glass | io.github.kyant0:backdrop (and io.github.kyant0:shapes for continuous corners, optional) |
| Accent schemes | com.materialkolor:material-kolor-material3 (6.1.0; renamed from material-kolor in 6.x) |
| Biometrics | androidx.biometric:biometric |
| Google sign-in | androidx.credentials:credentials, credentials-play-services-auth, com.google.android.libraries.identity.googleid:googleid |
| Perf | androidx.profileinstaller, androidx.benchmark:benchmark-macro-junit4, androidx.tracing:tracing |
| Debug | com.squareup.leakcanary:leakcanary-android (debug only) |
| Tests | junit, io.mockk:mockk, app.cash.turbine:turbine, kotlinx-coroutines-test, androidx.compose.ui:ui-test-junit4, com.squareup.okhttp3:mockwebserver |

## 13. Failure modes to design for

- Health Connect not installed or permission revoked: show a recovery card, never crash.
- AI returns invalid JSON: one repair retry with the validation error, then show manual entry prefilled with the user's text.
- Server unreachable: app stays fully usable. Outbox grows. Status chip shows Offline.
- Clock or time zone change: day buckets use stored `local_date`. Recompute summaries on zone change.
- Process death mid-workout or mid-parse: state is in Room, not in memory.

## 14. New modules at a glance

- Sleep: `SleepGateway` (Health Connect sleep sessions), `SleepRepository`, `SleepScoreCalculator` (core:domain), manual timer stored as timestamps. Spec: docs/sleep-and-habits.md.
- Live pill and smart notifications: `PillContentResolver` (slot to metric to text), `PillPublisher` (tier A or B), `NotificationPlanner` (rules, budget, adaptive frequency), `NotificationActionReceiver`. Spec: docs/live-and-smart-notifications.md.
- Account: `GoogleSignInClient` (Credential Manager), `AccountRepository`, `RestoreUseCase`. Spec: docs/auth-google.md.
- Layered scenes: `LayerSceneState` (one frame clock, per-layer transforms read in graphics layers), `Layer` DSL, `Companion`. Spec: docs/design.md sections 7 and 13.
- Preferences sync: one `user_prefs` record holds appearance, Today layout, pill config and notification preferences (no secrets).

## 15. Quality architecture (why it stays solid)

- Phases and gates (docs/ROADMAP.md) with `scripts/gate.sh`.
- Pure Kotlin domain with golden tests, so formulas and scores cannot regress silently.
- Every feature owns its sync collection and test, so restore after reinstall always covers everything shipped so far.
- Feature flags for unfinished work. Deterministic rule-based notifications and insights so behavior is testable.
- Frame and battery budgets are tested, not assumed (docs/testing-performance.md).

## 16. In-app update prompt (final phase, human request 2026-12-17)

Add at the end after server deployment. The server publishes an update manifest (versionCode, versionName, apkUrl on the Cloudflare Tunnel HTTPS domain, sha256, size, release notes, optional minSupportedVersion) and can signal it through the notification inbox or a lightweight check. The app shows a single popup: Update / Ignore (Ignore is remembered per version). Update downloads the APK over HTTPS, verifies the package signature certificate matches the installed release signer and the sha256/size, then launches the system package installer; adding REQUEST_INSTALL_PACKAGES (or any unknown-sources permission) requires explicit human approval first.
