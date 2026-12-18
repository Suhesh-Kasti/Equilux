# Toolchain (verified 2026-12-15 from official registries and docs)

## Pins

| Tool | Version | Notes |
|---|---|---|
| JDK | Temurin 17.0.21.1+2 | AGP 9.5 requires JDK 17. Installed in user space. |
| Gradle | 9.7.0 | AGP 9.5 min is 9.6.0; KGP 2.4.21 fully supports Gradle 7.6.3-9.7.0. (9.8.1 also built successfully but is outside KGP 2.4.21's table.) |
| AGP | 9.5.3 | Stable. Built-in Kotlin on by default. Max API 37, default build-tools 36.0.0. |
| Kotlin (KGP) | 2.4.21 | KGP table: Gradle 7.6.3-9.7.0, AGP up to 9.3.1 (9.5 works with AGP 9 built-in Kotlin). Kotlin 2.5.0 fails Hilt 2.61 (metadata 2.5.0 > max 2.4.0). |
| KSP | 2.3.15 | Independent versioning. Min Gradle 8.13+, min KGP 2.2.10+, min AGP 8.12.0. |
| Compose BOM | 2026.12.00 | Pulls Compose UI 1.13.1, Material3 1.5.0. |
| Compose compiler plugin | 2.4.21 | `org.jetbrains.kotlin.plugin.compose`, matches Kotlin. |
| Android SDK | platform 37.2 (android-37.2), build-tools 36.0.0 | Latest stable platform in the current SDK repository index (repository2-3.xml). repository2-1.xml only lists up to 36 and is stale. AndroidX core 1.19 / Compose 1.13 require compileSdk >= 37.1. minSdk 33, targetSdk 37. |
| Hilt | 2.61 | hilt-navigation-compose 1.4.0, hilt-work 1.4.0. |
| Room | 2.8.5 | sqlite-ktx stable line 2.7.1; let Room pull its matching sqlite version. |
| sqlcipher-android | 4.21.0 | net.zetetic:sqlcipher-android. |
| Navigation / Activity Compose | 2.10.2 / 1.13.0 | Type-safe navigation; activity-compose. |
| Core KTX | 1.19.1 | Also `core` 1.19.1 for Live Update compat APIs. |
| DataStore | 1.3.0 | preferences. |
| WorkManager | 2.12.0 | work-runtime-ktx. |
| Ktor | 3.6.2 | client-okhttp, content-negotiation, serialization-kotlinx-json. |
| kotlinx | serialization-json 1.13.0, coroutines 1.11.0, datetime 0.8.0 | |
| Coil | 3.7.0 | io.coil-kt.coil3:coil-compose. |
| Vico | 3.4.0 | com.patrykandpatrick.vico:compose-m3. |
| Backdrop | 2.0.2 | io.github.kyant0:backdrop. |
| MaterialKolor | 6.1.0 | Artifact renamed: com.materialkolor:material-kolor-material3 (old material-kolor is 5.0.1). |
| Health Connect | 1.1.0 | Stable; 1.2.0-alpha06 is alpha. Requires compileSdk 36 and AGP 8.9.1+. |
| CameraX | 1.7.0 | camera-core, camera-camera2, camera-lifecycle, camera-view. |
| ML Kit barcode | 17.3.0 | Bundled model, com.google.mlkit:barcode-scanning. |
| Credentials | 1.6.0 | credentials + credentials-play-services-auth (docs show 1.7.0-alpha03, excluded). |
| googleid | 1.2.1 | On Google Maven (dl.google.com/dl/android/maven2), not Maven Central. |
| Lifecycle | 2.11.1 | runtime-compose and viewmodel-compose. |
| Biometric / Profile / Tracing | 1.4.0 / 1.4.1 / 2.0.5 | |
| Macrobenchmark | 1.5.0 | benchmark-macro-junit4 (1.6.0-alpha03 excluded). |
| LeakCanary | 2.14 | 3.0-alpha-9 excluded. |
| Tests | JUnit 4.13.2, MockK 1.14.13, Turbine 1.2.1, MockWebServer 5.5.1 | |
| Lint/style | detekt 1.23.8, ktlint-gradle 15.0.1 (ktlint 1.8.0) | |

## AGP 9 built-in Kotlin gotchas

- Do not apply `org.jetbrains.kotlin.android`; AGP 9.0+ compiles Kotlin itself and rejects the old plugin with new DSL.
- Apply `org.jetbrains.kotlin.plugin.compose` and `org.jetbrains.kotlin.plugin.serialization` as needed; declaring them with 2.4.21 aligns KGP.
- Use `kotlin { compilerOptions { } }` instead of `android.kotlinOptions`. jvmTarget defaults to `compileOptions.targetCompatibility`.
- KSP plugin id is `com.google.devtools.ksp`; use `ksp(...)` configurations. No kapt.
- Hilt 2.61 getcha: hiltJavaCompileDebug reads Kotlin metadata with kotlin-metadata-jvm max 2.4.0; Kotlin 2.5.0 fails with "Provided Metadata instance has version 2.5.0". Use Kotlin 2.4.21.
- AGP 9 defaults: newDsl=true, useAndroidX=true, uniquePackageNames=true, targetSdk defaults to compileSdk, R8 full mode, resValues=false (enable in modules that use resValue).
- AGP 9 compileSdk minor versions: set `compileSdk = 37` and `compileSdkMinor = 2` (CommonExtension.compileSdkMinor). Platform package installs as platforms/android-37.2.
- Dependency verification: capture metadata with the real build tasks (`--write-verification-metadata sha256 :app:assembleDebug testDebugUnitTest detekt ktlintCheck :app:lintDebug`) so app deps are covered, not only `help`.

## Sources

- https://developer.android.com/build/releases/agp-9-5-0-release-notes
- https://developer.android.com/build/releases/agp-9-0-0-release-notes
- https://developer.android.com/build/migrate-to-built-in-kotlin
- https://kotlinlang.org/docs/gradle-configure-project.html
- https://github.com/google/ksp/releases/tag/2.3.15
- https://services.gradle.org/versions/current
- Google Maven and Maven Central maven-metadata.xml fetched 2026-12-15
