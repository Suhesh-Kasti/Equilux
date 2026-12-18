# Design system: Equilux

Goal: beautiful, calm and modern, iPhone-like in polish, soft and cute without being childish, never cluttered. Material You is the base. Pastel is the default mood. Frosted and liquid glass are optional surface styles. Everything is token-driven so Settings changes apply instantly. No emoji anywhere: use icons, and animated icons where they add meaning.

## 0. Reference direction (translation of the inspiration screenshots)

Source: nine screenshots of another app, stored in docs/reference/ for the human. The agent cannot see images, so this section is the authoritative translation. Take principles, not pixels. Do not copy that app's name, copy, photos or illustrations.

Adopt:
- Paper-light backgrounds, white cards, deep ink text, one bright accent for the primary button, progress and badges. Everything else is neutral or pastel.
- Pills everywhere: filter chips (selected = ink fill with light text, unselected = soft grey fill), badges, count chips, primary buttons (full width, 56 dp, accent fill, ink text, soft accent-colored glow).
- Large rounded cards (24 to 32 dp) with wide soft shadows. Hero cards that overlap the section above them for depth. Image-style cards with a bottom scrim, white title and small pill chips in the corners (metric chip top-left, progress badge top-right with a bolt icon).
- Bold, tight headlines (32 to 40 sp), one clear question or statement per onboarding screen, grey sub-line. A single accent-colored word in a headline is allowed on onboarding and empty states only, once per screen.
- iOS feel: large titles that collapse on scroll, grouped inset lists in Settings, bottom sheets with a grabber and detents, segmented controls, wheel pickers, haptic ticks, spring physics, 20 dp margins.
- Raised center action: a dark ink circle with an accent plus, floating over the tab bar edge with a soft shadow. This is Quick Log.
- Pastel tile trays: rounded white tray holding tiles in lavender, peach, butter, mint, sky and blush, each with an icon and a label. Used for Quick Log options and quick settings.
- Onboarding patterns: thin step bar with "Setup" left and "Step 2 of 5" right, a wheel picker with a giant live number and a small pill underneath, a vertical gradient meter slider with a value bubble, floating chips that settle into a jar as you pick.
- Weekly recap as a scrapbook: tilted cards, tape strips, a handwritten accent line, a stamp (parking lot polish, see section 14).

Mapping:

| Reference element | Equilux use |
|---|---|
| Category pill row | Range chips (Day, Week, Month), meal filters |
| Event card with thumbnail, chip and counts | Meal card, workout card, sleep card |
| Hero image card with corner chips and a percent badge | Today's plan card with muscle chip and a "82% of goal" bolt badge |
| Tab bar with raised plus | Quick Log |
| Attachment tray with pastel tiles | Quick Log options: Text, Scan, Water, Manual |
| Wheel picker with giant age number | Birthday picker: "You are 28 years strong" |
| Vertical gradient slider with value bubble | Daily step goal, water goal, sleep goal |
| Floating chips into a jar | Pick your focus areas and muscle groups in onboarding |
| Step bar | Onboarding progress |
| Primary pill plus outline pill | Primary and secondary actions in sheets |

## 1. Principles

1. One memorable thing per screen: a ring, a water drop, a big number. Everything else is quiet.
2. Calm by default, delightful on demand. Progressive disclosure: advanced detail sits one tap deeper. Today shows at most 5 cards by default.
3. Whitespace is a feature: 20 dp margins, 24 to 32 dp between sections.
4. Numbers first: big, tabular, high contrast. Small calm labels in sentence case.
5. Motion explains change. Animate what the user just did. Only the ambient background loops continuously.
6. Glass only where it earns its cost: bars, sheets, the Quick Log button, the pill preview.
7. Meaning by color is consistent. Data colors do not change with the accent.
8. Kind tone. Never red-shame. "Over" is warm amber, never alarm red.
9. Cute is optional: companion, stickers and playful motion can be turned down to Calm mode in one switch.

## 2. Color: pastel-led, deep where it matters

Recommendation (applied): pastel surfaces and containers with a deeper accent and deep ink for anything that must be read or tapped. Pure pastel text, buttons or chart lines fail contrast and look washed out; pastel fills with deep strokes look modern and still read well. The earlier saturated palette survives as the "Vivid" theme pack.

