# Nutrition and energy science

All formulas live in core:domain as pure functions with unit tests. Constants are named, documented and configurable in one file (`ScienceConstants.kt`). Do not change a number without updating this file and the golden tests in section 8. Everything here is informational, not medical advice.

## 1. Inputs and units

Profile: sex, date of birth (age in whole years), height_cm, weight_kg (latest weigh-in), activity_level, goal, weekly_rate_kg, experience.
Daily data: intake (from meals), steps, workouts (duration, intensity), water.
Sex handling: male and female use their own constants. `unspecified` uses the average of the male and female constants. The user may pick a reference set in Settings.

## 2. BMR and baseline

Mifflin-St Jeor (kcal/day):
- male: `10*kg + 6.25*cm - 5*age + 5`
- female: `10*kg + 6.25*cm - 5*age - 161`
- unspecified: `10*kg + 6.25*cm - 5*age - 78`

If body fat percent is known (optional) show Katch-McArdle as a secondary reference only: `370 + 21.6 * leanMassKg`.

Planning TDEE (used only to set targets): `BMR * factor`, factors: sedentary 1.2, light 1.375, moderate 1.55, very_active 1.725.

## 3. Targets

Calories:
- maintain: TDEE.
- lose: `TDEE - dailyDeficit`, `dailyDeficit = min(weekly_rate_kg * 7700 / 7, 0.25 * TDEE)`. Default rate 0.5 kg/week. Cap rate at 1 percent of body weight per week.
- gain: `TDEE + weekly_rate_kg * 7700 / 7`. Default 0.25 kg/week. Cap at 0.5 percent of body weight per week.
- Apply the safety floor in section 7.

Protein (g per kg of body weight, use weight at BMI 27 if BMI is above 30): lose 2.2 (higher protein, fewer carbs), maintain 1.6, gain/build muscle 2.0; add 0.2 g/kg for age 50+. Hard cap 2.2 g/kg. BMR uses age, sex, height and weight; users can override any target.
Fat: 27 percent of calories, at least 0.6 g/kg. Saturated fat limit: below 10 percent of calories. Trans fat: below 1 percent.
Carbs: remaining calories divided by 4. Keep at least 130 g: if below, lower fat toward 20 percent (not under 0.6 g/kg), then protein toward 1.6 g/kg.
Fiber: 14 g per 1000 kcal. Added sugars: limit 10 percent of calories (ideal 5 percent). Sodium: limit 2300 mg.
Water (ml): `clamp(35 * kg, 1800, 4000)`, plus 500 on days with a logged workout.
Step goal default: sedentary 6000, light 8000, moderate 10000, very_active 12000. The user sets the real goal.

Users can override calories, macros, water and steps. Overrides are stored and shown as "custom".

## 4. Daily burn and energy balance

```
baseline_kcal   = BMR * 1.2                       // resting plus everyday non-exercise movement
step_kcal       = 0.5 * weight_kg * distance_km   // net walking cost above resting
gym_kcal        = (MET - 1.0) * weight_kg * hours * activeFraction
burn_total      = baseline_kcal + step_kcal + gym_kcal
balance_kcal    = intake_kcal - burn_total
```

Step distance: `distance_km = steps * stride_m / 1000`, `stride_m = height_cm * 0.415 / 100` (male), `0.413` (female), `0.414` (unspecified). If Health Connect provides distance for the day and it is within 30 percent of the model, use Health Connect's distance.
Walking cost constant 0.5 kcal per kg per km is a net value. Running days are not modeled separately in v1. Health Connect's active calories are shown as a reference only and are not added (they would double count gym sessions).

Gym MET by intensity (rounded from the Compendium of Physical Activities resistance training values 3.5 to 6.0): light 3.0, moderate 4.5, hard 6.0. `activeFraction = 0.7` (rest between sets). The minus 1.0 removes resting energy already in the baseline.

All constants are heuristics. Every output is labeled "Estimated".

## 5. Fat and lean mass estimates

Constants: fat 7.7 kcal/g (7700 kcal/kg), lean tissue 1.8 kcal/g.

Muscle potential per day (grams): `weight_kg * 1000 * monthly_pct[experience] / 30 * sexFactor`.
`monthly_pct`: beginner 1.0 percent, intermediate 0.5 percent, advanced 0.25 percent of body weight per month. `sexFactor`: male 1.0, female 0.5, unspecified 0.75.

