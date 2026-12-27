# Equilux

**Move. Fuel. Rest.**

Equilux is a native Android wellness app built with Kotlin and Jetpack Compose. It connects to Health Connect for steps, sleep, workouts and related health data, logs meals with text or photo AI analysis through your own provider, tracks training plans and workouts, shows a live status-bar pill and smart notifications, and syncs encrypted data to a self-hosted PocketBase server.

Package: `com.equilux.app` · Minimum Android: 13 (API 33) · Current version: 1.0.10

## Features

- **Today**: real step ring, sleep, calories/macros, water, streak, insight, layout editor and Calm mode.
- **Move**: Health Connect steps/sleep/workouts/distance/calories/heart rate/weight/body fat, sensor fallback, day detail and a unified history calendar.
- **Fuel**: real meal and water totals, AI meal logging with text/photo, editable nutrient review, AI model list, daily cap and estimates consent, insights, Balance and weekly recap.
- **Exercise plan**: Settings > Exercise plan lets you add curated gym/calisthenics/home exercises per weekday with sets, reps and estimated calories; Train shows today's exercises and uses the estimate for workout burn.
- **Train**: weekly plan editor (weekday, name, muscle chips, rest day), workout timer, finish sheet, manual workout entry, 7-day muscle frequency and calendar markers.
- **Live pill and notifications**: silent ongoing live pill with sleep/calories/steps slots, progress style, quick actions, pill reminders with exact alarms when allowed, and Today summary.
- **Privacy and permissions**: Settings > Privacy > Permissions manages notifications, photos, camera, OTA install access, exact alarms and all Health Connect read permissions; local-only cycle tracking is stored only on the phone.
- **OTA updates**: in-app update dialog with changelog, **Update now** and **Remind me later**, SHA-256/size verification and system installer handoff; always selects the highest available version.
- **Sync and auth**: email/password and Google Sign-In (Credential Manager) with encrypted Room storage, Keystore AI key storage and PocketBase sync.

## Requirements

- JDK 17
- Android SDK platform `android-37.2` (compileSdk 37, compileSdkMinor 2) and build-tools `36.0.0`
- Android device/emulator API 33+ for running the app
- Linux/macOS shell; `adb` for install and UI checks
- `local.properties` with `sdk.dir=/path/to/Android/Sdk` (or `ANDROID_HOME`)

## Build and install

```bash
./gradlew :app:assembleDebug --console=plain
./gradlew :app:assembleRelease --console=plain
adb install -r app/build/outputs/apk/release/app-release.apk
```

The local release build signs with `keystore.properties` (gitignored) when present. For the working Equilux build, point it at the debug keystore:

```properties
# keystore.properties (never commit)
storeFile=/home/you/.android/debug.keystore
storePassword=android
keyAlias=androiddebugkey
keyPassword=android
```

Release APK output: `app/build/outputs/apk/release/app-release.apk`.

## Checks and tests

```bash
./gradlew ktlintCheck detekt --console=plain
./gradlew :core:domain:test :core:data:testDebugUnitTest :app:testDebugUnitTest --console=plain
./gradlew :app:lintDebug --console=plain
scripts/gate.sh quick        # fast local gate
scripts/gate.sh full         # full gate including device checks
```

## Google Sign-In

Google Sign-In requires the app signing SHA-1 to be registered for the package in Google Cloud Console:

1. Create/select a Google Cloud project and OAuth consent screen.
2. Create an OAuth client ID of type **Web application**. Put its client ID in:
   - `gradle.properties` as `eq.googleWebClientId=...`
   - `server/.env` as `GOOGLE_WEB_CLIENT_ID=...`
3. Create Android OAuth client IDs for package `com.equilux.app` (and `com.equilux.app.debug` for debug builds) with the signing key SHA-1.
4. Get the local debug/release SHA-1:

```bash
keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android | grep SHA1:
# Equilux local key SHA-1: FE:1F:FB:67:B4:17:52:9C:D9:DB:66:DC:BF:62:24:21:B7:7E:EC:66
```

