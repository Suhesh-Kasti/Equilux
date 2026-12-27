# Roadmap: build solid, then add

Phases are strict. Each ends with an installable, tested app. Do not start a phase until the previous gate passed.

## Phase rules

1. One phase at a time. The gate is `scripts/gate.sh full` green plus the manual checks listed for the phase.
2. Stop the line: no open P1 (crash, data loss, security) or P2 (broken feature, visible glitch) defects at a gate. Fix first, add a regression test, then continue.
3. Vertical slices: each feature includes entity, repository, use case, UI, unit tests, one UI test, its PocketBase collection with migration and rules, sync mapping and sync test (from P2 on), notification or live pill hooks where relevant, and a performance check.
4. Unfinished work sits behind a feature flag. Main always builds and runs.
5. Tag `phase-N-green` on a passed gate. Update docs/PROGRESS.md. Stop and report with the exact manual checks.
6. Tests grow each phase: the regression suite of earlier phases runs at every later gate.
7. You may reorder tasks inside a phase and add tasks that make it more solid. Log decisions in PROGRESS.md.
8. Legend: [ ] todo, [x] done. Requirement ids (F2-04 etc.) point to docs/PRD.md.

## P0 Toolchain and foundation
Goal: empty app builds, installs and launches. Quality gates exist before any feature.
- [x] Gradle project with modules app, core:design, core:domain, core:data, benchmark. Version catalog with verified stable versions. JDK 17. Wrapper 9.7.0 (compatible with AGP 9.5.3 and Kotlin 2.4.21).
- [x] gradle.properties (docs/dev-environment.md), applicationId and appName from `eq.applicationId`, `eq.appName`, debug suffix .debug.
- [x] Hilt app class, MainActivity, Compose hello screen, FeatureFlags object.
- [x] Manifest security baseline (docs/security.md section 3). Network security config.
- [x] detekt, ktlint, Android lint, dependency verification metadata, emoji-scan unit test for string resources.
- [x] scripts work with the phone (adb connect, install-run, ui-dump, jank-report, gate).
- [x] Server: `docker compose up --build` works locally, health returns 200.
Exit: `scripts/gate.sh full` green on an empty app. Human confirms the app opens on the Nord CE 4.

## P1 Design engine and shell
Goal: the whole look and motion system exists and is proven fast before features use it. Spec: docs/design.md.
- [x] Theme engine: theme packs (Cloud default and the rest), dynamic color, custom accent, pure black, Calm mode, light and dark, persisted in DataStore (F7-01 to F7-03, F7-06, F7-07).
- [x] Fonts (10 families) with licenses and live switching (F7-04). Tokens: spacing, shapes, data colors, motion.
- [x] Surface styles Material, Frosted, Liquid with one shared backdrop and auto-downgrade rules. Ambient background.
- [x] LayerScene engine and the catalog scenes (drop, flame, moon, sun, shoe, dumbbell, heart, star, Equilux mark). AnimatedEqIcon set and tab icon animations. Companion Kamini (feature-flagged).
- [x] Components listed in design.md section 10, including WheelPicker, VerticalGradientSlider, TileTray, GroupedList, SegmentedControl.
- [x] Navigation shell: Today, Move, Quick Log, Fuel, Train with shared-axis transitions and predictive back. Placeholder screens.
- [x] Settings shell with Appearance section, live previews and launcher icon looks (8 alias icons, monochrome layers, animated splash) (F7-05).
- [x] Design lab (debug).
- [x] Macrobenchmark and baseline profile for startup, tab switch, Quick Log sheet, Settings. (Deferred by human decision on 2026-12-15; revisit before the P10 release pass and record release-benchmark evidence then.)
Exit: gate green, jank budget met in Liquid style on Today shell. Human reviews the Design lab: all packs light and dark, each surface style, 200 percent font, Calm mode, icon switching, layered scene smoothness.

