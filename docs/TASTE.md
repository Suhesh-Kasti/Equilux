# TASTE: preferences and corrections

Read this before any work. Add every correction here.

## Design

- iOS-level polish, calm, never cluttered. One memorable thing per screen.
- Pastel surfaces with deep accents for text, strokes, buttons and charts. Never pastel text on pastel.
- Pills, 24-32 dp cards, 20 dp margins, wide soft shadows, 4 dp grid, 48 dp touch targets.
- Glass only where it earns its cost: bars, sheets, Quick Log, timer pill, pill preview. One shared backdrop.
- No emoji anywhere: UI, notifications, AI prompts/output, commits, docs. Use icons and animated icons.
- Motion explains change. Spring physics, layered scenes, 120 Hz smooth. Respect reduce motion and Calm mode. Estimates labeled "Estimate". Kind tone, never red-shame; over target is warm amber.
- Light and dark, pure black option, 200 percent font, TalkBack labels, AA contrast in every theme pack.

## Code style

- Kotlin official style. Files under 400 lines, functions under 60 lines, no wildcard imports.
- Clean architecture: UI (Composable + ViewModel) -> domain use cases -> data repositories. UI never touches Room, Ktor, Health Connect or notifications directly.
- Stateless composables, hoisted state, stable parameters, no work in composition, keyed lazy lists. Animated values read in graphicsLayer or draw lambdas.
- ViewModels expose StateFlow (stateIn WhileSubscribed 5000); collect with collectAsStateWithLifecycle.
- Injected dispatchers, structured concurrency, rethrow CancellationException, sealed results, plain-language errors.
- Metric storage, UTC millis plus local_date and tz; never derive calendar day from UTC.
- Strings in resources, sentence case. Icons design-system only. Test tags on interactive/asserted elements, testTagsAsResourceId on root (debug).
- Tests next to code; golden cases for every calculator and parser. No TODO without a PROGRESS.md entry.
- Never invent API names. Pin versions in gradle/libs.versions.toml, verify they exist, keep dependency verification metadata. Never write secrets, keys, tokens or passwords to files, git, logs or prompts.

## Workflow

- Start each session: read AGENTS.md, docs/TASTE.md, docs/PROGRESS.md, then the current phase in docs/ROADMAP.md.
- Work only on the current phase, in small vertical slices, one acceptance criterion at a time.
- Run scripts/gate.sh quick before every commit; scripts/gate.sh full at phase gates. Stop the line for P1/P2 defects.
- Verify on the phone with ui-dump, jank report, logcat. Report evidence, never claim unverified success.
- Update docs/PROGRESS.md (done, decisions, defects, next actions) and commit each green slice.
- Ask the human before new permissions, third-party services/SDKs, accounts/keys, security rule changes, scope changes, destructive or paid actions.
- Research beats the spec: log a decision line in PROGRESS.md and patch the affected doc in the same commit.

## Corrections log

