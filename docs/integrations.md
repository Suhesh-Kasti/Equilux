# Integrations

## 1. Health Connect (steps and metrics)

### 1.1 Setup
- Dependency: `androidx.health.connect:connect-client:1.1.0` (stable; requires compileSdk 36 and AGP 8.9.1+).
- Manifest:
  - Declare each permission from docs/security.md section 5 with `<uses-permission android:name="android.permission.health.READ_STEPS"/>` and so on.
  - `<queries><package android:name="com.google.android.apps.healthdata"/></queries>` (needed below Android 14).
  - Rationale activity with `<intent-filter><action android:name="androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE"/></intent-filter>`.
  - For Android 14 and later, an `activity-alias` named `ViewPermissionUsageActivity`, `android:exported="true"`, `android:permission="android.permission.START_VIEW_PERMISSION_USAGE"`, targeting the rationale activity, with `<action android:name="android.intent.action.VIEW_PERMISSION_USAGE"/>` and `<category android:name="android.intent.category.HEALTH_PERMISSIONS"/>`.
- The rationale activity shows the privacy explanation (what is read, why, where stored, how to delete).

### 1.2 Availability and permissions
```kotlin
when (HealthConnectClient.getSdkStatus(context)) {
    HealthConnectClient.SDK_AVAILABLE -> { /* proceed */ }
    HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> { /* send user to update */ }
    else -> { /* show "Health Connect not available" with sensor fallback */ }
}
val contract = PermissionController.createRequestPermissionResultContract()
val granted = client.permissionController.getGrantedPermissions()
```
Request permissions with the contract through `rememberLauncherForActivityResult`. Handle partial grants. Re-check on every resume (the user can revoke in system settings).

### 1.3 Daily aggregation (dedup across sources)
```kotlin
val response = client.aggregateGroupByPeriod(
    AggregateGroupByPeriodRequest(
        metrics = setOf(
            StepsRecord.COUNT_TOTAL,
            DistanceRecord.DISTANCE_TOTAL,
            ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL,
        ),
        timeRangeFilter = TimeRangeFilter.between(startLocalDateTime, endLocalDateTime),
        timeRangeSlicer = Period.ofDays(1),
    )
)
```
Each result has `startTime` (local) and `result`. Map to `step_day` by local date. Verify exact types against the pinned library version. Use aggregates, never manual sums. Period buckets require `LocalDateTime` bounds; `Instant` throws `IllegalStateException`. Health Connect dedupes Activity and Sleep records by the user's app priority list, so totals match Health Connect's own screen.

Hourly buckets for the day detail chart: same call with `Duration.ofHours(1)` over the day.

### 1.4 Incremental changes
`getChangesToken(ChangesTokenRequest(recordTypes = setOf(StepsRecord::class, ...)))`, then `getChanges(token)` in a loop. If `changesTokenExpired`, drop the token and re-aggregate the last 30 days. When any change arrives, re-aggregate only the affected local dates.

### 1.5 Background and history
- Background reads need `READ_HEALTH_DATA_IN_BACKGROUND` and a feature check `client.features.getFeatureStatus(HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_IN_BACKGROUND)`. Without it, refresh only in the foreground.
- Data older than 30 days before first permission grant needs `READ_HEALTH_DATA_HISTORY`. Without it, backfill 30 days.

### 1.6 Testing
- Install Google's Health Connect Toolbox (or use any step source app) to insert step records. Check totals in the app against the Toolbox.
- Verify dedup: insert overlapping records from two sources and confirm the app total equals Health Connect's own aggregate.
- Verify time zone: change the phone zone and confirm days still bucket by local date.

### 1.7 Sensor fallback
`SensorManager.TYPE_STEP_COUNTER` is cumulative since boot. Persist `(boot_id, baseline, last_value)`. On reboot (counter lower than last or boot id changes) start a new baseline. Register with batching (`maxReportLatencyUs` about 1 minute) and read in WorkManager and on resume. Requires `ACTIVITY_RECOGNITION`. Source is labeled "Phone sensor".

## 2. AI providers

User configures: protocol (OpenAI-compatible or Anthropic-compatible), base URL, API key, model. Provide Test connection (tiny request, `max_tokens` 8) and model listing.

### 2.1 Presets (base URL; user supplies key; verify at build time)

