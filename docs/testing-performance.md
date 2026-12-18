# Testing and performance

## 1. Test layers

| Layer | Tools | Runs where | Command |
|---|---|---|---|
| Domain unit tests | JUnit, golden cases | JVM | `./gradlew :core:domain:test` |
| Data and ViewModel unit tests | JUnit, MockK, Turbine, coroutines-test, MockWebServer | JVM | `./gradlew testDebugUnitTest` |
| Room and migration tests | androidx.room testing, in-memory DB | Phone | `./gradlew :core:data:connectedDebugAndroidTest` |
| Compose UI tests | ui-test-junit4, test tags | Phone | `./gradlew :app:connectedDebugAndroidTest` |
| Macrobenchmarks | androidx.benchmark macro | Phone | `./gradlew :benchmark:connectedBenchmarkAndroidTest` |
| Server rules | curl script | Local compose | `server/tests/rules.sh` |

Tag convention for UI tests: `screen_element`, for example `fuel_calorie_ring`, `quicklog_text_field`, `train_start_button`.

## 2. What must have tests

- Every calculator and the golden cases in docs/nutrition-science.md section 8.
- Meal validator and parser: golden samples and prompt-injection samples (docs/ai-prompts.md section 7) using recorded provider responses (no network in unit tests).
- AI clients: request shape, header handling, retries, error mapping, JSON repair, `response_format` and temperature fallback.
- Log redaction: a test asserts Authorization and x-api-key never appear in debug logs.
- URL validator: https required, LAN http only with the explicit flag.
- Sync engine: push chunking, cursor handling with equal `updated` values, conflict rule, tombstones, 401 refresh, 429 backoff, resume after process death.
- Health Connect mapping with a fake gateway: dedup assumptions, time zone change, token expiry.
- Notification receivers: water add, inline reply creates a meal with `needs_review`.
- Workout timer: elapsed time from stored `started_at` across process death.
- Theme settings: each setting changes the expected token and persists.

## 3. Macrobenchmark and baseline profile

- Modules: `:benchmark` (macrobenchmark + baseline profile generator). Build type `benchmark` is release-like, not debuggable.
- Scenarios: cold start to Today, tab switching (Today, Move, Fuel, Train), Fuel list scroll with 60 logged items, Move calendar month swipe, open Quick Log sheet, open Settings and change theme, Liquid style on Today.
- Metrics: `StartupTimingMetric`, `FrameTimingMetric`. Compilation modes: None, Partial (with baseline profile), Full.
- Generate the baseline profile for the critical user journeys and commit `baseline-prof.txt`.
- The phone is rooted, so benchmarks can run with stable clocks. Close other apps, charge above 50 percent, keep temperature normal.

## 4. Budgets (requirements)

| Metric | Budget |
|---|---|
| Cold start to first frame of Today (release + baseline profile) | 800 ms median |
| Warm start | 300 ms median |
| Frame time in scroll and transitions | p50 at most 6 ms, p90 at most 8.3 ms, p99 at most 16.6 ms |
| Janky frames in benchmark scenarios | under 1 percent |
| Liquid style versus Material on Today | p90 regression at most 1 ms |
| Steady memory (PSS) | at most 250 MB |
| Release APK size | at most 40 MB |
| Day summary query with one year of data | at most 20 ms |
| Sync of 1,000 records on Wi-Fi | at most 10 s |
| Background wakeups | average 4 per hour or fewer |
| Leaks | none reported by LeakCanary in a full navigation tour |

If a budget fails: reduce blurred surfaces, cut overdraw, hoist state reads into draw lambdas, fix unstable parameters (Compose compiler reports), add keys to lazy items, move work off the main thread. Do not relax a budget without human approval.

## 5. Quick checks with adb (use during development)

```bash
scripts/jank-report.sh 15          # resets gfxinfo, scrolls, prints janky percentage and percentiles
adb shell dumpsys meminfo com.equilux.app.debug | head -n 30
adb shell dumpsys batterystats --charged com.equilux.app.debug | head -n 40
adb shell am start -W -n com.equilux.app.debug/com.equilux.app.MainActivity   # TotalTime
```
Perfetto traces are available for deep dives (`adb shell perfetto ...`). Keep traces out of git.

## 6. Visual QA

The agent cannot see pixels. Use the debug Design lab screen to make visuals checkable:
- Compose test tags and semantics on every key element, then `scripts/ui-dump.sh` to confirm structure, text and bounds.
- Golden screenshot tests are optional and added only if the human asks.
- At each phase gate the human reviews the Design lab and real screens. The agent lists exactly what to check (screens, themes, surface styles, accents, 200 percent font scale, TalkBack).

## 7. Phase regression gate (run before saying a phase is done)

```bash
./gradlew clean testDebugUnitTest detekt ktlintCheck :app:lintDebug --console=plain 2>&1 | tail -n 60
./gradlew :app:connectedDebugAndroidTest --console=plain 2>&1 | tail -n 60
scripts/install-run.sh && scripts/jank-report.sh 15
```
Then walk the manual checklist listed under the phase in docs/ROADMAP.md.

## 8. Server tests

`server/tests/rules.sh` (P2): create two users, write a record as user A, and assert user B cannot list, view, update or delete it. Assert signup is closed, an unauthenticated request gets 401 or 403, owner spoofing on create is rejected, and the admin routes return 404 from a non-allowlisted address.

## 9. Phase gate script

`scripts/gate.sh quick` (assemble, unit tests, detekt, ktlint) runs before every commit of a slice. `scripts/gate.sh full` adds Android lint, instrumented tests, the emoji scan, install and launch, and the jank report. A phase gate needs `full` green plus the manual checks in docs/ROADMAP.md. Earlier phases' tests keep running (regression).

## 10. Battery and background tests

- 24-hour run on the phone with normal use: `adb shell dumpsys batterystats --reset` before, then `adb shell dumpsys batterystats --charged <package>` after. Target under 1 percent attributed use.
- `adb shell dumpsys jobscheduler | grep -A5 <package>` to confirm only the planned work is scheduled. No foreground service in `dumpsys activity services`.
- Debug-only WorkManager history screen lists runs, durations and constraints.
- Live pill: verify the tier detected, content per slot, update throttling, and behavior after reboot and under battery saver.
- Smart notifications: simulate time with unit tests (fake clock), and verify the daily budget and quiet hours on the device.

## 11. No-emoji check

`scripts/emoji-scan.sh` scans sources, resources, docs and scripts for emoji code points. It runs in `gate.sh full` and fails the gate on any match.
