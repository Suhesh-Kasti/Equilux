# Data model

## 1. Conventions

- Units stored in metric: grams (g), milligrams (mg), micrograms (ug), kilocalories (kcal), millilitres (ml), kilograms (kg), centimetres (cm), seconds (s).
- Ids: 15 characters, lowercase [a-z0-9], random (`SecureRandom`). The same id is the Room primary key and the PocketBase record id (PocketBase accepts a client-provided id on create and upsert).
- Time: `ts` and `*_at` are UTC epoch milliseconds. Each dated row also stores `local_date` (yyyy-MM-dd in the user's zone at log time) and `tz` (IANA id) when relevant. Calendar and daily totals group by `local_date`, never by UTC.
- Sync columns on every syncable table: `client_updated` (epoch ms, set on every local write), `deleted` (0 or 1), `dirty` (0 or 1, local only), `server_updated` (text cursor from PocketBase `updated`, local only).
- Enums are stored as lowercase strings.

## 2. Room entities (local, encrypted)

Tables marked (S) sync to PocketBase. (L) is local only.

### user_profile (S) one row
sex (male|female|unspecified), birth_date, height_cm, weight_kg, activity_level (sedentary|light|moderate|very_active), goal (lose|maintain|gain), target_weight_kg, weekly_rate_kg, experience (beginner|intermediate|advanced), step_goal, kcal_target, protein_target_g, carbs_target_g, fat_target_g, water_goal_ml, units (metric|imperial), targets_override_json, plus sync columns.

### body_measurement (S)
id, measured_at, local_date, weight_kg, body_fat_pct (nullable), waist_cm (nullable).

### step_day (S)
local_date (PK with owner), steps, distance_m, active_kcal, source (hc|sensor|manual), goal_at_time, plus sync columns.

### step_hour (L)
local_date, hour (0..23), steps. Rebuilt from Health Connect for the last 35 days. Not synced.

### meal (S)
id, ts, local_date, tz, meal_type (breakfast|lunch|dinner|snack|unknown), title, source (text|barcode|manual|notification), raw_text, ai_model, confidence (0..1), needs_review (0|1), totals_kcal, totals_protein_g, totals_carbs_g, totals_fat_g (denormalized for fast lists), plus sync columns.

### meal_item (child of meal, synced inside the meal record as JSON)
id, meal_id, position, name, quantity_g, serving_label, barcode (nullable), data_source (ai|database|user), kcal, protein_g, carbs_g, fat_g, saturated_fat_g, monounsaturated_fat_g, polyunsaturated_fat_g, trans_fat_g, fiber_g, sugar_g, added_sugar_g (nullable), sodium_mg, cholesterol_mg, micros_json (map of catalog key to amount in catalog unit), confidence.

Aggregation rule: daily nutrient totals = sum over meal_item of today's non-deleted meals. Use SQL for macros and merge `micros_json` in Kotlin.

### water_log (S)
id, ts, local_date, ml, source (manual|notification).

### food (S) favorites and custom foods
id, name, brand, barcode, per100_json (nutrients per 100 g), serving_g, serving_label, favorite (0|1), data_source (database|user|ai).

### food_cache (L)
barcode (PK), name, brand, per100_json, serving_g, image_url, fetched_at. TTL 30 days. Not synced.

### workout_plan (S) one row
days_json: array of 7 objects `{weekday: 1..7 (1 = Monday), name, rest: bool, muscle_groups: [..]}`.

### workout_session (S)
id, started_at, ended_at (nullable while running), duration_s, local_date, plan_weekday (nullable), intensity (light|moderate|hard), muscle_groups_json, note, est_kcal, source (timer|manual), status (running|finished). At most one row with status running.

### reminder (S)
id, type (water|meal|movement|summary), enabled, config_json (days mask, times or interval window, quiet hours).

### daily_insight (S)
local_date (unique with owner), kind (ai|rule), title, body, action, model, created_at, regen_count.

### daily_summary (L, cached, recomputable)
local_date, intake_kcal, protein_g, carbs_g, fat_g, burn_kcal_est, step_kcal, gym_kcal, balance_kcal, fat_change_g_est, lean_change_g_est, water_ml, targets_snapshot_json. Recomputed by `ComputeDailySummary` when inputs change.

### sync_state (L)
collection, cursor_updated, cursor_id, last_success_at, last_error.

### ai_usage (L)
local_date, calls (for the daily cap counter).

### notification_inbox (S, from server)
id, title, body, kind, read, created.

## 3. PocketBase collections

Created by JS migrations in server/pb_migrations (PocketBase 0.23+ API). Admin UI schema edits are not allowed in production.

Common fields on every synced collection:
- `owner` relation to `users`, required, single, cascade delete
- `client_updated` number (ms)
- `deleted` bool
- `created` and `updated` autodate fields (must be declared explicitly when creating collections in JS)

| Collection | Fields (besides common) | Unique index |
|---|---|---|
| profiles | sex, birth_date, height_cm, weight_kg, activity_level, goal, target_weight_kg, weekly_rate_kg, experience, step_goal, kcal_target, protein_target_g, carbs_target_g, fat_target_g, water_goal_ml, units, targets_override (json) | owner |
| body_measurements | measured_at, local_date, weight_kg, body_fat_pct, waist_cm | none |
| step_days | local_date (pattern yyyy-MM-dd), steps, distance_m, active_kcal, source, goal_at_time | owner + local_date |
| meals | ts, local_date, tz, meal_type, title, source, raw_text, ai_model, confidence, needs_review, totals (json), items (json, max 200 KB) | none |
| water_logs | ts, local_date, ml, source | none |
| foods | name, brand, barcode, per100 (json), serving_g, serving_label, favorite, data_source | none |
| workout_plans | days (json) | owner |
| workout_sessions | started_at, ended_at, duration_s, local_date, plan_weekday, intensity, muscle_groups (json), note, est_kcal, source, status | none |
| reminders | type, enabled, config (json) | none |
| daily_insights | local_date, kind, title, body, action, model, regen_count | owner + local_date |
| notifications | title, body, kind, read (client may only change `read`) | none |

Indexes beyond unique ones: `(owner, updated, id)` on every collection to serve the pull cursor, and `(owner, local_date)` where `local_date` exists.

Field validation (server side): numbers have min and max (steps 0..200000, kcal 0..10000 per item, weight 20..400 kg, height 80..260 cm, ml 0..5000 per log), text max lengths (title 120, raw_text 1000, note 1000), select fields use the enums above.

### API rules (all synced collections)

```
listRule   : @request.auth.id != "" && owner = @request.auth.id
viewRule   : @request.auth.id != "" && owner = @request.auth.id
createRule : @request.auth.id != "" && @request.body.owner = @request.auth.id
updateRule : @request.auth.id != "" && owner = @request.auth.id && (@request.body.owner:isset = false || @request.body.owner = @request.auth.id)
deleteRule : @request.auth.id != "" && owner = @request.auth.id
```

`notifications`: list and view as above, create and delete null (superuser or hooks only), update allowed only when the body contains no field except `read` (use `@request.body.title:isset = false && @request.body.body:isset = false && @request.body.kind:isset = false`).

`users` (auth collection): `createRule` null (signup closed), `listRule` and `viewRule` limited to `id = @request.auth.id`, `updateRule` `id = @request.auth.id`, `deleteRule` `id = @request.auth.id`. Password minimum length 12. Email visibility off. Identity field email only.

Settings applied by migration or documented manual step: batch API enabled (max requests 50, max body 2 MB), rate limits on (auth endpoints strict), trusted proxy header configured (docs/backend-deploy.md).

### Migration skeleton (verify against the pocketbase.io docs for the pinned version)

```js
/// <reference path="../pb_data/types.d.ts" />
migrate((app) => {
  const users = app.findCollectionByNameOrId("users")
  const ownerRule = "@request.auth.id != '' && owner = @request.auth.id"
  const c = new Collection({
    type: "base",
    name: "step_days",
    listRule: ownerRule,
    viewRule: ownerRule,
    createRule: "@request.auth.id != '' && @request.body.owner = @request.auth.id",
    updateRule: ownerRule + " && (@request.body.owner:isset = false || @request.body.owner = @request.auth.id)",
    deleteRule: ownerRule,
    fields: [
      { type: "relation", name: "owner", required: true, collectionId: users.id, maxSelect: 1, cascadeDelete: true },
      { type: "number", name: "client_updated", required: true },
      { type: "bool", name: "deleted" },
      { type: "text", name: "local_date", required: true, pattern: "^\\d{4}-\\d{2}-\\d{2}$" },
      { type: "number", name: "steps", min: 0, max: 200000, onlyInt: true },
      { type: "number", name: "distance_m", min: 0 },
      { type: "number", name: "active_kcal", min: 0 },
      { type: "select", name: "source", maxSelect: 1, values: ["hc", "sensor", "manual"] },
      { type: "number", name: "goal_at_time", min: 0 },
      { type: "autodate", name: "created", onCreate: true },
      { type: "autodate", name: "updated", onCreate: true, onUpdate: true },
    ],
    indexes: [
      "CREATE UNIQUE INDEX idx_step_days_owner_date ON step_days (owner, local_date)",
      "CREATE INDEX idx_step_days_cursor ON step_days (owner, updated, id)",
    ],
  })
  app.save(c)
}, (app) => {
  app.delete(app.findCollectionByNameOrId("step_days"))
})
```

### Hooks (server/pb_hooks, JS)

- `owner_force.pb.js`: on record create request for synced collections set `owner` to the authenticated user id (defense in depth beyond the rule).
- `tombstone_purge.pb.js`: daily cron deletes records with `deleted = true` older than 90 days.
- `weekly_report.pb.js` (optional, P9): daily cron writes a weekly summary into `notifications`.

## 4. Sync cursor and queries

Push: `POST /api/batch` with up to 50 requests of `PUT /api/collections/<name>/records` (upsert) with `id`, `owner` and fields. Confirm the exact batch and upsert request shape in the PocketBase docs for the pinned version.

Pull per collection:
```
GET /api/collections/<name>/records
  ?perPage=200&sort=updated,id&skipTotal=1
  &filter=(updated>"<cursor_updated>" || (updated="<cursor_updated>" && id>"<cursor_id>"))
```
Store the last record's `updated` and `id` as the new cursor. Escape quotes in filter values. Initial cursor is empty (omit filter).

## 5. DataStore keys (local settings, not in Room)

Appearance: theme_mode (system|light|dark), dynamic_color, seed_color, font_family, surface_style (material|frosted|liquid), pure_black, motion (full|reduced), icon_variant.
Units and app: units, app_lock_enabled, lock_timeout_s, onboarding_done.
AI (non-secret): ai_protocol (openai|anthropic), ai_base_url, ai_model, ai_consent_hosts (set), allow_http_hosts (set), ai_daily_cap.
Server: server_url, last_user_email.
Health: hc_changes_token, sensor_baseline, sensor_baseline_boot_id.
Notifications: per-channel enabled flags and schedules (mirrored to the reminder table for sync).
Secrets (SecretStore, not DataStore plaintext): ai_api_key, pb_token, db_passphrase_wrapped.

## 6. Enumerations

MuscleGroup: chest, back, lats, traps, lower_back, shoulders, biceps, triceps, forearms, abs, obliques, glutes, quads, hamstrings, calves, hip_flexors, full_body, cardio.
Intensity: light, moderate, hard.
MealType: breakfast, lunch, dinner, snack, unknown.
ActivityLevel: sedentary, light, moderate, very_active.
Goal: lose, maintain, gain. Experience: beginner, intermediate, advanced.
NutrientCatalog keys and units: docs/nutrition-science.md section 6.

## 7. Additions for sleep, habits, prefs and accounts

Room (S = synced):
- sleep_session (S): id, start_at, end_at, local_date (wake date), tz, source (hc|manual), stages_json (nullable list of {stage, start, end}), duration_s, awake_s, is_nap, score (nullable cache), hidden (manual duplicate of an HC night), note.
- mood_checkin (S): id, ts, local_date, slot (morning|evening), mood (1..5), energy (1..5), tags_json.
- sticker_unlock (S): id, sticker_key, unlocked_at, local_date.
- user_prefs (S, one row): prefs_json containing appearance (theme pack, accent, font, surface style, calm mode, motion, pure black, companion, icon look), today_layout (ordered card ids and hidden ids), pill_config (mode, single_metric, slots [{from, to, metric}], enabled, hide_on_lock), notification_prefs (rules enabled, budget, quiet hours, water glass size). No secrets. Max 20 KB.
- streak_state (L, derived and recomputable): type, current, best, grace_used_on.
- profile additions: sleep_goal_min (default 480), bedtime_target (nullable), wake_target (nullable), display_name.

PocketBase:
- `sleep_sessions`, `mood_checkins`, `sticker_unlocks`, `user_prefs` follow the common fields and owner rules in section 3. `user_prefs` has a unique index on owner.
- `users` auth collection gains `google_sub` (text, unique index when not empty) and `display_name`. Signup remains closed by rule; the Google hook creates users at the application level according to `SIGNUP_MODE`.
- Restore order on a new install: users and profiles, user_prefs, step_days, sleep_sessions, workout_plans and sessions, meals, water_logs, foods, mood_checkins, sticker_unlocks, reminders, daily_insights, notifications.