Implementation: Material 3 `ColorScheme` from a seed via MaterialKolor (or wallpaper via dynamic color). Overrides: background tone 98, cards white (dark: tone 12), containers tone 94 to 92, chips neutral 94. Pure black option for AMOLED.

Theme packs (seed, mood):

| Pack | Seed | Mood |
|---|---|---|
| Cloud (default) | #9C8CFF | lilac, airy |
| Peach | #FF9E80 | warm, friendly |
| Mint | #5FD3B0 | fresh |
| Butter | #FFC21A | sunny (closest to the reference) |
| Sky | #6CB6FF | clean |
| Rose | #FF7DAB | soft, cute |
| Midnight | #6E7BFF | dark-first, glowy |
| Mono | #6B7280 | quiet grayscale |
| Dynamic | wallpaper | Material You |
| Custom | HSV picker | any |

Neutrals (light / dark): ink #1B1B2F / #F4F4FA, secondary text #6B6F80 / #A3A7B8, hairline #E9E9F0 / #2A2D3A, card #FFFFFF / #181A24, background tinted by the seed (tone 98 / tone 6).
On-accent text is ink or white, whichever passes 4.5:1 (computed, never hardcoded).

Data colors: pastel fill (containers, tiles, bar backgrounds) plus deep color (strokes, icons, numbers):

| Meaning | Fill light | Deep light | Deep dark (fill = deep at 20 percent) |
|---|---|---|---|
| Protein | #ECE6FF | #5B47D6 | #A99BFF |
| Carbs | #FFF3C9 | #A87A00 | #FFD266 |
| Fat | #FFE3EE | #D1457C | #FF8FB8 |
| Fiber | #DDF6EA | #1E8F63 | #6FE0B0 |
| Water | #DFEFFF | #2A74C9 | #7CC0FF |
| Calories | #FFE6DC | #D9602F | #FF9C70 |
| Gym | #F1E3FB | #7B3FB3 | #C795F2 |
| Sleep | #E3E7FF | #4B5BD6 | #93A0FF |
| Steps | accent container | accent | accent |
| Gentle warning (over target) | #FFF0D6 | #C77700 | #FFB84D |
| Positive | #DDF6EA | #1E8F63 | #6FE0B0 |

Rules: pastel never carries text smaller than 18 sp unless the text is ink. Gradients stay inside one hue family (max 12 percent lightness change). The Design lab verifies contrast for every pack in light and dark.

## 3. Typography

- Bundled variable fonts (SIL OFL) in `core/design/src/main/res/font/`, licenses in `licenses/`. Fetch from the google/fonts repository.
- Options: Inter (default, closest to the iOS system look), Poppins (bold geometric), Nunito (soft rounded, cute), Quicksand (round and light), DM Sans, Manrope, Outfit, Plus Jakarta Sans, Sora, Lora (serif).
- One family for the whole app, chosen in Settings. Weight axis via `FontVariation.weight`.
- Scale (sp / line / weight): Display L 57/64/700, Display M 45/52/700, Headline L 34/40/700, Headline M 28/36/650, Title L 22/28/600, Title M 16/24/600, Body L 16/24/400, Body M 14/20/400, Label L 14/20/600, Label M 12/16/600.
- Stat numerals use tabular figures (`fontFeatureSettings = "tnum"`) so digits do not jitter while counting.
- No all-caps labels. Large titles collapse on scroll (iOS style). Supports 200 percent font scale.

## 4. Shape, spacing, elevation

- 4 dp grid. Margins 20 dp. Card padding 16 to 20 dp. Section gap 28 dp. Touch targets at least 48 dp.
- Radii: XS 8, S 12, M 16, L 24, XL 32, Pill full. Hero cards L or XL, chips and buttons Pill, sheets XL top corners. Optional continuous (squircle) corners via the Kyant0 shapes library, falling back to `RoundedCornerShape`.
- Shadows are two-layer, tinted by the surface hue: ambient 24 dp blur at 8 percent plus key 8 dp blur at 12 percent. No black shadows on dark surfaces; use a faint light rim instead.
- Primary buttons get a soft accent glow (blur 20 dp, offset y 8 dp, 30 percent accent), drawn once with `drawBehind`.
- Icons: Material Symbols Rounded, weight 500, filled variant when selected. Import individual vectors; do not add the heavy extended icons library.