| Preset | Protocol | Base URL |
|---|---|---|
| OpenAI | openai | https://api.openai.com/v1 |
| Anthropic | anthropic | https://api.anthropic.com |
| Google Gemini | openai | https://generativelanguage.googleapis.com/v1beta/openai |
| DeepSeek | openai | https://api.deepseek.com |
| OpenRouter | openai | https://openrouter.ai/api/v1 |
| Custom (Ollama, LM Studio, vLLM, gateways) | either | user input |

Do not hardcode model names as the only choices. Fetch the list; allow free text. Show a "free tier" hint only as static help text (no pricing claims).

### 2.2 OpenAI-compatible protocol
```
POST {base}/chat/completions
Authorization: Bearer <key>
Content-Type: application/json

{"model": "...", "messages": [{"role":"system","content":"..."},{"role":"user","content":"..."}],
 "temperature": 0.2, "max_tokens": 1500, "response_format": {"type":"json_object"}}
```
Response text: `choices[0].message.content`. Models: `GET {base}/models` returns `data[].id`.
Compatibility handling:
- If the provider returns 400 mentioning `response_format`, retry without it.
- If it rejects `temperature` (some reasoning models), retry without it.
- Ignore any `reasoning_content` field. Use only `content`.
- Some providers require the word "JSON" in the prompt when JSON mode is on. The prompts in docs/ai-prompts.md include it.

### 2.3 Anthropic-compatible protocol
```
POST {base}/v1/messages
x-api-key: <key>
anthropic-version: 2023-06-01
Content-Type: application/json

{"model": "...", "max_tokens": 1500, "system": "...", "messages": [{"role":"user","content":"..."}]}
```
Response text: concatenate `content[]` blocks where `type == "text"`. Models: `GET {base}/v1/models` returns `data[].id`. No JSON mode: the prompt demands JSON only, and the parser extracts it.

### 2.4 Parsing and errors
- Strip code fences, find the first `{` and last `}`, parse with a lenient `Json { ignoreUnknownKeys = true; isLenient = true }`, then validate (docs/ai-prompts.md section 4).
- Error mapping: 401 or 403 "Check your API key", 404 "Model or URL not found", 429 "Rate limited, try again soon" (honor Retry-After), 5xx "Provider problem", timeout "Took too long", invalid JSON "Could not understand the answer".
- Never show raw provider error bodies. Never log them in release.
- Cap response size at 1 MB. One repair retry for invalid JSON.

### 2.5 Optional later: vision
Meal photos need a vision-capable model (message content parts with images). Parking lot.

## 3. Barcode scanning and Open Food Facts

### 3.1 Scanner
- CameraX `Preview` + `ImageAnalysis` (`STRATEGY_KEEP_ONLY_LATEST`) with ML Kit `BarcodeScanning` configured for EAN-13, EAN-8, UPC-A, UPC-E (add Code 128 optional). Use the bundled model (no Play Services download).
- Debounce: accept a code after 2 identical reads. Haptic confirm. Torch toggle. Camera permission requested on first open with rationale. Release camera on pause.
- Analyzer runs on a dedicated single-thread executor. No heavy work on the main thread.

### 3.2 Lookup
Research note (2026-12-15): Open Food Facts marks v2 deprecated but still supports it. The current v3.6 endpoint returns an empty legacy `nutriments` object and moves values to `product.nutrition.aggregated_set.nutrients`. Decision: P8 pins the v2 product endpoint behind one client interface (flat per-100 g keys verified working) so parsing can move to v3.6 later. Never read v3.6 `product.nutriments`.

```
GET https://world.openfoodfacts.org/api/v2/product/{barcode}.json
    ?fields=code,product_name,brands,serving_size,serving_quantity,nutriments,image_front_small_url
User-Agent: Equilux/1.0 (Android; contact: <owner email or site>)
```
`status == 1` means found. Nutriment keys per 100 g (values are grams unless noted): `energy-kcal_100g`, `proteins_100g`, `carbohydrates_100g`, `sugars_100g`, `fat_100g`, `saturated-fat_100g`, `monounsaturated-fat_100g`, `polyunsaturated-fat_100g`, `trans-fat_100g`, `fiber_100g`, `sodium_100g`, `salt_100g`, `cholesterol_100g`, vitamins and minerals such as `vitamin-c_100g`, `calcium_100g`, `iron_100g`.