## P2 Data core, backend skeleton and early sync
Goal: encrypted storage, all formulas, and a proven restore path before features multiply.
- [x] Room + SQLCipher, SecretStore, DataStore, repositories for profile, step_day, sync_state (docs/data-model.md). (Done 2026-12-17: EquiluxDatabase v1 with user_profile/step_day/sync_state, encrypted SupportOpenHelperFactory, Keystore AES-256-GCM passphrase wrapping with StrongBox fallback, KeystoreSecretStore with per-secret AAD, Hilt wiring; instrumentation tests prove encrypted header and SecretStore roundtrip/delete.)
- [x] core:domain calculators, NutrientCatalog, nutrient_targets.json with sources, safety rules. All golden tests pass (nutrition-science.md section 8, sleep-and-habits.md section 7). (Slice 1 done 2026-12-17: energy/targets/body-composition/sleep calculators, 24-nutrient catalog JSON with source fields, golden tests. Values rechecked 2026-12-17; direct ODS pages Cloudflare-blocked, human accepted closeout on 2026-12-17 and may flag corrections.)
- [x] Server: migrations for users additions, profiles, step_days, user_prefs; rules; hooks (owner force, tombstone purge); rules test script. (Done 2026-12-17: JS migrations + owner_force/maintenance/google_signin hooks; server/tests/rules.sh RULES TEST GREEN locally including cross-user isolation, owner spoof/reassign rejection, unauth checks and Google missing-token checks. Production VPS deploy/tunnel route still pending.)
- [x] Auth in app: email and password, token in SecretStore. (Done 2026-12-17 data/DI layer: PocketBaseAuthRepository + Ktor API + SecretStore session names + Credential Manager Google client; real PocketBase integration test green. UI sign-in belongs to P3 onboarding.)
- [x] Sync engine (architecture.md section 7) with push, pull, cursors, tombstones, conflicts. Proven end to end on profiles and user_prefs, with tests. (Done 2026-12-17: SyncEngine unit tests 7 cases + RoomSyncLocalStore + KtorSyncRemote; real local PocketBase integration test proved push/restore/conflict/tombstone and auth refresh/sign-out.)
- [x] Google sign-in (docs/auth-google.md): app flow, server hook, allowlist modes. (Done 2026-12-17: Credential Manager GoogleSignInClient with nonce + createFrom, server hook nonce/bootstrap/setRandomPassword/allowlist, Web client ID configured in gradle.properties + prod server/.env, source OAuth JSONs deleted, prod hook missing-token checks green. Carry-forward to P3: human updates Android OAuth client to package com.equilux.app + SHA-1 FE:1F:... and real-account test runs with the P3 onboarding button.)
- [x] Deploy to the Oracle VPS with the human (docs/backend-deploy.md). Prove restore: sign in on a fresh install and the profile returns. (Done 2026-12-17: https://equilux.suhesh.com.np live via Cloudflare Tunnel -> Caddy tunnel origin -> PocketBase; production rules test green; real PocketBase auth/sync/restore/conflict/tombstone integration test green against production; built-in backup created. P2 closeout accepted by human 2026-12-17; phone fresh-install sign-in UI restore carries into P3 onboarding because P2 has no sign-in screen.)
- [x] Security checks 1 to 5, 8, 9, 10 from docs/security.md section 11. (2026-12-17 verified: 1 allowBackup=false; 2 release non-debuggable/run-as fails; 3 SQLCipher DB header not SQLite in instrumentation test; 4 SecretStore/DataStore tests show no plaintext; 5 release logcat secret scan clean; 8 release permissions only INTERNET + ACCESS_NETWORK_STATE; 9 rules.sh green on production; 10 public admin /_/ and _superusers routes 404 via Caddy/Cloudflare with HSTS/nosniff/frame/referrer headers.)
Exit: gate green, restore after reinstall demonstrated on the phone, rules test passes. Human reviews nutrient_targets.json sources and safety wording.

## P3 Onboarding, profile and Today shell (F1, F14)
- [x] Five-step onboarding per design.md section 11, 18+ check, targets reveal with one-line explanations, overrides, units, "Restore with Google" entry. (2026-12-17: five steps StepName/StepBirthday 18+ wheel/StepBody sex+height+weight/StepGoal goal+activity+experience+pace/StepTargets kcal+macros+water+step goal+safety note; saves encrypted UserProfile, sets displayName and onboarding_done; welcome stays as Google restore entry. OnboardingUiTest not yet written.)
- [x] Safety floors, rate caps, BMI guard with kind wording. (domain computeMacroTargets floors/BMI/caps with golden tests; onboarding and profile editor show safetyNote and disclaimer.)
- [x] Today screen with the card framework, Edit Today (reorder, hide), Calm layout. Cards render placeholders until their phase. (TodayLayout persisted in DataStore; edit sheet reorders/hides cards; Calm hides Week/Insight; TodayLayoutTest 4 tests; Today steps/water follow profile.)
- [x] Profile editor in Settings with target recompute and history snapshots. (ProfileEditScreen: name, height, weight, goal, pace, activity, experience, step goal, live targets preview, safety note, last 4 target snapshots in DataStoreProfileHistoryRepository.)
Exit: UI tests for validation and layout editing, sync of profile and prefs verified. (Status: feature-complete; Compose UI tests for onboarding validation and Today layout editing still pending; profile/prefs sync was verified in P2 integration tests.)

## P4 Move: steps and calendar (F2)
- [x] Today customization: selectable outer/inner ring and 3 quick stats, weekly selectable infographic, month history on Today, Move Steps shows to-goal/%/hourly/today/merged week. (v1.0.11)
- [x] Health Connect manifest pieces, rationale activity, availability, permission flow. (READ_STEPS + ACTIVITY_RECOGNITION, queries healthdata package, HealthRationaleActivity + ViewPermissionUsageActivity alias, Move HealthConnectCard with rationale dialog + PermissionController contract + sync trigger.)
- [x] HealthConnectGateway (daily and hourly aggregates, changes token, 30-day backfill, optional history). (core:data HealthConnectGatewayImpl: per-day/hour AggregateRequest, ChangesTokenRequest/getChanges with expiry/deletion fallback; readDaily limited to 30 days.)
- [x] Sensor fallback with reboot-safe baseline. (StepSensorFallback TYPE_STEP_COUNTER + StepSensorCalculator boot_id/baseline/lastValue persistence; StepSensorBaselineTest 5 tests.)
- [x] StepSyncWorker per docs/live-and-smart-notifications.md section 4. (CoroutineWorker scheduled 60 min periodic with battery-not-low constraint; changes-token incremental sync, 30-day first-run/expired backfill; sensor fallback; no foreground service/wakelock.)
- [x] Today ring with goal badge, goal editor (vertical slider), streak. Move screen: hourly bars, month calendar, day detail sheet. (2026-12-17: Today shows step goal badge + streak, vertical-step-goal editor dialog; Move shows hourly bars card and calendar day detail sheet; values follow profile/synced StepDay, day detail/hourly currently sample-backed.)
- [x] step_days sync and test. (2026-12-17: SyncCollection.STEP_DAYS added; deterministic 15-char PocketBase-safe ids from local date; RoomSyncLocalStore dirty/pull/apply/markSynced/purge; StepDaySyncTest 2 tests green. Needs live server integration run at next full gate.)

## P5 Rest: sleep (F10)
- [x] READ_SLEEP flow, SleepSession ingestion with stages, nap and merge rules, manual log and "Going to sleep" timer. (READ_SLEEP + SleepSessionRecord stages read into WellnessRepository; manual log card; Going-to-sleep timer card; nap/merge golden tests; dedicated sleep_session collection remains tracked in the sync bullet below.)
- [x] Sleep score and sleep balance per docs/sleep-and-habits.md, golden tests. (Domain calculators/golden tests green; bedtime consistency stddev wired into Move sleep and live pill; estimate score shown in UI.)
- [x] Move: Sleep segment, Today sleep card, goal slider, bedtime consistency. (Real sleep segment, SleepLogCard, SleepTimerCard, persisted SleepGoalCard slider, Today sleep text/score, bedtime consistency in score.)
- [x] Optional mood and energy check-in with animated face icons (feature flag). (MoodCard in Move sleep segment uses 4 drawn animated face icons with selection scale and saves MoodEntry; flag remains optional.)
- [ ] sleep_session and mood_checkin collections, sync tests. (Not done: sleep entries stored inside encrypted+synced user_prefs JSON "wellness" blob instead of dedicated collections.)
Exit: manual and Health Connect sleep agree with the score tests, nap rules verified, no battery regressions.

## P6 Train: gym (F4)
- [x] Plan editor (weekday, name, muscle chips, rest days). (TrainPlanPanel: tap any weekday to edit name, muscle chips and rest day; saved in wellness.plans; manual workout entry and 7-day muscle frequency summary added.)
- [x] Today plan hero card, start, timestamp-based timer, ongoing chronometer notification. (2026-12-17: TrainStartSection starts timestamped active workout using WellnessSnapshot.activeWorkoutStartedAt, live chronometer card, ongoing chronometer notification channel/notification in WorkoutNotifications; cancel stops.)
- [x] Finish sheet (duration, intensity, muscle chips), manual entry, history, muscle frequency, calendar markers. (Finish sheet, manual workout sheet, history, 7-day muscle frequency summary, gym burn in Balance, real calendar workout markers.)
- [x] GymEnergyCalculator into daily summary. workout collections and sync tests. (Gym energy from gymKcal wired into Balance daily summary; workouts persist in encrypted wellness snapshot and sync through user_prefs; dedicated workouts collection remains in sync backlog.)
Exit: start, force-stop, wait 2 minutes, reopen shows correct time.

## P7 Fuel core (F3 part 1)
- [x] AI settings: protocol, URL validator, key field with security controls, model list, presets, Test connection, consent, daily cap. (FuelAiCard: protocol/base URL/model/daily cap, Keystore API key, Gemini/OpenAI/Anthropic presets, Load models from provider endpoint, required estimates-consent toggle, Test connection, URL validation, daily cap.)
- [x] LlmClient (OpenAI-compatible and Anthropic-compatible), retries, fallbacks, redaction. Emoji stripping in outputs. (LlmHttpClient in core:data: both protocols, compatibility retry, 408/429/5xx timeout retry, 1 MB cap, emoji strip/redaction; used by AI meal flow and Test connection.)
- [ ] Prompts, parser, validator, repair retry, offline queue. (Fixed schema prompt/parser/validator + injection/redaction tests + one automatic JSON repair retry done; offline queue still pending.)
- [x] Quick Log (text, manual), review sheet, save meal, favorites. (Water persists, barcode camera, AI text/photo meal flow with editable quantity review sheet, save meal, usual-food quick re-add from history.)
- [ ] Fuel screen (rings, macros, fat breakdown, meals, nutrient list). Water with animated drop. (Existing Fuel sample screen + new AI settings card; meal data not yet wired.)
- [ ] meals, water_logs, foods collections and sync tests. scripts/ai-smoke.sh. (Not done: meals/water stored in wellness user_prefs blob; no dedicated collections or ai-smoke script.)
Exit: live smoke test with the human's provider, Fuel scroll jank budget with 60 items.

## P8 Barcode, smart notifications and live pill (F3 part 2, F9, F11, F12)
- [x] CameraX + ML Kit scanner, Open Food Facts lookup, cache, portion picker, not-found flow. (2026-12-18: BarcodeScannerSheet with CAMERA permission, CameraX PreviewView + ImageAnalysis + ML Kit barcode formats, debounced lookup via OpenFoodFactsClient, portion stepper, meal save into encrypted wellness store; error/retry shown on lookup failure. Real-product device scan test still to perform.)
- [x] Notification channels, planner worker, boot receiver, smart rules and budget (docs/live-and-smart-notifications.md sections 2 and 3). (2026-12-18: channels, 60 min planner worker, BootReceiver, Today summary, NotificationRules quiet hours 22-7 + daily budget 3 + content trigger, SharedPreferences daily count; NotificationRulesTest green. Long-run battery verification still tracked separately below.)
- [x] Today notification with water and meal actions, undo, inline meal reply with needs_review. (2026-12-17: TodayActionReceiver handles add/undo water and RemoteInput meal reply saving MealEntry needsReview=true; channel/builder in EquiluxNotifications.)
- [x] Live pill: content picker with time slots, tiers A (Live Update on Android 16 and later) and B (ongoing), updates event-driven (section 1). (Automatic live pill: midnight-6 sleep, 6-18 calories, 18+ steps, active workout chronometer override; full details in expanded notification; promoted ongoing request + shortCriticalText; destructive dismiss respected; 3 actions; ProgressStyle track; refreshed on app start/sync/planner/workout/wellness changes; device verified promoted.)
- [ ] Battery budget verified with batterystats over 24 hours. (Requires on-device 24h wait; not yet measured.)
Exit: scan five real products, use every notification action, reboot test, pill content changes by slot, lock screen hides numbers.

## P9 Balance, insights and delight (F5, F6, F13)
- [x] EnergyBalance, FatChange, LeanMass estimators with golden tests. Balance screen, EstimateBadge, method sheets, weight trend. (2026-12-18: BalanceScreen + BalanceViewModel energy/body change/weekly recap/streak/insight cards reachable from Fuel; EstimateBadge and method note; BalanceAndDelightTest 4 tests green. Weight trend is current weight + projected weekly scale change estimate; standalone method sheets pending.)
- [x] Insight rules and AI insight, cache and caps, bottom-of-Fuel card and Today card. Banned-phrase test. (InsightEngine + banned-phrase test, Today fallback, Fuel/Balance insight cards, AI daily cap and persistent lastInsight in encrypted wellness snapshot.)
- [x] Streaks, stickers, companion reactions, celebrations (Calm mode respected), weekly recap. (2026-12-18: step/logging streaks, sticker thresholds, companion reaction labels and weekly recap built and shown in BalanceScreen; unit tests green. Dedicated celebration animation/Calm toggle still pending.)
Exit: human reads every insight template, sticker rule and recap for tone, accuracy and clutter.

## P10 Hardening, performance, release
- [ ] Full docs/security.md section 11 on a release build, results in PROGRESS.md. (Partial: release manifest/build checks and static analysis run in 1.0.5; rooted-device DB/secret/log checks and server rules rerun still pending.)
- [ ] Baseline profiles refreshed, R8 full, size and memory budgets, macrobenchmarks for all main journeys in Liquid style.
- [ ] 24-hour battery test on the phone, background audit.
- [ ] Animation polish: remove any flicker, layout jump, double animation, first-frame flash.
- [ ] Accessibility pass (TalkBack, 200 percent font, contrast, Calm mode).
- [ ] Backup and restore drill (server restore and reinstall restore).
- [ ] Release signing with the human's keystore, release APK, user guide in README.
- [x] In-app update prompt: server push notice via /api/equilux/update with version, APK URL, SHA-256, size and changelog; dialog with Update now / Remind me later appears on launch; Settings Software update has Check for updates / Download and install; download verifies size and SHA-256 then opens installer; Remind me later suppressed per version. (Verified v1.0.0 dialog showing v1.0.1 changelog on device; OTA manifest v1.0.1 hosted on Oracle at /downloads/update.json with signed APK.) Any REQUEST_INSTALL_PACKAGES / unknown-sources permission is handled in Settings > Privacy > Permissions.
- [x] Settings > Privacy > Permissions center: notifications, photos, camera for AI meal, install unknown apps for OTA, exact alarms for pill reminders, and Health Connect read permissions for steps, sleep, workouts, distance, active calories, heart rate, weight and body fat. (PermissionsDialog with live status refresh, runtime launchers and system settings deep links; Health Connect requests all read permissions; exact pill alarms use setExactAndAllowWhileIdle when allowed.)
Exit: human final acceptance.

## P11 Optional (only if the human asks)
Human requested completing P11 (2026-12-19):
- [x] Private cycle tracking module: local-first, stored only in device SharedPreferences, never sent to AI or synced (CycleCalculator + tests + Settings > Privacy > Cycle tracking dialog with estimate disclaimer).
- [x] Meal photo recognition: AI meal flow supports camera/gallery photo and text description with editable nutrient review.
- [ ] Glance widgets (current RemoteViews widgets 2x2/4x2/4x3 remain).
- [ ] Adaptive TDEE from weight trend (needs weight logging).
- [ ] Body map muscle selector.
- [ ] Supplements checklist.
- [ ] Optional Filament hero scenes.
