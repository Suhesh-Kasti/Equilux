# CameraX, ML Kit barcode, Open Food Facts (verified 2026-12-15)

## CameraX + ML Kit (P8)

- Pin CameraX `1.7.0`: `androidx.camera:camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`.
- Pin bundled ML Kit `com.google.mlkit:barcode-scanning:17.3.0` (model bundled, about 2.4 MB, no Play Services download; API 23+).
- APIs:
  - `ProcessCameraProvider.getInstance(context)`
  - `Preview.Builder().build()` + `PreviewView`
  - `ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()`
  - `analysis.setAnalyzer(executor, analyzer)`
  - `cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)`
  - `BarcodeScanning.getClient(BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A, Barcode.FORMAT_UPC_E, Barcode.FORMAT_CODE_128).build())`
  - In analyzer: `val mediaImage = imageProxy.image`; `InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)`; `scanner.process(image).addOnSuccessListener { ... }.addOnCompleteListener { imageProxy.close() }`.
  - Auto-zoom (bundled 17.2+): `setZoomSuggestionOptions(ZoomSuggestionOptions.Builder(zoomCallback).setMaxSupportedZoomRatio(max).build())`.
  - Torch: `camera.cameraControl.enableTorch(true)`.
- Gotchas:
  - Always close `ImageProxy` in the Task's complete listener.
  - Use a dedicated single-thread executor for the analyzer; never block main thread.
  - Do not request native camera resolution; 1280x720 or 1920x1080 is enough (up to 2 MP).
  - Accept a barcode after two identical reads; haptic confirm; ignore empty values.
  - Request CAMERA with rationale on first scan; release on pause via lifecycle binding.
  - ML Kit docs recommend waiting for consecutive identical reads for streaming frames.

## Open Food Facts

- Docs status: API v2 is deprecated but still supported for backward compatibility; v3.6 (path `/api/v3.6/...`) is current.
- Live check on 2026-12-15: `/api/v3.6/product/{code}` returns `{ code, errors, product, result, status: "success", warnings }` and `product.nutriments` is an EMPTY object; nutrition lives in `product.nutrition.aggregated_set.nutrients` keyed by nutrient id with `{value, unit, source_per}`. `/api/v3/product/{code}?fields=nutriments` and `/api/v2/product/{code}.json` still return the legacy flat `nutriments` object (`energy-kcal_100g`, `proteins_100g`, etc.).
- Decision (P8): use the v2 product endpoint in one isolated client, because its flat per-100g keys match docs/integrations.md and are verified working on 2026-12-15. Never read `v3.6 product.nutriments`. Revisit v3.6 `nutrition.aggregated_set` before P8 if v2 disappears.
- v2 lookup: `GET https://world.openfoodfacts.org/api/v2/product/{barcode}.json?fields=code,product_name,brands,serving_size,serving_quantity,nutriments,image_front_small_url`. Success: `status == 1`; not found: `status == 0` and `status_verbose` (never crash on missing fields).
- Headers: custom `User-Agent: Equilux/1.0 (Android; contact: ...)`. Always GET only.
- Rate limits: 15 requests/min/IP for read product queries; 10/min for search; 503 global limit. One request per scan, cache 30 days. Use staging `https://world.openfoodfacts.net` with basic auth `off:off` for tests.
- Nutriment keys per 100 g (grams unless noted): `energy-kcal_100g` (fallback `energy_100g` kJ / 4.184), `proteins_100g`, `carbohydrates_100g`, `sugars_100g`, `added-sugars_100g`, `fat_100g`, `saturated-fat_100g`, `monounsaturated-fat_100g`, `polyunsaturated-fat_100g`, `trans-fat_100g`, `fiber_100g`, `sodium_100g` (g -> mg x1000), `salt_100g` fallback (sodium g = salt / 2.5), `cholesterol_100g` (g -> mg x1000), vitamins/minerals in g -> mg x1000 or ug x1,000,000. Missing stays null, never 0.
- Data is community-sourced and ODbL/CC BY-SA; show "Database value" badge and allow editing.

## Sources

- https://developers.google.com/ml-kit/vision/barcode-scanning/android
- https://developer.android.com/media/camera/camerax/analyze
- https://developer.android.com/media/camera/camerax/mlkitanalyzer
- https://openfoodfacts.github.io/openfoodfacts-server/api/
- https://world.openfoodfacts.org/api/v2/product/3017620422003.json (live check)
