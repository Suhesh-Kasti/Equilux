# Android 16 Live Updates / promoted ongoing notifications (verified 2026-12-15)

## Phone support

- OnePlus Nord CE 4 runs Android 16 (API 36). That is the Tier A platform target (Android 16+).
- Tier A is still conditional: the user controls a per-app Live Updates switch in system settings, and OEMs (OxygenOS Live Alerts) may enforce extra criteria. Check at runtime, never assume.

## Manifest and channel

- Declare `android.permission.POST_PROMOTED_NOTIFICATIONS` (normal, install-time permission; not a runtime dialog). The user toggles the feature in system settings.
- Notification channel must not have `IMPORTANCE_MIN`.
- Notification requirements: standard style (BigTextStyle, CallStyle, ProgressStyle or MetricStyle), `setOngoing(true)`, `contentTitle` set, no customContentView/RemoteViews, not a group summary, not colorized.

## Platform API names (API 36)

- `Notification.Builder.setRequestPromotedOngoing(true)` or extra `Notification.EXTRA_REQUEST_PROMOTED_ONGOING`.
- `Notification.Builder.setShortCriticalText(String)` for the status-bar chip (short text; chip max width 96 dp).
- `Notification.Builder.setStyle(Notification.ProgressStyle)`; `Notification.MetricStyle` also qualifies.
- `Notification.hasPromotableCharacteristics()` checks structure only.
- `NotificationManager.canPostPromotedNotifications()` checks permission plus user switch.
- `Notification.FLAG_PROMOTED_ONGOING` on the posted notification tells whether the system actually promoted it.
- `Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS` with `Settings.EXTRA_APP_PACKAGE` opens the system toggle screen (catch ActivityNotFoundException).
- `setUsesChronometer(true)` / `setWhen(startedAt)` (workout timer chip).

## AndroidX compat wrappers (verified in androidx.core 1.19.1 class files)

- `NotificationCompat.Builder.setRequestPromotedOngoing(boolean)`
- `NotificationCompat.Builder.setShortCriticalText(String)` (or `addExtras` with EXTRA_REQUEST_PROMOTED_ONGOING)
- `NotificationManagerCompat.canPostPromotedNotifications()` (core 1.17.0+)
- Use NotificationCompat.Builder for both tiers; platform-only calls guarded by Build.VERSION.SDK_INT >= 36.

## Usage criteria and gotchas

- Google's usage criteria: Live Updates are for ongoing, user-initiated, time-sensitive activities with a distinct start and end (navigation, ride, call, workout). Ambient information and quick-access shortcuts are listed as inappropriate.
- Consequence: an all-day steps/water pill may not be promoted. Tier A must mean "request promotion"; detect `FLAG_PROMOTED_ONGOING`. If not promoted, the notification still posts as a standard ongoing notification (same as Tier B). Settings should show the actual active state, not promise a chip.
- Users can dismiss or demote a promoted notification. Do not repost a dismissed Live Update; use `setDeleteIntent` to detect dismissal.
- Throttle updates; the spec caps at one update per 5 minutes for step changes and instant for user actions. Never animate or update the notification every minute without new data.
- Small icon must be a monochrome vector.
- P8 should test: `NotificationManagerCompat.canPostPromotedNotifications()`, post with request promotion, check `FLAG_PROMOTED_ONGOING` in `adb shell dumpsys notification`, test system settings toggle off and on.

## Sources

- https://developer.android.com/develop/ui/views/notifications/live-update
- https://developer.android.com/reference/android/app/Notification
- https://developer.android.com/reference/android/app/NotificationManager
- https://developer.android.com/reference/android/provider/Settings#ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS
- androidx.core 1.19.1 AAR inspected with javap
