# Sleep, mood, streaks, stickers, recap and Today cards

All numbers are heuristics. Label sleep score and sleep balance "Estimated". Informational, not medical advice. No emoji anywhere; faces and rewards are drawn icons.

## 1. Data sources

- Health Connect `SleepSessionRecord` (permission READ_SLEEP) with stages when present: awake, light, deep, REM, sleeping (unspecified), out of bed. Read after the morning planner (docs/live-and-smart-notifications.md) and on app open.
- Manual: bedtime and wake time pickers, or "Going to sleep" and "I am awake" buttons that store timestamps (survive process death, same approach as the workout timer). Manual sessions are marked `source = manual`.
- If both exist for the same night, prefer Health Connect and keep the manual one hidden (not deleted).

## 2. Attribution and cleaning

- A night belongs to the local date of the wake-up (end time).
- Merge sessions with gaps under 30 minutes.
- Nap: duration under 90 minutes and start between 09:00 and 20:00. Naps are listed separately and excluded from the night total.
- Ignore sessions under 20 minutes. Clamp total sleep to 0 to 16 hours. Time in bed = end minus start.
- Time zone: store the zone id at log time and compute with it.

## 3. Sleep score (0 to 100, rounded half up)

```
duration (0..50): total <= goal           -> 50 * total / goal
                  goal < total <= goal+1.5h -> 50
                  total > goal+1.5h        -> max(35, 50 - 5 * hoursBeyond(goal+1.5h))
consistency (0..30): needs bedtimes from at least 4 of the last 7 nights, else 20
                  sd = standard deviation of bedtime in minutes (wrap past midnight)
                  sd <= 30 -> 30 ; sd >= 120 -> 0 ; linear between
continuity (0..20): stages known -> awakeShare = awake / timeInBed
                  awakeShare <= 5% -> 20 ; >= 25% -> 0 ; linear between
                  stages unknown -> 14
score = duration + consistency + continuity
```
Bands: 85 and up "Restful", 70 to 84 "Good", 50 to 69 "Okay", below 50 "Short on rest". Use kind wording ("Short on rest last night"), never alarming.

## 4. Goal and balance

- Sleep goal default 8 h, adjustable 5 to 10 h (vertical gradient slider). Bedtime and wake targets are optional.
- Sleep balance (7 days) = sum of max(0, goal - total) over the last 7 nights. Show as "about 3 h short this week" with a calm color, never red.
- Wind-down reminder is optional, 45 minutes before the target bedtime (smart notification rules).

## 5. Mood and energy check-in (optional, flag mood_checkin)

- One tap per slot (morning, evening), five animated drawn faces for mood and a five-step energy scale, optional tags chosen from icon chips.
- Stored locally and synced. Never sent to the AI.
- Recap insights only after at least 14 check-ins and use association wording ("tends to", "on days with").

## 6. Streaks, stickers, recap, Today cards

Streaks (a day counts when the goal is met): steps, planned workouts (rest days skipped), water, sleep goal, any meal logged. One automatic grace day per 7 days (shown as a small shield icon). No streaks or badges for calorie deficits or eating less.

Stickers (animated layered icons, unlocked once, shown in a sticker book):
- First steps goal, 7-day steps streak, 30-day steps streak, 100k steps in a week
- First workout, 4 workouts in a week, 12-week training streak
- First water goal, 7 days of water goal
- First sleep log, 5 nights near your bedtime, 7 restful nights
- First meal logged, first barcode scan, first AI-assisted log
- First week completed, 30 days with the app

Weekly recap (Sunday evening, local only): cards for Move, Fuel, Rest, Win of the week, and one gentle suggestion. Win of the week picks the most positive stat deterministically. Wording uses ranges and "about".

Today cards (ids): steps, fuel, water, plan, sleep, insight, mood, streaks, recap, balance. Default visible: steps, fuel, water, plan, sleep, insight (water shares a row with fuel). Layout stored in `user_prefs`. Calm layout shows steps, fuel, water, plan, sleep only.

## 7. Golden test cases (exact)

| Case | Input | Expected score |
|---|---|---|
| Typical night | goal 8 h, slept 7.5 h, bedtime sd 20 min, awake share 8% | 46.875 + 30 + 17 = 93.875 -> 94 |
| Short, no stages | goal 8 h, slept 6 h, sd 60 min, stages unknown | 37.5 + 20 + 14 = 71.5 -> 72 |
| Oversleep | goal 8 h, slept 10.5 h, sd 30 min, awake share 5% | 45 + 30 + 20 = 95 |
| Too few nights | 3 nights of bedtimes | consistency = 20 |
| Nap rule | 80 min session starting 14:00 | nap, excluded from night total |
| Merge | sessions 23:00 to 02:00 and 02:20 to 06:30 | one session, 7 h 30 min total span |