A different signing key (for example an APK signed on a different machine or CI runner) produces “Sign in cancelled” from Credential Manager. Always sign releases with the registered key.

## AI provider setup

Open **Settings > AI provider** in the app. Current model presets (December 2026):

| Provider | Base URL | Default model | Other suggested models |
|---|---|---|---|
| Gemini (OpenAI-compatible) | `https://generativelanguage.googleapis.com/v1beta/openai` | `gemini-4-hydrogen` | automatic fallback: `gemini-3.8-flash`, then `gemini-3.5-flash-lite` (per API key) |
| OpenAI | `https://api.openai.com/v1` | `gpt-6-luna` | `gpt-6.1-terra`, `gpt-6.2-sol`, `gpt-6.3-astra` |
| Anthropic | `https://api.anthropic.com` | `claude-haiku-5-5` | `claude-sonnet-5-5`, `claude-opus-5-5` |
| Local AI (Ollama/LM Studio) | `http://127.0.0.1:11434/v1` or `http://<LAN-IP>:11434/v1` | `llama3.2` (editable) | loaded from your server |
| DeepSeek/OpenRouter/custom | provider base URL | provider model | loaded from provider |

- **Free Gemini strategy (per key):** `gemini-4-hydrogen` first with `reasoning_effort: low` for best portion accuracy; on per-model 429 rate limit it automatically retries the same photo on `gemini-3.8-flash`, then `gemini-3.5-flash-lite` before moving to the next saved API key.
- **Multiple API keys:** Settings > AI provider supports up to 12 saved keys with **+ Add key**; keys are masked, removable, tried in order, and automatically skipped for the rest of the day when exhausted. The daily request cap scales with the number of saved keys.
- API keys are stored only in the Android Keystore-backed `SecretStore` and are never synced or included in exports. Local/LAN servers may leave the key blank.
- Switching provider clears the previous provider's model list and resets to that provider's default; **Models** loads chat models only, filters provider mismatches and normalizes `models/` prefixes. **Test connection** reports the model being tested and clear URL/key/model errors. Confirm the estimates consent toggle before saving.
- AI meal analysis returns a fixed JSON nutrition schema with one automatic repair retry; values are estimates and can be edited per item before saving.
- **No on-device model download:** as of December 2026 there is no established small open-weight model trained specifically for reliable food-calorie/macronutrient estimation from photos that can be downloaded and run safely in-app. Equilux therefore keeps cloud providers and optional local Ollama/LM Studio endpoints instead of shipping a large, slow model that would use RAM and battery.

## Health Connect and permissions

Settings > Health Connect connects read-only access for steps, sleep, workouts, distance, active calories, heart rate, weight and body fat. Health Connect requires the Health Connect app/provider to be installed and the user to approve permissions on the device.

Settings > Privacy > Permissions shows live status and actions for notifications, photos, camera, install unknown apps (OTA), exact alarms (pill reminders) and every Health Connect permission. Settings > Privacy > Cycle tracking is a local-only estimate stored in device preferences; it is never synced or sent to AI.

## Signup mode

`server/.env` controls Google signup/login: `SIGNUP_MODE=open` allows any verified Google account to create or sign in (required for public releases; otherwise new users see "Sign-up is not available for this account"), `allowlist` restricts new accounts to `ALLOWED_EMAILS`, and `closed` allows only existing users. Production is currently `open`.

## OTA server

The production server runs on the Oracle VPS behind Cloudflare Tunnel and Caddy:

- Public base URL: `https://equilux.suhesh.com.np`
- Health: `GET /api/health`
- OTA manifest: `GET /api/equilux/update`
- Static downloads: `https://equilux.suhesh.com.np/downloads/equilux-vX.Y.Z-<sha8>.apk` and `downloads/update.json`

