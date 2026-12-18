# Equilux

Move. Fuel. Rest. Balance in every day.

A native Android wellness app: steps from Health Connect, AI-assisted nutrition (bring your own OpenAI- or Anthropic-compatible endpoint), gym logging, sleep, a live status-bar pill, and smart low-battery notifications. Soft pastel design with optional frosted and liquid glass, layered animated 3D icons and a small companion. Sign in with Google so progress restores after a reinstall. Self-hosted sync on PocketBase.

The name: an equilux is the moment of equal light and dark. The app is about balance between energy in and out, movement and rest, day and night.

## What is in this pack

```
AGENTS.md                         Operating manual for the coding agent (always loaded)
docs/PRD.md                       Product requirements and acceptance criteria
docs/ROADMAP.md                   Phases P0 to P11 with gates (build solid, then add)
docs/architecture.md              Modules, layers, sync, background strategy
docs/design.md                    Pastel design system, glass, layered 3D, animated icons, screens
docs/security.md                  Threat model and security requirements
docs/data-model.md                Room entities and PocketBase collections
docs/integrations.md              Health Connect, AI, Open Food Facts, Live Updates, Credential Manager
docs/nutrition-science.md         Formulas, targets, insight rules
docs/sleep-and-habits.md          Sleep, mood, streaks, stickers, recap, Today cards
docs/live-and-smart-notifications.md  Live pill, smart notifications, battery strategy
docs/auth-google.md               Google sign-in and restore after reinstall
docs/ai-prompts.md                Prompts, schemas, validation
docs/backend-deploy.md            Oracle VPS, Docker, Caddy, backups, Google OAuth setup
docs/dev-environment.md           Linux host, adb, Command Code
docs/testing-performance.md       Tests, benchmarks, battery and frame budgets
docs/PROGRESS.md                  Agent memory between sessions
docs/reference/                   Inspiration screenshots (for you; agent uses design.md section 0)
app/AGENTS.md, server/AGENTS.md   Subdirectory rules
server/                           Dockerfile, compose, Caddyfile, .env.example, pb_hooks
scripts/                          adb, install, ui-dump, jank-report, grant-perms, gate
```

## Start here

1. Read docs/dev-environment.md and prepare the Linux host (JDK 17, Android SDK, adb, Command Code with your DeepSeek key).
2. Pair the phone: `scripts/adb-wireless.sh pair <ip:port> <code>` then `scripts/adb-wireless.sh connect <ip:port>`.
3. `git init`, commit the pack, start Command Code in this folder and paste the kickoff prompt.

Kickoff prompt:

```
Read AGENTS.md, then docs/PROGRESS.md and docs/ROADMAP.md. Start Phase P0.
Follow the session protocol and the phase rules. Show me a short plan, then execute.
Stop at the P0 gate and tell me exactly what to check on the phone.
```

Continue prompt:

```
Read docs/PROGRESS.md and continue the current phase from "Next 3 actions".
```

Gate prompt (after you reviewed a phase):

```
Gate passed for <Px>. Notes: <your feedback>. Fix the notes first, then start the next phase.
```

## Decisions already made

- Native Kotlin and Compose for Health Connect, Live Updates, glass shaders and 120 Hz smoothness.
- Phases with hard gates so the base stays solid. Sync is proven on the first data type in Phase 2, then every feature adds its own sync.
- Offline-first. The phone database is the source of truth. PocketBase syncs, and Google sign-in restores it after a reinstall.
- AI calls go from the phone straight to your provider. The server never sees your key.
- No emoji. Icons only, animated where it helps.
- Pastel surfaces with deeper accents for contrast. Cute elements are optional and can be switched to Calm mode.
- 18+ only, sideloaded first. Fat, muscle and sleep scores are estimates and labeled that way.

## Build and install

```bash
./gradlew :app:assembleRelease --console=plain
adb install -r app/build/outputs/apk/release/app-release.apk
```

Requirements: JDK 17, Android SDK platform 37.2 (compileSdk 37), Android build-tools 36.0.0. Set `sdk.dir` in a gitignored `local.properties` or `ANDROID_HOME`.

## GitHub and Releases

See [docs/RELEASING.md](docs/RELEASING.md) for pushing the repo, building signed APKs, and publishing APKs to GitHub Releases (web UI, `gh release create`, or automatic `v*` tag workflow in `.github/workflows/android-release.yml`). Never commit `.env`, `keystore.properties`, `*.jks`, `local.properties`, or `server/.env`; they are already gitignored.

## AI provider setup (free Gemini, OpenAI, Anthropic-compatible)

