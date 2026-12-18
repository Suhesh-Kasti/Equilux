# Product requirements: Equilux

Move. Fuel. Rest.

## 1. Vision

One calm, beautiful app that answers three daily questions: How much did I move? What did I eat? Did I train? Then it connects them into a single energy balance so the user sees what their habits are doing to fat and muscle.

Primary user: one adult (18+) who wants accurate, low-friction tracking and owns their data (self-hosted backend, own AI key).

## 2. Scope

In v1: steps, nutrition (the key feature), gym logging, sleep, energy balance and body estimates, AI insight of the day, a user-chosen live status-bar pill, smart low-battery notifications, deep personalization with a pastel theme and optional delight, Google sign-in with restore after reinstall, secure sync and backup. Built in strict phases (docs/ROADMAP.md).
Out of v1 (Parking lot, see section 9): social features, meal photos, wearables beyond Health Connect, iOS, in-app purchases, Play Store release.

Requirement IDs (F3-04 etc.) are referenced by docs/ROADMAP.md. Each requirement is testable.

## 3. Features

### F1 Onboarding and profile
- F1-01 Collect: sex (male, female, prefer not to say), date of birth (must be 18+), height, weight, activity level, goal (lose, maintain, gain), target weight, weekly rate, training experience.
- F1-02 Show computed targets (calories, macros, water, step goal suggestion) with a one-line explanation per number. User can override each target.
- F1-03 Safety: calorie floor and rate cap from docs/nutrition-science.md section 7 are enforced with a plain explanation. Never show a number below the floor as a target.
- F1-04 Units: metric default, imperial display toggle. Storage is always metric.
- F1-05 Profile editable anytime. Changing weight, height or sex recomputes targets from that date forward (history keeps old targets).

### F2 Steps
- F2-01 Read steps, distance and active calories from Health Connect with a clear permission rationale screen.
- F2-02 User sets a daily step goal (1,000 to 50,000). Default suggested from activity level.
- F2-03 Today view: progress ring, steps, distance, kcal from steps, streak.
- F2-04 Calendar view: month grid. Each day shows goal progress (ring or intensity). Tap opens day detail: steps by hour, distance, kcal, gym session chips, nutrition summary.
- F2-05 History backfill: 30 days by default, up to the Health Connect history limit when the history permission is granted.
- F2-06 Fallback: if Health Connect has no step source, offer the phone step sensor counter (permission: activity recognition). Source is shown in the UI.
- F2-07 Data is stored locally first and synced to the server (F8).
- AC: kill the app, add steps in the data source, reopen: totals match within 1 percent. Day boundaries follow the phone time zone.

### F3 Nutrition (key feature)
- F3-01 AI setup in Settings: protocol (OpenAI-compatible or Anthropic-compatible), base URL, API key, model. Model list fetched from the provider when supported, free-text otherwise. Presets: OpenAI, Anthropic, Google Gemini (OpenAI-compatible endpoint), DeepSeek, OpenRouter, Custom. "Test connection" button.
- F3-02 Consent screen before the first AI call states exactly what is sent (meal text, optional age, sex, weight for portion context) and what is not (name, email, location).
- F3-03 Log by natural language: "2 rotis with dal and a glass of milk". The app returns itemized nutrition. A review sheet lets the user edit names, amounts and nutrients before saving.
- F3-04 Log by barcode: scan, look up Open Food Facts, pick portion, save. If not found, offer AI estimate from the product name or manual entry.
- F3-05 Manual log and favorites: user can save custom foods and re-log in two taps.
- F3-06 Track per day: calories, protein, carbs, fat split into saturated, monounsaturated, polyunsaturated, trans, plus fiber, sugar, added sugar, sodium, cholesterol, vitamins and minerals listed in docs/nutrition-science.md section 6.
- F3-07 Targets adapt to sex, age, height, weight, goal and activity (docs/nutrition-science.md). Progress shown as bars with "low", "on track", "high" states, never red-shaming.
- F3-08 Water: quick add (250, 500 ml, custom), daily goal, animated glass.
- F3-09 Notification logging (F9): water quick actions and an inline text reply to log a meal.
- F3-10 AI insight of the day (F6) near the bottom of the Fuel screen.
- F3-11 Everything works offline except AI parsing and barcode lookup. Offline parse requests queue and run when online.
- AC: 20 sample meal sentences produce valid JSON that passes validation (docs/ai-prompts.md) with at least 90 percent accepted on the first try using a mid-tier model.