`server/pb_hooks/update.pb.js` selects the highest `versionCode` across the server manifest (`APP_UPDATE_MANIFEST_URL`) and the latest GitHub release `update.json`, with `APP_UPDATE_*` env variables as fallback. The manifest response contains `version_code`, `version_name`, `apk_url`, `sha256`, `size_bytes` and `changelog`.

PocketBase bakes hooks into its image, so after editing hooks deploy with:

```bash
scp server/pb_hooks/*.pb.js oracle:~/equilux/server/pb_hooks/
ssh oracle "cd ~/equilux/server && docker compose -f docker-compose.prod.yml up -d --build pocketbase && docker compose -f docker-compose.prod.yml restart caddy"
```

Caddy serves `~/equilux/downloads` at `/downloads/*` via `../downloads:/srv/downloads:ro` and `handle_path /downloads/*`.

## Publishing an update (changelog + OTA + GitHub Release)

1. Bump `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Add `docs/releases/vX.Y.Z.md` with the user-facing changelog bullets.
3. Run checks and build the signed release locally:
   ```bash
   ./gradlew ktlintCheck detekt :app:lintDebug :app:assembleRelease --console=plain
   ```
4. Publish the signed APK and manifest to Oracle:
   - Generate `update.json` with `versionCode`, `versionName`, `apkUrl` (`https://equilux.suhesh.com.np/downloads/equilux-vX.Y.Z-<sha8>.apk`), `sha256`, `sizeBytes`, `changelog` (contents of `docs/releases/vX.Y.Z.md`).
   - Copy the APK to `~/equilux/downloads/equilux-vX.Y.Z-<sha8>.apk` and `update.json` to `~/equilux/downloads/update.json`.
   - Update `APP_UPDATE_*` in `server/.env` (fallback) and restart PocketBase/Caddy.
5. Stage the signed APK for the GitHub release: copy `app/build/outputs/apk/release/app-release.apk` to `release-apk/equilux-vX.Y.Z.apk`.
6. Commit and push to `master`.

The GitHub Actions workflow `.github/workflows/android-release.yml` then:

- Builds debug + release verification APKs (workflow artifact `equilux-apk`) with no signing secret required.
- Publishes the committed `release-apk/equilux-vX.Y.Z.apk` only after verifying its signer certificate SHA-1 (`FE:1F:...EC:66`), then creates/updates the GitHub Release `vX.Y.Z` with `equilux-vX.Y.Z.apk` and `update.json` (SHA-256, size, GitHub download URL and `docs/releases/vX.Y.Z.md` changelog).
- If `release-apk/equilux-vX.Y.Z.apk` is not present in the commit, it exits successfully with a notice instead of failing (no failure email).
- Never publishes the ephemeral CI-built APK, so Google Sign-In and OTA update signatures stay consistent.

Changelog location: `docs/releases/vX.Y.Z.md`.

The app checks `/api/equilux/update` on launch and on foreground resume. If a higher version exists it shows the update dialog with the changelog and **Update now** / **Remind me later**; Settings > Software update keeps **Check for updates** and **Download and install**.

## Server environment

See `server/.env.example`. Never commit `server/.env`, `.admin-credentials`, `keystore.properties`, `*.jks`, or `local.properties`.

Key production variables: `PB_VERSION`, `PB_ENCRYPTION_KEY`, `GOOGLE_WEB_CLIENT_ID`, `SIGNUP_MODE`, `ALLOWED_EMAILS`, `APP_UPDATE_MANIFEST_URL`, `APP_UPDATE_VERSION_CODE`, `APP_UPDATE_VERSION_NAME`, `APP_UPDATE_APK_URL`, `APP_UPDATE_SHA256`, `APP_UPDATE_SIZE_BYTES`, `APP_UPDATE_CHANGELOG`.

## Project layout