Settings → AI provider:
- Gemini (free): base URL `https://generativelanguage.googleapis.com/v1beta/openai`, model `gemini-2.5-flash`, API key from `aistudio.google.com/apikey`.
- OpenAI: `https://api.openai.com/v1`, model e.g. `gpt-4o-mini`.
- Anthropic: `https://api.anthropic.com`, model e.g. `claude-3-5-haiku-latest`.
- Any OpenAI-compatible endpoint (DeepSeek, OpenRouter, local server): choose OpenAI-compatible and set its base URL and model.

API keys are stored only in the Keystore-backed SecretStore and are never exported in backups.

## Project status

| Phase | Status | Notes |
|---|---|---|
| P0 Toolchain and skeleton | Done | Gradle 9.7, AGP 9.5.3, Kotlin 2.4.21, Hilt, Compose |
| P1 Design system and shell | Done | Themes, glass, scenes, companion, navigation, Settings, Design lab |
| P2 Data core, auth and sync | Done | Encrypted Room/SQLCipher, SecretStore, PocketBase auth/sync, production server |
| P3 Onboarding, profile, Today | Done | Companion welcome/auth, 5-step onboarding, profile editor/history, Today layout editor, real data |
| P4 Move and steps | Done | Health Connect steps/sleep/workouts/distance/calories/heart/weight/body fat permissions, sensor fallback, StepSyncWorker, Move/History calendar, Settings permission center |
| P5 Rest and sleep | Mostly done | READ_SLEEP/stages, manual log, sleep timer, score/consistency, mood card; dedicated sync collections remain |
| P6 Train and gym | Mostly done | Workouts, timer, finish sheet, weekly plan editor (weekday/name/muscles/rest), manual workout entry, 7-day muscle frequency, calendar markers, balance gym burn; dedicated workouts collection sync remains |
| P7 Fuel core and AI | Mostly done | Real Fuel/water, Gemini/OpenAI/Anthropic-compatible settings, Keystore key, vision/text meal analysis with editable quantities, usual foods; offline queue/model list remain |
| P8 Barcode, notifications, live pill | Mostly done | CameraX barcode scanner, smart rules, live pill with progress style/actions, Today actions; Tier A edge cases and 24h battery verification remain |
| P9 Balance, insights, delight | Mostly done | Balance/recap screen, estimates, streaks/stickers/reactions, insight rules; method sheets and dedicated celebrations remain |
| P10 Hardening and release | In progress | README/user guide, release workflow/docs, in-app OTA prompt + Settings update card (v1.0.1 manifest live), Settings > Privacy > Permissions center; production keystore secrets, accessibility/TalkBack, macrobenchmarks, 24h battery and release security checklist remain |

Task list: #10 pill reminders, #18 in-app update prompt, #22 lock-screen subtle live pill, plus dedicated per-collection sync migrations, workout plan editor, LLM offline queue/model fetch/repair retry, and P10 manual device checks.

## P11 widgets
Resizable home-screen widget (Equilux daily): long-press home screen, Widgets, Equilux, drag and resize. It adapts between compact (steps + calories), medium (water + sleep) and large (active workout row) layouts and updates from real data.

## Scenes, companions and animated icons

- Companion (Bakhri/Bakhra) appears on Welcome, Onboarding, Today header and Settings preview, with distinct slow animations for all 8 styles.
- Layer scenes animate real empty states: FlameScene in Fuel empty meals, MoonStarsScene in Sleep empty state, Equilux mark and water/dumbbell scenes in onboarding and Design lab.
- Mood check-in uses animated drawn face icons; Design lab remains the catalog for all scenes, triggers and animated icons.

## P11 widgets

The resizable Equilux daily widget uses small/medium/large layouts with themed accent colors, rounded cards, metric icons and progress bars. Long-press home screen -> Widgets -> Equilux.

## Pill reminders and OTA updates
- Settings -> Pill reminders: add pill name and time; scheduled alarm + notification with Mark taken; reschedules after reboot.
- OTA: the app checks `/api/equilux/update` on launch and in Settings -> Software update. The manifest JSON fields are `version_code`, `version_name`, `apk_url` (https), `sha256`, `size_bytes`, `changelog`; configure the server env variables APP_UPDATE_VERSION_CODE, APP_UPDATE_VERSION_NAME, APP_UPDATE_APK_URL, APP_UPDATE_SHA256, APP_UPDATE_SIZE_BYTES, APP_UPDATE_CHANGELOG (pipe-separated). Download verifies size and SHA-256 before opening the system installer. "Remind me later" remembers the version; the Settings card still lets you check and install.
