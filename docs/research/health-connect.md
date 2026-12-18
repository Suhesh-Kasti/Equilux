# Health Connect (verified 2026-12-15)

## Version and platform behavior

- Pin `androidx.health.connect:connect-client:1.1.0` (stable). 1.1.0 requires compileSdk 36 and AGP 8.9.1+. Latest is 1.2.0-alpha06 (alpha, not allowed by AGP section 8).
- Android 14+ (API 34+): Health Connect is a framework module; no separate install. Phone is Android 16 (API 36), so framework module.
- Android 13 (API 33): requires the Health Connect app from Play (`com.google.android.apps.healthdata`); add `<queries><package android:name="com.google.android.apps.healthdata"/></queries>`.
- SDK supports API 26+, Health Connect app supports API 28+.

## Manifest (P4)

- Permissions (exact names from docs/security.md section 5):
  `android.permission.health.READ_STEPS`, `READ_DISTANCE`, `READ_ACTIVE_CALORIES_BURNED`,
  `READ_SLEEP`, `READ_WEIGHT`, `READ_HEIGHT`, `READ_HEALTH_DATA_IN_BACKGROUND`,
  `READ_HEALTH_DATA_HISTORY`.
- Rationale activity exported=true with `<action android:name="androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE"/>`.
- Android 14+ alias `ViewPermissionUsageActivity`, exported=true, `android:permission="android.permission.START_VIEW_PERMISSION_USAGE"`, target rationale activity, filter ACTION_VIEW_PERMISSION_USAGE + category HEALTH_PERMISSIONS.

## APIs

- `HealthConnectClient.getSdkStatus(context)` returns `SDK_AVAILABLE`, `SDK_UNAVAILABLE`, `SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED`.
- `HealthConnectClient.getOrCreate(context)`.
- Permissions: `PermissionController.createRequestPermissionResultContract()` (ActivityResultContract), `client.permissionController.getGrantedPermissions()`. Handle partial grants; re-check on every resume.
- Background read: request `READ_HEALTH_DATA_IN_BACKGROUND`; check `client.features.getFeatureStatus(HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_IN_BACKGROUND) == FEATURE_STATUS_AVAILABLE`. Not available on Android 13 and lower even with APK.
- Daily totals: `client.aggregateGroupByPeriod(AggregateGroupByPeriodRequest(metrics = setOf(StepsRecord.COUNT_TOTAL, DistanceRecord.DISTANCE_TOTAL, ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL), timeRangeFilter = TimeRangeFilter.between(startLocalDateTime, endLocalDateTime), timeRangeSlicer = Period.ofDays(1)))`.
- Hourly buckets: `aggregateGroupByDuration(... timeRangeSlicer = Duration.ofHours(1))`.
- Bucket results are sparse (no bucket when no data). `result[metric] ?: 0`.
- Changes: `getChangesToken(ChangesTokenRequest(recordTypes = setOf(StepsRecord::class, ...)))`, then `getChanges(token)` loop; if token expired, drop it and re-aggregate the last 30 days.
- Single total: `aggregate(AggregateRequest(metrics, timeRangeFilter))`.

## Gotchas

- Period buckets require `LocalDateTime` bounds; `Instant` throws `IllegalStateException`. Duration buckets accept Instant or LocalDateTime.
- Health Connect dedupes Activity and Sleep data across apps using the user's app priority list; other types aggregate all sources. Never sum raw StepsRecord rows.
- Without `READ_HEALTH_DATA_HISTORY`, reads are limited to 30 days before the first permission grant; older reads error.
- Uninstalling the app revokes all permissions including history; reinstall resets the 30-day window.
- Rationale/privacy text is required for the Health Connect permission screen link.
- P4 should verify the exact changes-response property name (`changesTokenExpired` etc.) against the 1.1.0 artifact before coding.

## Sources

- https://developer.android.com/health-and-fitness/health-connect/get-started
- https://developer.android.com/health-and-fitness/health-connect/aggregate-data
- https://developer.android.com/health-and-fitness/guides/health-connect/develop/read-data
- https://developer.android.com/jetpack/androidx/releases/health-connect