### F4 Gym
- F4-01 Weekly plan editor: for each weekday choose a name and muscle groups (example: Sunday legs and chest, Monday biceps and triceps) or rest day.
- F4-02 Today card shows the planned workout. Start button starts a timer based on a stored start timestamp (survives app death and reboot).
- F4-03 Finish sheet: confirm duration, choose intensity (light, moderate, hard), tick the muscle groups actually trained (prefilled from the plan, editable), optional note.
- F4-04 Manual session entry for past workouts.
- F4-05 History: list and calendar markers. Weekly muscle frequency view (sessions per muscle group over 7 and 28 days).
- F4-06 Ongoing notification with chronometer while a workout runs.
- AC: start, force-stop the app, wait 2 minutes, reopen: timer shows the correct elapsed time.

### F5 Energy balance and body estimates
- F5-01 Daily balance = intake minus estimated burn (docs/nutrition-science.md section 4).
- F5-02 Estimated fat change and estimated lean mass change per day, week and month, using the documented models only.
- F5-03 Every estimate carries an "Estimate" label and a tap-to-learn sheet that explains the method and its limits.
- F5-04 Weigh-ins (weight, optional waist and body fat) are ground truth. Show trend line (exponential moving average) next to modeled change.
- AC: golden test cases in docs/nutrition-science.md section 8 pass exactly.

### F6 AI insights
- F6-01 One insight per day, generated from the last 7 days of summaries. Cached per day. Regenerate button limited to 3 per day.
- F6-02 Without AI configured or offline, a rule-based insight is shown (docs/nutrition-science.md section 9).
- F6-03 Tone: factual, hedged, kind, one action. No diagnosis, no shame, no fear. Disclaimer link.
- AC: insights never state that one food or macro "causes" a disease. Use "is linked with" and frame by dose and pattern.

### F7 Personalization
- F7-01 Theme: system, light, dark, pure black (AMOLED).
- F7-02 Color: pastel theme packs (Cloud default, Peach, Mint, Butter, Sky, Rose, Midnight, Mono), Material You dynamic, custom accent picker. Pastel fills with deep accents for contrast (docs/design.md section 2).
- F7-03 Surface style: Material (default), Frosted glass, Liquid glass. Live preview in Settings.
- F7-04 Font family: 10 bundled options with live preview.
- F7-05 Launcher icon: at least 8 looks (layered adaptive icons with a monochrome layer), switchable from Settings without reinstall.
- F7-08 Layered 3D scenes and animated icons (each layer animates independently), Calm mode to switch delight off. No emoji anywhere; icons only.
- F7-06 Motion: Full, Reduced. Respect system animation scale.
- F7-07 Settings apply instantly with no restart and persist.

### F8 Account, sync and data control
- F8-01 Sign in to the user's PocketBase server with Google (primary) or email and password. Signup is closed by default (modes: closed, allowlist, open). See F15.
- F8-02 Offline-first: the app is fully usable signed out. Sync is optional.
- F8-03 Sync runs on app open, on data change (debounced) and periodically (WorkManager, 15 minutes). Manual "Sync now" with status.
- F8-04 Conflict rule: last writer wins per record by client timestamp. Deletes are soft and propagate.
- F8-05 Export all data as JSON and CSV. Delete account removes server data and local data after confirmation.
- F8-06 The AI API key is never synced and never leaves the device except to the configured AI endpoint.
- F8-07 Optional app lock with biometrics or device credential.

### F9 Notifications
- F9-01 Channels: Water, Meals, Movement, Workout, Summary. Each can be disabled.
- F9-02 Water reminders on an interval inside a daily window. Actions: plus 250 ml, plus 500 ml.
- F9-03 Meal reminders at chosen times. Actions: Log meal (opens quick log), inline reply "What did you eat?" which parses with AI and saves as "needs review".
- F9-04 Evening summary (steps, calories, water) at a chosen time.
- F9-05 Reminders survive reboot and are not exact-alarm dependent. Lock screen content is hidden by default.
- F9-06 Server-originated messages (weekly report) arrive via sync and are shown as local notifications.

### F10 Sleep
- F10-01 Read sleep from Health Connect (with stages when available), manual log, and a "Going to sleep" timer.
- F10-02 Sleep goal (slider), estimated score, sleep balance, 7-day view. Labeled "Estimated".
- F10-03 Sleep lives under Move (Steps | Sleep) and as a Today card. Optional wind-down reminder.
- F10-04 Optional mood and energy check-in with drawn, animated face icons (never emoji).
- AC: golden tests in docs/sleep-and-habits.md section 7 pass.