## 5. Surface styles (user setting)

`SurfaceStyle = Material | Frosted | Liquid`. Components read `LocalSurfaceStyle`; they never branch on API level.

| Style | Look | Tech |
|---|---|---|
| Material (default) | Clean tonal pastel cards | M3 surfaces |
| Frosted | Apple-like translucent blur on bars, sheets and the Quick Log button | Kyant0 backdrop blur layer, tint, edge highlight |
| Liquid | Frosted plus lens refraction and a bright rim | Kyant0 backdrop lens and refraction (AGSL, API 33+) |

Glass recipe (Frosted): blur 24 dp light, 32 dp dark, tint 55 to 70 percent, saturation 1.2, 1 dp edge gradient (white 35 percent to 5 percent). Liquid adds a 12 to 20 dp refraction edge on small surfaces only (button, bar, pill preview). Where glass is allowed: bottom bar, top bar after scroll, bottom sheets, dialogs, Quick Log button, workout timer pill, live pill preview. Everything else uses translucent flat fills with no per-surface blur.

Cost control (hard rules):
- At most 3 blurred surfaces visible at once, sharing one `LayerBackdrop` captured from the screen content. No nested backdrops. No animated blur radius (animate alpha and translation).
- Auto-downgrade Liquid to Frosted to Material when battery saver is on, thermal status is moderate or worse, the device is low RAM, or benchmarks fail. Settings shows a one-line reason.
- Glass needs something behind it: the ambient background (section 6) and card content provide it.

## 6. Ambient background

Three or four soft pastel blobs derived from the theme (hue shifts of 20 to 40 degrees) drawn on one canvas layer behind content, drifting on a 40 to 60 second loop with one infinite transition. Static in Calm mode, reduce motion, battery saver or background. Intensity: Material 6 percent, glass 14 percent.

## 7. Layered 3D scenes (each layer animates independently)

A `LayerScene` is a stack of 3 to 6 vector layers with depth. Each layer has its own transform (offset, rotation, scale, alpha) and its own animation, so objects feel dimensional and alive.

```
LayerScene(state = rememberLayerSceneState()) {
    layer(id = "shadow",    depth = 0.0f, idle = Breathe(amp = 0.02f, period = 3200))
    layer(id = "body",      depth = 0.5f, idle = Float(amp = 3.dp, period = 2600))
    layer(id = "highlight", depth = 0.8f, idle = Shimmer(period = 4200))
    layer(id = "sparkle",   depth = 1.0f, reacts = setOf(Trigger.Success))
}
```

Inputs: gyroscope tilt (layer offset = tilt x depth), touch drag tilt, idle loops with per-layer phase offsets, and event triggers (spring kicks: Tap, Success, Add, Complete, Error).
Rules:
- All layer transforms are read inside `graphicsLayer {}` or draw lambdas from one shared scene state driven by a single `withFrameNanos` loop, so animation causes no recomposition.
- At most 6 layers per scene and 3 animating scenes on screen. Pause when off screen (lifecycle and visibility) and in Calm mode or reduce motion (static pose with a subtle press response).
- Scenes are code-defined vector layers (Compose `Path`, `Brush`, shapes), tinted from the theme. No external asset licenses, tiny size.
- Gyroscope listener at `SENSOR_DELAY_GAME` only while a scene is visible, low-pass filtered, tilt limited to 6 degrees.

Scene catalog: water drop (splash on add), flame (streak, flicker), moon and stars (sleep, twinkle), sun (morning, slow rays), shoe (steps), dumbbell (train), heart, sparkle star (achievement), the Equilux mark (a circle split into a light half and a dark half with a sun and moon layer, used in icon, splash and onboarding), and the companion.

## 8. Animated icons (instead of emoji)