Factors (each 0 to 1):
- `training_factor` by qualifying resistance sessions (20 minutes or more) in the last 7 days: 0 sessions 0.05, 1 session 0.4, 2 sessions 0.8, 3 or more 1.0.
- `protein_factor = clamp(protein_g_per_kg / 1.6, 0, 1)` using the 3-day mean intake.
- `energy_factor` from balance relative to burn: surplus of 5 percent or more of burn 1.0. Within plus or minus 5 percent (maintenance): beginner 0.6, intermediate 0.3, advanced 0.1. Deficit: beginner 0.25, intermediate 0.05, advanced 0.

```
lean_gain = potential * training_factor * protein_factor * energy_factor

if balance_kcal < 0:
    deficit   = -balance_kcal
    fat_share = (protein_factor >= 0.9 && training_factor >= 0.6) ? 1.0 : 0.85
    fat_change_g  = -(deficit * fat_share) / 7.7 - (lean_gain * 1.8) / 7.7
    lean_change_g = lean_gain - (deficit * (1 - fat_share)) / 1.8
else:
    fat_change_g  = (balance_kcal - lean_gain * 1.8) / 7.7
    lean_change_g = lean_gain
```

Weekly and monthly numbers are sums of daily values. Display rules:
- Always show "Estimated" with the method sheet.
- Round fat to 10 g and lean to 5 g in the UI. Show weekly values by default (daily values are noisy).
- Weigh-ins and measurements are ground truth. Show the weight trend (exponential moving average, alpha 0.1) beside the model and note when they disagree by more than 0.5 kg over 2 weeks.
- Never claim muscle was "gained" on days with no resistance training.
- Water and glycogen swings make daily weight unrelated to these values. Say so in the sheet.

## 6. Micronutrient targets (adult reference values)

Source: NIH Office of Dietary Supplements and National Academies DRIs. The agent must re-verify every value against NIH ODS fact sheets before shipping and store them in `core/domain/src/main/resources/nutrient_targets.json` with a `source` field. Values below are RDA unless marked AI (adequate intake) or Limit.

Reference for non-pregnant adults. Pregnancy, lactation and under 18 are not supported in v1 (show a note).

| Key | Unit | Male 19-50 | Female 19-50 | Age adjustments | Upper limit (supplements and food) |
|---|---|---|---|---|---|
| vitamin_a_ug (RAE) | ug | 900 | 700 | none | 3000 (preformed) |
| vitamin_c_mg | mg | 90 | 75 | none | 2000 |
| vitamin_d_ug | ug | 15 | 15 | 71+ : 20 | 100 |
| vitamin_e_mg | mg | 15 | 15 | none | 1000 (supplemental) |
| vitamin_k_ug (AI) | ug | 120 | 90 | none | none |
| thiamin_mg | mg | 1.2 | 1.1 | none | none |
| riboflavin_mg | mg | 1.3 | 1.1 | none | none |
| niacin_mg (NE) | mg | 16 | 14 | none | 35 (supplemental) |
| vitamin_b6_mg | mg | 1.3 | 1.3 | 51+ : M 1.7, F 1.5 | 100 |
| folate_ug (DFE) | ug | 400 | 400 | none | 1000 (synthetic) |
| vitamin_b12_ug | ug | 2.4 | 2.4 | none | none |
| choline_mg (AI) | mg | 550 | 425 | none | 3500 |
| calcium_mg | mg | 1000 | 1000 | F 51+ and M 71+ : 1200 | 2500 (to 50), 2000 (51+) |
| iron_mg | mg | 8 | 18 | F 51+ : 8 | 45 |
| magnesium_mg | mg | 400 (19-30), 420 (31+) | 310 (19-30), 320 (31+) | as listed | 350 (supplemental) |
| phosphorus_mg | mg | 700 | 700 | none | 4000 |
| potassium_mg (AI) | mg | 3400 | 2600 | none | none |
| zinc_mg | mg | 11 | 8 | none | 40 |
| copper_ug | ug | 900 | 900 | none | 10000 |
| manganese_mg (AI) | mg | 2.3 | 1.8 | none | 11 |
| selenium_ug | ug | 55 | 55 | none | 400 |
| iodine_ug | ug | 150 | 150 | none | 1100 |
| sodium_mg | mg | Limit 2300 | Limit 2300 | AI 1500 | n/a |
| fiber_g | g | 14 per 1000 kcal | same | none | none |

UI states per nutrient (never red-shaming): below 50 percent of target "Low", 50 to 89 percent "Getting there", 90 to 130 percent "On track", above 130 percent "Higher than usual" (amber). For limit nutrients (sodium, added sugar, saturated fat): at or below limit "On track", above limit "Higher than usual". Intake over the upper limit from food alone is rare. Show an informational note only.

## 7. Safety rules (enforced in code and tests)

