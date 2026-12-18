# Kyant0 Backdrop and MaterialKolor (verified 2026-12-15)

## Backdrop (liquid glass)

- Pin `io.github.kyant0:backdrop:2.0.2`. Compose Multiplatform library; works in Compose Android.
- Effects use `RenderEffect` (Android 12 / API 31+) and `RuntimeShader` AGSL for lens/gamma (Android 13 / API 33+). minSdk 33 needs no fallbacks.
- Core APIs:
  - `rememberLayerBackdrop { drawRect(background); drawContent() }`
  - `Modifier.layerBackdrop(backdrop)` on the content being captured (typically the NavHost or screen root)
  - `Modifier.drawBackdrop(backdrop = backdrop, shape = { CircleShape }, effects = { ... }, onDrawSurface = { drawRect(tint) })`
  - `rememberBackdrop`, `rememberCombinedBackdrop`, `rememberCanvasBackdrop`, `emptyBackdrop`
- Effects (order matters: color filter -> blur -> lens): `opacity(alpha)`, `colorFilter(colorFilter)`, `colorControls(brightness, contrast, saturation)`, `vibrancy()`, `exposureAdjustment(ev)`, `gammaAdjustment(power)` (13+), `blur(radius, edgeTreatment)`, `lens(refractionHeight, refractionAmount, depthEffect, chromaticAberration)`, `effect(RenderEffect)`, `runtimeShaderEffect(...)`.
- `lens` constraints: shape must be `CornerBasedShape`; height in [0, shape.minCornerRadius]; amount in [0, size.minDimension].
- Reflections: `onDrawSurface` draws the tint/edge highlight after the backdrop effect (for readability use a 50-70 percent surface tint).

## Backdrop gotchas

- Effect does nothing if `Modifier.layerBackdrop` is not attached to the captured content; transparent gaps appear unless the background is drawn inside the backdrop block.
- FAQ reports SIGSEGV in RenderThread when a backdrop is misused (for example a sheet/lens without a valid layer backdrop). Follow the glass-bottom-sheet tutorial and test on device.
- Only one shared layer backdrop per screen; no nested backdrops. At most 3 blurred surfaces visible. Do not animate blur radius; animate alpha/translation.
- Auto-downgrade Liquid -> Frosted -> Material on battery saver, thermal status, low RAM or failed benchmarks (design.md section 5).
- Glass Bottom Bar recipe: backdrop wrapping background + content; bar uses safeContentPadding, height 64 dp, effects `{ vibrancy(); blur(4.dp.toPx()); lens(16.dp.toPx(), 32.dp.toPx()) }`, onDrawSurface tint.

## MaterialKolor

- Pin `com.materialkolor:material-kolor-material3:6.1.0` (MIT). The old `com.materialkolor:material-kolor` stops at 5.0.1; 6.x renamed artifacts (core, material3, unstyled, fluent, palette).
- Builds on Google material-color-utilities; README tagged Kotlin 2.4.21, Compose Multiplatform 1.12.2 (metadata compatible with Kotlin 2.5.0).
- APIs:
  - `DynamicMaterialTheme(seedColor, isDark, animate = true, style = PaletteStyle.TonalSpot, ..., content)` wraps MaterialTheme.
  - `rememberDynamicColorScheme(seedColor = ..., isDark = ...)` returns ColorScheme inside composition.
  - `DynamicMaterialExpressiveTheme` defaults to `PaletteStyle.Expressive` with motion scheme.
  - Options: `style` (TonalSpot, Vibrant, Expressive, Monochrome), `primary`/`secondary`/`tertiary`/`neutral`/`neutralVariant`/`error` pinning, `contrastLevel` -1..1, `isAmoled`, `specVersion` (default SPEC_2025; SPEC_2021 for older look).
  - `rememberDynamicScheme(seedColor, isDark)` + `MaterialKolors(scheme)` for custom themes; `rememberTonalPalette(seed, harmonizeWith)` for extra colors; `com.materialkolor.ktx` contrast helpers (`hasEnoughContrast`).
- Gotcha: spec design.md asks for background tone 98, containers 92-94 and white cards; generate the scheme with MaterialKolor then override specific roles explicitly (do not rely on defaults).

## Sources

- https://github.com/Kyant0/AndroidLiquidGlass
- https://kyant.gitbook.io/backdrop
- https://kyant.gitbook.io/backdrop/api/backdrops
- https://kyant.gitbook.io/backdrop/api/backdrop-effects
- https://kyant.gitbook.io/backdrop/tutorials/glass-bottom-bar
- https://kyant.gitbook.io/backdrop/faq
- https://github.com/jordond/materialkolor
- https://github.com/jordond/MaterialKolor/blob/main/docs/migration-6.0.md