Mapping rules:
- kcal: use `energy-kcal_100g`. If missing, `energy_100g` is kJ, divide by 4.184.
- sodium: use `sodium_100g` (g, multiply by 1000 for mg). If missing, `salt_100g / 2.5` g of sodium.
- Vitamins and minerals are in g per 100 g: convert to the catalog unit (mg multiply by 1000, ug multiply by 1,000,000).
- Missing nutrients stay null (unknown), never zero. The UI shows "not listed".
- Portion: default to `serving_quantity` if present, else 100 g. User can change.
- Cache in `food_cache` for 30 days. Rate limit politely (no bursts, one request per scan).
- Data is community-sourced: show a "Database value" badge and allow edits before saving.

### 3.3 Not found
Offer: AI estimate from the product name (user types it), or manual entry. Optionally contribute back is out of scope.

## 4. PocketBase client (Ktor)

Endpoints used (all under the user's server URL):
- `POST /api/collections/users/auth-with-password` body `{identity, password}` returns `{token, record}`
- `POST /api/collections/users/auth-refresh` with `Authorization: <token>`
- `GET /api/collections/<c>/records` (pull), `POST /api/batch` (push), `DELETE` only via soft-delete flag
- `GET /api/health` for connectivity checks

Rules: send the token in the `Authorization` header (PocketBase accepts the raw token; follow the docs for the pinned version). Retry once after refresh on 401. Treat 429 with Retry-After. Server URL must be https (except debug localhost).

## 5. Notifications (platform integration notes)

- Create channels once. Use `NotificationCompat.Builder`, `setVisibility(VISIBILITY_PRIVATE)` with `setPublicVersion` omitting numbers.
- Water actions: `PendingIntent.getBroadcast(..., FLAG_IMMUTABLE | FLAG_UPDATE_CURRENT)`, explicit receiver, enqueue a Worker.
- Inline reply: `RemoteInput.Builder("meal_text")` with an `Action` using a `FLAG_MUTABLE` PendingIntent to an explicit receiver. After handling, update the notification to show "Logged, tap to review" to stop the spinner.
- Boot: `RECEIVE_BOOT_COMPLETED` receiver calls the scheduler.

## 6. Sleep through Health Connect

- Permission `android.permission.health.READ_SLEEP`. Read `SleepSessionRecord` with `stages` for the last 30 days at first sync, then use the changes token.
- Map stages to awake, light, deep, REM and unspecified. Store raw stage intervals in `stages_json` and derived totals in columns. Rules for attribution, naps and merging: docs/sleep-and-habits.md section 2.
- Test with a source that writes sleep (or Health Connect Toolbox) and compare totals.

## 7. Live pill (Android 16 Live Updates)

Delivery tiers, content rules and update policy: docs/live-and-smart-notifications.md section 1. Verified Android 16 APIs: manifest `POST_PROMOTED_NOTIFICATIONS` (normal permission); standard style (`Notification.ProgressStyle` or `MetricStyle`), `setOngoing(true)`, `setRequestPromotedOngoing(true)`, `setShortCriticalText(...)`, no custom views, channel not `IMPORTANCE_MIN`. AndroidX core 1.19.1 wraps these as `NotificationCompat.Builder.setRequestPromotedOngoing`, `NotificationCompat.Builder.setShortCriticalText` and `NotificationManagerCompat.canPostPromotedNotifications()`. Platform checks: `Notification.hasPromotableCharacteristics()`, `Notification.FLAG_PROMOTED_ONGOING`, `NotificationManager.canPostPromotedNotifications()`, `Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS` with `Settings.EXTRA_APP_PACKAGE`. Promotion is best-effort: Google's usage criteria require ongoing, user-initiated, time-sensitive activity with a start and end, so an all-day ambient metric may post as a normal ongoing notification. Detect the actual state and fall back cleanly; never repost a dismissed Live Update.

## 8. Google sign-in (Credential Manager)

Client flow, dependencies and server verification: docs/auth-google.md. The Web client ID is a build property (`eq.googleWebClientId`). The ID token goes to `POST /api/equilux/google-signin` and the response is a normal PocketBase auth payload.