```
app/                 Android app (Compose UI, Hilt, navigation, notifications, widgets, update flow)
core/domain/         Pure Kotlin models, calculators, cycle tracking, LLM parsing, science formulas
core/data/           Room/SQLCipher, DataStore, Ktor/PocketBase, Health Connect, secret store
core/design/         Theme tokens, glass surfaces, scenes, icons, components
server/              PocketBase Docker, hooks, migrations, Caddy config, .env.example
scripts/             adb, install-run, UI dump, jank report, ai smoke, gate
docs/                PRD, ROADMAP, architecture, design, security, auth, deployment, PROGRESS
docs/releases/       Per-version changelog files (source for GitHub Release notes and OTA changelog)
.github/workflows/   CI validation and verified GitHub Release publishing
```

## Documentation map

- `docs/ROADMAP.md` — phases and checklist with honest status
- `docs/PROGRESS.md` — session log, decisions and verification evidence
- `docs/RELEASING.md` — release checklist and CI/OTA notes
- `docs/auth-google.md` — Google sign-in setup and SHA-1 troubleshooting
- `docs/backend-deploy.md` — Oracle VPS, Docker, Caddy and Cloudflare Tunnel
- `docs/security.md`, `docs/design.md`, `docs/architecture.md` — security, UI system and structure

## Project status

| Phase | Status | Notes |
|---|---|---|
| P0 Toolchain and skeleton | Done | Gradle 9.7, AGP 9.5.3, Kotlin 2.4.21, Hilt, Compose |
| P1 Design system and shell | Done | Themes, glass, scenes, companion, navigation, Settings, Design lab |
| P2 Data core, auth and sync | Done | Encrypted Room/SQLCipher, SecretStore, PocketBase auth/sync, production server |
| P3 Onboarding, profile, Today | Done | Companion welcome/auth, 5-step onboarding, profile editor/history, Today layout editor |
| P4 Move and steps | Done | Health Connect permissions/aggregates, sensor fallback, StepSyncWorker, Move/History calendar, reactive day rollover |
| P5 Rest and sleep | Mostly done | Sleep stages/manual log/timer/score/mood; dedicated sleep_session/mood_checkin sync collections still pending |
| P6 Train and gym | Mostly done | Timer, finish sheet, weekly plan editor, manual entry, muscle frequency; dedicated workouts sync collection pending |
| P7 Fuel core and AI | Mostly done | AI settings/model list/consent/test/repair retry, meal analysis, editable review; offline queue and dedicated collections pending |
| P8 Barcode, notifications, live pill | Mostly done | Barcode scanner, smart rules, live pill, actions, redesigned notification styles; 24-hour battery verification pending |
| P9 Balance, insights, delight | Mostly done | Balance/recap, insight rules, streaks/stickers/reactions; method sheets and dedicated celebration polish pending |
| P10 Hardening and release | In progress | OTA dialog/updater, permission center, CI/GitHub release mirroring, README; production keystore, accessibility, benchmarks, 24h battery, security checklist pending |
| P11 Optional | Partial | Local-only cycle tracking and AI meal photo recognition done; Glance widgets, adaptive TDEE, body map, supplements checklist, Filament pending |

## Troubleshooting

- **Google sign-in says cancelled:** signing SHA-1/package is not registered in Google Cloud or the APK was signed by a different key. See Google Sign-In section above.
- **CI build failed:** check Actions logs; the release publish step skips cleanly if `release-apk/equilux-vX.Y.Z.apk` is missing. Real failures are compile/lint/test or signer certificate verification errors. GitHub Actions cannot fetch the Oracle URL directly because Cloudflare challenges datacenter IPs, so the signed APK is staged in `release-apk/` for CI.
- **Steps show 0 after midnight:** fixed in 1.0.3; the day is now reactive at midnight and on app foreground. Health Connect must still have READ_STEPS granted.
- **OTA dialog does not appear:** ensure a newer `version_code` is in `/api/equilux/update`; if you chose Remind me later for that version, open Settings > Software update and tap Check for updates.
- **Camera/barcode or AI meal photo fails:** grant Camera and Photos in Settings > Privacy > Permissions.