1. Age must be 18 or older.
2. Calorie floor for targets: female 1200, male 1500, unspecified 1350. Also never below 1.0 times BMR for a loss goal. If the computed target is lower, use the floor and show: "We keep targets above this level for safety."
3. Maximum loss rate 1 percent of body weight per week. Maximum gain rate 0.5 percent per week.
4. No loss goal if current BMI is below 18.5, and no target weight with BMI below 18.5. Suggest maintain.
5. No gamification of restriction: no streaks, badges or confetti for calories under a number. Streaks exist only for steps and workouts.
6. Do not frame exercise as "burning off" food. Language is about balance and energy.
7. If logged intake is under 60 percent of BMR on 3 or more days with at least 2 meals logged each day, show a supportive, non-alarming message suggesting a conversation with a health professional if this reflects real eating, and do not display further deficit numbers that day.
8. Estimates are always labeled. The app is informational, not medical advice. A disclaimer link is in Settings and on the method sheets.

## 8. Golden test cases (must pass exactly, rounding as shown)

| Case | Input | Expected |
|---|---|---|
| BMR male | 30 y, 180 cm, 80 kg | 1780.0 |
| BMR female | 25 y, 165 cm, 60 kg | 1345.25 |
| BMR unspecified | 30 y, 170 cm, 70 kg | 1534.5 |
| Step kcal male | 10,000 steps, 175 cm, 75 kg | distance 7.2625 km, 272.3 kcal |
| Step kcal female | 8,000 steps, 165 cm, 60 kg | distance 5.4516 km, 163.5 kcal |
| Gym hard | 60 min hard, 80 kg | 280.0 kcal |
| Gym moderate | 45 min moderate, 70 kg | 128.6 kcal |
| Balance | male 30 y, 180 cm, 80 kg, 8,000 steps, 60 min hard, intake 2100 | burn 2655.0, balance -555.0, fat change -72.1 g (protein_factor 1.0, training_factor 1.0, advanced, so lean_gain 0) |
| Surplus beginner | male beginner 70 kg, balance +300, training 1.0, protein 1.0, energy 1.0 | lean +23.3 g, fat +33.5 g |
| Floor | female, computed target 1050 | target 1200 with safety note |
| Under age | birth date making age 17 | onboarding rejects |

Write each as a JUnit test in core:domain with the exact expected values (tolerance 0.05 where decimals shown).

## 9. Insight rules (rule-based fallback and AI grounding)

Pick at most one insight per day: highest priority rule that fires, not the same rule as yesterday. If none fires, use `good_day` or `keep_going`.

| Priority | Id | Fires when (last 7 days unless noted) | Core message (reword kindly, 45 words max, one action) |
|---|---|---|---|
| 1 | gentle_support | rule 7 in section 7 | supportive note, suggest talking to a professional |
| 2 | sat_fat_high | saturated fat above 10 percent of calories on 3 or more days | Sustained high saturated fat is linked with higher LDL cholesterol. Swap one serving of fatty meat or butter for olive oil, nuts or fish |
| 3 | added_sugar_high | added sugar above 10 percent of calories on 3 or more days | A high-sugar pattern is linked with weight gain and, over years, higher type 2 diabetes risk. Try water or an unsweetened drink for one sugary drink |
| 4 | sodium_high | sodium above 2300 mg on 3 or more days | Regularly high sodium is linked with higher blood pressure. Check labels on sauces and packaged foods |
| 5 | surplus_streak | balance above +300 kcal on 4 or more days and goal is not gain | Intake has been above your estimated burn most days. Energy that is not used is stored mostly as fat, whichever food it came from. A smaller portion or about 2,000 more steps closes the gap. If carbs are above 55 percent of calories, say refined carbs are easy to overeat |
| 6 | protein_low | protein under 1.2 g/kg on 3 or more days and at least 1 session | Protein helps repair and build muscle after training. Add a palm-sized protein source to one meal |
| 7 | fiber_low | fiber under 60 percent of target on 4 or more days | Fiber supports digestion and fullness. Add beans, oats, fruit or vegetables to one meal |
| 8 | water_low | water under 60 percent of goal on 4 or more days | Steady sipping through the day helps. Try a glass with each meal |
| 9 | gym_gap | plan exists and no session in 7 days | Gentle nudge. Even a short session counts |
| 10 | steps_streak | step goal met 3 or more days in a row | Celebrate the streak |
| 11 | good_day | today within on-track ranges | Positive summary |
| 12 | keep_going | default | Neutral encouragement |

Wording rules: use "is linked with" and "over time", never "causes" or "gives you". Mention the dose or pattern, not a single food. No fear, no shame, no diagnosis. One concrete action. Always show the "Estimated" or "Informational" badge. Do not repeat the same text on consecutive days.