- Every tab icon animates on select (stroke draw or morph, 250 to 300 ms, spring). Quick Log plus rotates to a close icon when open.
- Key moments use layered animated icons: add water (drop fills and ripples), goal reached (check draws on, sparkles burst), workout finished (dumbbell settles), sleep logged (moon eyelid closes).
- Mood check-in uses five animated face icons (drawn faces, not emoji) that smile or droop with a spring.
- Implementation: `EqIcon` (static Symbols), `AnimatedEqIcon` (Compose `Path` plus `PathMeasure` for stroke draw, spring transforms per layer), `LayerScene` for large ones. Android 12+ splash screen uses an animated vector drawable of the Equilux mark (under 1000 ms).
- Rule: no emoji characters in any string, notification, AI output or doc. Notifications use monochrome vector small icons.

## 9. Motion tokens and patterns

| Token | Spec | Use |
|---|---|---|
| snappy | spring damping 0.85, stiffness 700 | press, chips, toggles |
| smooth | spring damping 1.0, stiffness 300 | cards, sheets, layout |
| bouncy | spring damping 0.65, stiffness 400 | goal reached, water add |
| fadeShort | tween 150 ms | alpha |
| emphasized | tween 400 ms, emphasized decelerate | enter transitions |
| ringFill | tween 900 ms, once per day per screen | ring first appearance |

Patterns: shared-axis tab transitions, shared-element card to detail, predictive back, `animateItem` for list changes (enter animation only for new items), spring counters with fixed-width digits, sheets that settle with a spring, haptics (Confirm on save, Reject on error, SegmentTick on pickers). Reduce motion or Calm mode swaps springs for 120 ms fades and stops ambient and scene loops.
Quality bar: no dropped frames at 120 Hz (8.3 ms budget) in the benchmarks; no flicker, layout jump, double animation or first-frame flash; reserve sizes so nothing shifts after load.

## 10. Components (core/design/components)

`EqScaffold`, `GlassBottomBar` with raised `QuickLogButton`, `EqTopBar` (large title), `EqCard` (hero, standard, flat), `PillChip`, `SegmentedControl`, `RingGauge`, `MultiRing`, `MacroBars`, `NutrientRow`, `WaterGlass`, `StatNumber`, `CalendarMonth`, `DayCell`, `MuscleChip`, `WeekStrip`, `EqBottomSheet` (grabber, detents), `EqDialog`, `GroupedList` (iOS inset sections), `SettingRow`, `WheelPicker`, `VerticalGradientSlider`, `ProgressStepBar`, `GoalBadge`, `PastelTile` and `TileTray`, `HeroImageCard`, `AccentPicker`, `FontPreviewRow`, `IconLookPicker`, `InsightCard`, `EstimateBadge`, `EmptyState`, `SyncChip`, `LayerScene`, `AnimatedEqIcon`, `Companion`, `StickerBadge`, `PillPreview`.
A debug-only Design lab shows every component in all surface styles, light and dark, all theme packs, and 200 percent font scale. It is the visual QA surface at each gate.

## 11. Screens

Tab bar: Today, Move | Quick Log | Fuel, Train. Settings opens from the avatar on Today. Sleep lives under Move (segmented control Steps | Sleep) and as a Today card.

### Today (customizable, max 5 cards by default)
```
  Good evening            [avatar]       (large title collapses)
  ( Steps ring, big number )  goal badge
  [ Fuel: 1,420 kcal, macro chips ]  [ Water: drop with level ]
  [ Plan: Legs and chest   Start ]   hero card with corner chips
  [ Sleep: 7h 20m, score ]
  [ Insight of the day ]
```
Other cards (hidden by default, add from Edit Today): Mood check-in, Streaks, Weekly recap, Balance. Edit mode: drag to reorder, toggle visibility. Calm layout hides delight cards.

### Move
Segmented Steps | Sleep. Steps: big ring, hourly bars, month calendar (rings per day, workout dot, sleep moon dot), day detail sheet. Sleep: last night card with stages bar (if available), score, 7-day bars, sleep balance, goal slider.

### Fuel (key screen)
Calorie ring, macro bars with pastel fills, fat breakdown, water drop, meals as cards (thumbnail from barcode image when available, meal type chip, kcal and macro chips), micronutrients collapsible, insight of the day at the bottom. Swipe to edit or delete.

### Quick Log sheet (glass in Frosted and Liquid)
Pastel tile tray: Text, Scan, Water, Manual. Text opens a field with recent and favorite chips. After parsing, a review sheet lists items with gram steppers and an "Looks right" primary pill.

