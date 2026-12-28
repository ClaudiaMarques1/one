# #83 Units of measure + #90 Body measurement check-ins

One branch, `feature/cmarques/83-units-and-measurements`, from develop (user, 2026-12-28: do both at the same time).

## Decisions (user, 2026-12-28)

1. Settings: Weight kg / lb and Distance km / miles (Workout), Water L / fl oz and Energy kcal / kJ (Meals), plus a length
   unit for body measurements (#90). Metric is the default.
2. fl oz: user unsure, asked for a suggestion -> UK fl oz (28.41 ml; the food data plan is for Ireland).
3. No design handover: current Settings / Diary style.

## Approach (mine)

- **Everything stays stored in metric**; only display and typing convert. `settings/backend/Units.kt` has the units and
  maths, `ui/LocalUnits.kt` gives them to every screen (like `LocalWeekStart`).
- Text helpers take the unit as a last parameter that defaults to metric.
- A typed set weight remembers its unit (`ActiveSet.weightUnit`), so switching mid-workout converts it; an untouched value keeps
  the exact stored kg.
- Unchanged: macros in g, recipe ingredients as written, rowing split /500m, the names and lengths of the 5 km / 10 km courses.
- kJ typed is stored as whole kcal, so it can read back up to 2 kJ different.
- #90: `diary/measurements/`, collection `bodyMeasurements`, one check-in per day (doc id = date). Weight, waist, chest,
  hips, arm, thigh, all optional. Card on the Journal tab, history with edit / delete.

## Checklist

- [x] #83 units + settings + tests
- [x] #90 check-ins + tests
- [x] test lint assembleDebug, QA, screenshots (QA fixes: Save sat under the keyboard; `88 fl oz` was cramped)
- [x] Outward batch (OK given 2026-12-28): issues 83 / 90 text + Checks, commits, push, draft PR
- [ ] User: Manual steps, CI, review, "merge"

## Next step

User: Manual steps on #83 and #90, CI, then review and "merge".

Possible follow-up (not in scope): cardio calories assume 70 kg; they could use the latest check-in weight.
