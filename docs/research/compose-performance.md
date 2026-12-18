# Compose performance (verified 2026-12-15)

## Strong skipping

- Enabled by default in the Compose compiler since Kotlin 2.0.20. We pin Kotlin 2.5.0, so no flag is needed; do not set deprecated `enableStrongSkippingMode`.
- Strong skipping makes restartable composables skippable and memoizes lambdas inside composables (keyed by captures, unstable captures compared by identity `===`).
- Models from pure Kotlin modules (core:domain) are not inferred stable by the Compose compiler. Annotate UI-facing models with `@Immutable` only when equals is cheap; collections make equals expensive, so avoid element-by-element comparisons for lazy lists.
- Escape hatches: `@NonSkippableComposable`, `@DontMemoize` (rare).
- Run Compose compiler reports once per phase (`composeCompiler { reportsDestination = ...; metricsDestination = ... }` in modules with Compose; check the plugin DSL when wiring at P1).

## Compose rendering rules

- Defer state reads: read animated values inside `Modifier.graphicsLayer { ... }`, `Modifier.drawBehind { ... }` or Canvas draw lambdas, never in composition, so animation causes no recomposition.
- Use `derivedStateOf` for threshold booleans (for example `steps >= goal`).
- Remember Paint/Brush/Path/TextStyle; use `drawWithCache`.
- Lazy lists: stable keys, `contentType`, avoid allocating per-item lambdas outside `remember` (strong skipping helps inside composables).
- `R8` full mode in release, resource shrinking on.
- Budgets (docs/testing-performance.md): p50 <= 6 ms, p90 <= 8.3 ms, p99 <= 16.6 ms, janky frames < 1 percent.

## Baseline profiles and macrobenchmark

- AGP 9.5.3 works with the `androidx.baselineprofile` Gradle plugin and `com.android.test` benchmark module (`targetProjectPath = ":app"`).
- App module applies `androidx.baselineprofile` and `baselineProfile(project(":benchmark"))`.
- Benchmark module: `androidx.benchmark:benchmark-macro-junit4:1.5.0`, UI Automator, compileSdk 37.2, benchmark build type release-like and non-debuggable.
- Profile generation: `BaselineProfileRule().collect(packageName = ...) { startApp(); ... }`; task `:app:generateBaselineProfile`; output copied to `app/src/<variant>/generated/baselineProfiles`. Generation build must be non-obfuscated; the plugin handles it. Release build is obfuscated and R8 rewrites profile rules.
- Startup profile: only startup tests set `includeInStartupProfile = true`. Profiles must stay under 1.5 MB.
- Runtime: `androidx.profileinstaller:profileinstaller:1.4.1`.
- OnePlus gotcha: baseline profile generation may fail if Developer Options "Disable permission monitoring" is on; turn it off for generation.
- Sideloaded installs (no Play Cloud Profiles) benefit after background dexopt; force with `adb shell cmd package compile -m speed-profile -f <pkg>` when measuring.
- Macrobenchmark metrics: `StartupTimingMetric`, `FrameTimingMetric`; compilation modes `CompilationMode.None`, `Partial` (baseline profile), `Full`; scenarios per testing-performance.md section 3.

## AGSL / RenderEffect

- `RenderEffect` API 31+ (blur: `RenderEffect.createBlurEffect`; shader: `RenderEffect.createRuntimeShaderEffect(shader, "background")` where "background" is a `uniform shader` evaluated with `background.eval(fragCoord)`).
- `RuntimeShader` is API 33+; use in Compose via `ShaderBrush` or `Modifier.graphicsLayer { renderEffect = ... }` / custom `RenderEffect`.
- AGSL shaders run per pixel on RenderThread. Keep shaders small; avoid refiltering every frame (never animate blur radius; animate alpha/translation). Do not use RenderEffect on the whole screen tree.
- Kyant0 backdrop uses these under the hood; follow design.md section 5 cost controls (one shared layer backdrop, max 3 blurred surfaces, auto-downgrade).
- Verify Liquid style jank with `scripts/jank-report.sh` and the macrobenchmark Liquid scenario.

## Sources

- https://developer.android.com/develop/ui/compose/performance/stability/strongskipping
- https://developer.android.com/develop/ui/compose/performance
- https://developer.android.com/topic/performance/baselineprofiles/overview
- https://developer.android.com/topic/performance/baselineprofiles/create-baselineprofile
- https://developer.android.com/develop/ui/views/graphics/agsl/using-agsl