### Train
Week strip with muscle dots, today hero card with Start, running timer pill (glass), plan editor with muscle chips, history, muscle frequency view.

### Balance
Intake vs burn, estimated fat and lean change with EstimateBadge and a "How this is estimated" sheet, weight trend.

### Settings (grouped inset lists)
Profile and goals, Appearance (theme pack, accent, surface style, font, icon look, Calm mode, motion, pure black, companion), Live pill and notifications (pill content picker with time slots, reminders, quiet hours), AI, Sync and account (Google), Privacy and security, About. Appearance rows preview live.

### Onboarding (5 short steps, then done)
Thin step bar. 1 What should we call you (name, big input). 2 Birthday wheel picker with a giant live number and a pill "years strong" (18+ enforced kindly). 3 Height and weight with large steppers or wheels. 4 Goal and pace as three tall cards, then daily targets with the vertical gradient slider for steps. 5 Pick your look: theme pack grid with live preview, then permissions explained one at a time. Finish with the targets reveal. "Restore with Google" is available on the first screen for returning users.

## 12. Personalization

- Theme pack, accent, dynamic color, font, surface style, Calm mode, motion, pure black, companion on/off and style, Today layout, live pill content, launcher icon look. All stored in DataStore, applied through one StateFlow at the root, synced in `user_prefs`.
- Launcher icon looks (at least 8): Daybreak, Twilight, Mint Dew, Rose Quartz, Butter, Sky, Midnight, Mono. Each is an adaptive icon with three layers (pastel gradient background, split-circle Equilux mark, small highlight) and a monochrome layer for themed icons. One `activity-alias` per look; MainActivity has no launcher filter. Switch with `PackageManager.setComponentEnabledSetting(..., DONT_KILL_APP)`: enable the new alias first, then disable the old one. The picker shows each icon looking tilted and layered. Warn that some launchers need a few seconds to refresh.

## 13. Companion and delight (optional, tasteful)

- Companion "Kamini" (name editable in Settings, default Kamini): a small layered blob character (body, cheeks, eyes that blink, mouth states) on Today and in empty states. Reacts to events: water added (drinks), goal reached (hops), sleeping hours (sleepy at night), idle (breathes, blinks). Styles: Blob, Cloud, Moon. Off in Calm mode. Never scolds.
- Stickers: collectible animated badges (layered icons) for steps goals, workout streaks, water goals, sleep consistency, first week, first scan. Never for eating less. See docs/sleep-and-habits.md.
- Celebrations are small bursts of layered shapes and sparkle icons (no emoji), once per goal per day.
- Rule: at most one unprompted delight per session; everything else is user-triggered. Calm mode disables all of it.

## 14. Weekly recap (optional polish)

Sunday evening, 4 tilted pastel cards: Move, Fuel, Rest, Win of the week, plus one gentle suggestion. Tape strip and stamp decorations as vector layers, a handwritten accent font only for the one-line caption. Rendered locally, optional share as an image.

## 15. Copy and tone

Sentence case, plain verbs, consistent action names (Save meal, Start workout, Sync now). Encouraging, factual, never shaming ("320 kcal under your target", "Higher than usual today"). Estimates always say "Estimated". Errors say what happened and what to do. Empty states invite one action. No emoji. Health content links to a short informational-not-medical-advice note.

## 16. Accessibility

Labels and roles on every control, text summaries for rings and charts, 48 dp targets, AA contrast in every pack, color never the only signal, font scaling to 200 percent, reduce motion and Calm mode honored, no flashing above 3 Hz.

## 17. Visual performance rules

- Animated values read in `graphicsLayer {}` or `drawBehind {}`. Prebuild `Path`, `Brush`, text styles with `remember` and `drawWithCache`.
- Static art as vector or small WebP at the needed size. No decoding on the main thread.
- At most 2 infinite animations at once (ambient plus one scene). Layer scenes pause off screen.
- Baseline profile covers cold start, tab switch, Quick Log sheet and Settings so first-use animations are smooth.
- Verify with `scripts/jank-report.sh` and macrobenchmarks in Liquid style before every gate.