- 2026-12-17: Welcome page should feel rich and characterful, not blank: use the Equilux launcher emblem beside the wordmark, an animated companion stage with orbit chips and theme decor, and a real styled speech bubble with tail and rotation dots; auth lives in a Quick Log-style bottom-sheet drawer. No third-party companion art (license); keep theme-aware Kamini. Sign in/Sign up/Continue without account all present.
- 2026-12-17: Welcome/auth must be a full-page companion introduction: Equilux at top, server label at bottom, animated Kamini companion hero with a rotating speech bubble (welcome, intro, care, tap hint), Sign in / Sign up actions and Continue without an account; Sign in/Sign up open as a bottom-sheet drawer like Quick Log, and tapping the companion opens auth. No redundant "Hi I'm..." pill or subtitle; no third-party asset (use theme-aware Kamini).
- 2026-12-17: Production server traffic goes through Cloudflare Tunnel to the Caddy origin; document/preserve real client IP for rate limits and admin allowlist. The final-phase feature request is an in-app update popup with one Update button and Ignore, one-tap download + system install of the signed release APK; track it for last, and ask before adding install-packages permission.
- 2026-12-17: Themes must color surfaces with the selected pack/dynamic source: dynamic follows OS Material You ColorScheme (cards included), built-in packs tint cards/background/chips/glass with the pack hue (Butter yellow, Meadow green, never bluish from complementary blobs). Keep a release-signed app installed on the phone for testers alongside the dev build.
- 2026-12-17: Train muscle pills must have rounded selected backgrounds (no rectangular corner leak); Settings panels must use the active Material/Frosted/Liquid glass style; horizontal swipes on tab screens move between Today, Move, Fuel and Train (nested horizontal rows keep their drags).
- 2026-12-17: Scene idle and trigger animations must feel calm/slow and each trigger distinct; UI must hold 120 Hz (avoid perpetual idle render loops, keep glass shader passes cheap). The installed dev build should be the optimized release-like dev variant, not the interpreted debug APK; keep debug for tests.
- 2026-12-17: Companion default name is Kamini and must be editable in Settings and reflected in Design lab; scene triggers must each have distinct, clearly visible motions (tap/add/success/complete), and drags must work; Calm mode is the explicit master animation off switch (check it first when animations appear missing). Moment icon animations should be slower and smoother (task #17).
- 2026-12-16: Never leave Navigation Compose predictivePop transitions at defaults (default scaleOut reads as zoom-out to center); override both predictive and pop transitions with a smooth fade/shared-axis motion, and no scale transforms on page navigation. Keep Design lab companion animations alive (do not gate scene clocks on NavBackStackEntry lifecycle). Train cards/chips/week tiles follow theme glass styles. Pinned foods opens a multi-item chooser with portions and a clear future add-pin path. Liquid glass uses soft iOS-like refraction/highlight, not a hard white outline.
- 2026-12-16: Back navigation must never zoom/slide-zoom; use a smooth fade-through. Design lab companion/scene animations must stay alive (do not gate scene clocks on NavBackStackEntry resumed state). Pinned foods opens a multi-item chooser (egg, curd, oats, banana etc.) with per-item portions and a clear future add-pin path. Train cards/chips/week tiles must follow Frosted/Liquid glass. Liquid glass should use soft iOS-like refraction/highlight, not a hard white outline.
- 2026-12-16: App icon/mark should be a balanced original emblem (not split circle or generic sunrise); Settings icon previews must match launcher variants. Never rely on color alone for over-limit metrics: show explicit text/status. Greeting should be compact, time-of-day based and personalized with an editable display name. Quick Log layout: water first, compact pinned foods entry opening a chooser dialog (avoid infinite inline list), Log food section for meal photo AI/barcode/food entry, Reminders section for pill reminders; pinned portions must be adjustable. Move This week/Today card and Sleep accents follow the theme pack. Custom color picker must commit on release, not every drag frame. Keep animations enabled during device tests; restore animator scales.
- 2026-12-16: Glass must be real: Frosted needs visible blur and grain, Liquid needs refraction plus strong reflections; the Today oval steps gauge stays plain (no glass panel) and blur/glass belongs on the Move Steps | Sleep pill and glass panels. Backgrounds should be selectable from local photos and online (Wallhaven/Unsplash-like) and cached locally for offline use. Night/Sleep surfaces and other accents must follow the active theme accent. Settings back transitions must be a clean crossfade, never a zoom/slide-out artifact. Exercises should be organized by muscle groups (Back, biceps, shoulders, triceps, legs, chest) or Push/Pull/Legs.
- 2026-12-15: Rejected the dark serif "Solar Instrument" overhaul. Reference-driven direction: clean light warm-white canvas, green Today with stadium steps gauge, weekly bars and stat tiles; blue Move Steps chart + gradient Today panel; dark night-sky Sleep ring panel; frosted glass panels for Steps and the nutrition calculator; distinct Frosted (milky grain) vs Liquid (clear sheen) vs Material. No always-on scene loops on primary screens; smooth scrolling matters; selection feedback must stay shaped (no square ripple/outline). Benchmarks deferred by the human.
- (none yet)
