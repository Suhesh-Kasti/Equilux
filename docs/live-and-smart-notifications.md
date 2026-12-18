# Live pill, smart notifications and background strategy

Goal: useful, clean, low-battery. Everything is local and rule-based. No foreground service, no polling.

## 1. Live pill (status-bar chip and live alerts)

What the user sees: a small pill in the status bar (and an expanded live card) that shows one chosen number. The user decides what it shows in Settings, Live pill:
- Mode "One thing": a single metric all day.
- Mode "By time of day": slots, for example Morning (05:00 to 11:00) sleep hours, Day (11:00 to 17:00) steps, Evening (17:00 to 22:00) water glasses, Night (22:00 to 05:00) sleep goal or bedtime countdown. Slot times and metrics are editable.
- Metrics: steps, steps left to goal, water (glasses or ml), calories left, protein left, workout timer, sleep hours (last night), bedtime countdown, current streak, none.
- Toggle on or off, a "hide on lock screen" switch, and a preview card (glass) showing exactly what the pill will show now.

Delivery tiers (detected at runtime; Settings explains which one the phone supports):
- Tier A (Android 16, API 36 and later): promoted ongoing notification (Live Update). Request promotion on a standard `ProgressStyle` notification with `setOngoing(true)`, `setRequestPromotedOngoing(true)` and `setShortCriticalText` for the status-bar chip (a few characters, for example "6.4k", "5/8", "7h20"). Requires the `POST_PROMOTED_NOTIFICATIONS` manifest permission and the user's per-app switch. Platform check: `NotificationManager.canPostPromotedNotifications()`; verify `Notification.FLAG_PROMOTED_ONGOING` after posting. Google's usage criteria require ongoing, user-initiated, time-sensitive activity, so an all-day metric can post as a standard ongoing notification instead; treat that as Tier B behavior and show the actual state in Settings. Never repost a Live Update the user dismissed (use `setDeleteIntent`). OEM surfaces render standard promoted notifications; do not use OEM private SDKs.
- Tier B (older Android, includes Android 14 and 15): a quiet ongoing notification with title, text and progress; no status-bar pill. Same content logic.
- Tier C: pill disabled.
Check `Build.VERSION.SDK_INT` and the platform's "can post promoted notifications" API. The test phone's Android version decides what the human sees: confirm with `adb shell getprop ro.build.version.sdk`.

Content rules: one fact in the title ("6,420 steps"), one short line of context, optional progress bar to the goal, at most 3 actions (+250 ml, +500 ml, Log meal). Monochrome vector small icon, accent used only as the notification color on Tier B. No emoji.

Update policy: event-driven (a log was added, a notification action ran, the app opened, a slot boundary was reached) plus the 15-minute data refresh worker. Throttle: at most one update per 5 minutes for steps, instant for user actions. Never update more often than the data can change.

## 2. Smart notifications (rule engine, all local)

Signals: local time, pace versus plan, last log times, usual meal and workout times (median of the last 14 days, 45 minute window), quiet hours, Do Not Disturb state, battery state, and feedback (taps, actions, dismissals).

Rules (each fires at most once per window; every rule is individually switchable):
- Water: expected intake rises linearly from wake time to 21:00 toward the goal. If actual is behind by more than 300 ml and the last nudge was at least 90 minutes ago, send a short nudge with +250 and +500 actions.
- Steps: at 17:30, if under 55 percent of goal, suggest a short walk with steps left.
- Meal: if no meal is logged by the usual time plus 45 minutes, a gentle reminder with Log meal and an inline reply.
- Workout: planned today and not started by the usual workout time, a nudge with Start.
- Sleep: optional wind-down 45 minutes before target bedtime. Morning summary after wake (sleep, plan, weather-free).
- Evening recap: steps, water, calories, with the day's one win.

Adaptive behavior: three ignored nudges of a type in a row halves its frequency; using an action keeps or raises it. Never repeat identical text on consecutive days (rotate templates). Skip a nudge if the thing was just logged, if the screen is on and Equilux is in the foreground, or during DND (unless the user allows).

Budget: default maximum 5 smart notifications per day, minimum 60 minutes apart, quiet hours 22:00 to 07:00, all editable. The ongoing Today notification is separate and does not count.

## 3. Notification anatomy and actions

- Channels: Today (ongoing, low importance, silent), Reminders (default), Workout (low, chronometer), Summary (low).
- Water action: broadcast with an immutable PendingIntent to an explicit receiver, which enqueues a worker and updates the notification at once. The updated notification shows "Added 250 ml" with an Undo action for 8 seconds, then returns to normal.
- Meal inline reply: RemoteInput with a mutable PendingIntent to an explicit receiver; the worker parses with the AI (or queues offline), saves with `needs_review = true`, and the notification becomes "Logged, tap to review".
- Lock screen: private visibility, public version without numbers by default. User can show numbers.
- Taps open the exact destination (Quick Log, Fuel, Move) via explicit intents.

## 4. Background and battery strategy

Principle: do nothing in the background unless a user-visible result depends on it, and do it in the cheapest possible way.

| Need | Mechanism | Frequency |
|---|---|---|
| Steps refresh | WorkManager periodic work (Health Connect changes token, or one read of the cumulative step sensor) | 15 min minimum, constraint battery not low |
| Sleep refresh | One-shot after wake time and on app open | once per morning |
| Sync | WorkManager periodic with network constraint plus debounced foreground sync | 30 to 60 min, expedited never |
| Reminders and slot changes | Inexact alarms (`setAndAllowWhileIdle`) at planned times, one planner computes the next ones | few per day |
| Pill updates | Event-driven plus the refresh worker | see section 1 |
| Workout timer | Stored start timestamp, chronometer notification | no work while running |

Prohibited: foreground services, wake locks, exact alarms, polling loops, boot-time services, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, overlay or accessibility tricks.
Adaptive rules: battery saver on, pill refresh slows to 30 minutes and animations stop; battery under 15 percent, only user-initiated work runs; charging and on Wi-Fi, heavy work (backfill, large sync) runs; at night only the sleep summary runs.
Budgets: typical usage under 1 percent battery per day, no more than 4 wakeups per hour on average, each background run under 2 seconds of CPU. Measure after 24 hours with `adb shell dumpsys batterystats --charged <package>` and `dumpsys jobscheduler`, and log WorkManager runs in a debug-only history screen.
OxygenOS may still restrict background work. Provide a "Reliable reminders" help screen explaining how to set the app to Unrestricted in system settings. Never request the battery-optimization exemption in code.

## 5. Tests

- Unit tests for each rule's trigger and suppression conditions, the daily budget and quiet hours, adaptive frequency, slot selection for the pill, and template rotation.
- Instrumented test for each notification action, including Undo and the inline reply.
- Device checks: pill content per slot, Tier detection, lock screen content, reboot recovery, 24-hour battery measurement, Do Not Disturb behavior.