### F11 Live pill
- F11-01 The user chooses what the status-bar pill shows: one metric all day, or different metrics by time-of-day slots (for example sleep hours in the morning, steps by day, water in the evening). Slots and metrics are editable.
- F11-02 Tier A: requests promotion as a promoted live notification on Android 16 and later (the system decides; it may stay a standard ongoing notification). Tier B: quiet ongoing notification on older Android. Settings states plainly which tier is active on this phone.
- F11-03 Updates are event-driven and throttled. No foreground service.
- F11-04 A live preview card in Settings shows what the pill shows right now.

### F12 Smart notifications
- F12-01 Local rule engine (water pace, step nudge, meal, workout, wind-down, recap) with daily budget, quiet hours, Do Not Disturb awareness and adaptive frequency (docs/live-and-smart-notifications.md).
- F12-02 One clean Today notification with steps, water and calories and actions: add 250 ml, add 500 ml, Log meal, plus Undo.
- F12-03 Inline meal reply. Lock screen hides numbers by default.
- AC: typical battery use under 1 percent per day over a 24-hour measurement.

### F13 Delight (optional)
- F13-01 Layered animated icons and scenes on key moments. Companion with three styles that reacts and never scolds.
- F13-02 Streaks with a grace day, collectible stickers, weekly recap. Nothing rewards eating less.
- F13-03 Calm mode turns off companion, celebrations, ambient motion and scenes in one switch.

### F14 Today customization and quick start
- F14-01 Today shows at most 5 cards by default. The user can reorder and hide cards.
- F14-02 Onboarding is 5 short steps with smart defaults. Advanced settings sit under More.

### F15 Google account and restore
- F15-01 Continue with Google on the welcome screen. The server verifies the Google ID token and returns a PocketBase session.
- F15-02 On a new install, "Restore with Google" pulls all data. The app reminds the user to re-add the AI key (keys never sync).
- F15-03 Email and password remains as a fallback. Sign out keeps local data. Delete account removes server and local data.
- F15-04 Server signup modes: closed (default), allowlist of emails, open.

## 4. Non-functional requirements

| Area | Requirement |
|---|---|
| Startup | Cold start to first frame of Today under 800 ms on OnePlus Nord CE 4 (release build with baseline profile) |
| Smoothness | Under 1 percent janky frames in scroll and navigation benchmarks. Zero visible glitches or artifacts |
| Battery | No foreground services. Background work under 1 percent per day typical |
| Size | Release APK under 40 MB (fonts and ML Kit bundled) |
| Offline | All logging except AI parse and barcode lookup works offline |
| Privacy | No analytics, no ads, no third-party trackers |
| Accessibility | TalkBack labels, 48 dp touch targets, AA contrast, 200 percent font scale OK |
| Security | docs/security.md fully satisfied before the P10 gate |

## 5. Assumptions (made so work can start)

1. App is 18+, sideloaded first, one user per account.
2. Native Android, minSdk 33.
3. Health Connect is available. If no app writes steps, the sensor fallback is used.
4. The AI model may be weak. Output is validated, clamped and user-reviewable.
5. Open Food Facts data is community-sourced and can be wrong. The UI shows the source.
6. Fat and muscle numbers are estimates from published heuristics, not measurements.

## 6. Risks

- Oracle may reclaim idle Always Free instances. Mitigation in docs/backend-deploy.md.
- OxygenOS kills background work aggressively. Mitigation in docs/architecture.md section 9.
- Liquid glass shaders can drop frames on heavy screens. Tiered fallbacks in docs/design.md section 5.
- Defects accumulating across features. Mitigation: strict phases, stop-the-line rule, per-feature tests and sync tests, `scripts/gate.sh`.
- Live pill depends on Android 16 and OEM support. Mitigation: tiered delivery with an honest Settings explanation.

## 7. Success criteria (personal)

- Logging a meal by sentence takes under 10 seconds including review.
- Water logged from the notification in one tap.
- The app feels as smooth as the stock system apps on the Nord CE 4.

## 8. App identity

- Name: Equilux. Package: com.equilux.app (debug suffix .debug). Change in one place: gradle.properties keys `eq.applicationId` and `eq.appName`.

## 9. Parking lot (not v1)

Meal photo recognition, adaptive TDEE from weight trend, home screen widgets (Glance), 3D hero scenes (Filament), body map for muscle selection, Wear OS, private cycle tracking, supplements tracking, recipe builder, Play Store release.
