# #108 Step-count cardio courses

Branch `feature/cmarques/108-step-courses` (from `develop` at a3e16eb, 2026-12-12). Issue #108.

## Scope (user, 2026-12-12)

- Five new courses: **5,000 / 10,000 / 15,000 / 20,000 / 25,000 steps**.
- Offered on **Walking, Running, Treadmill and Cross trainer** (not Cycling, Rowing, Jumping).
- **Design:** no new handover - reuse the 5K / 10K course layout (list row, 5b detail, 5e run screen), with
  step copy (`10,000 steps · about 85 min`, `4,210 steps left`).
- **Counting:** estimated from pace, like distance - no step sensor, no permission.
- **Shape:** like 5K / 10K - 5:00 warm-up, a moderate main part until the target, 5:00 cool-down. Warm-up
  and cool-down steps count toward the total; a faster pace finishes the main part sooner.
- **Carry-over (user, 2026-12-12):** remove the `Missed` item from the Calendar month legend (legend only -
  the dashed grey outline on missed days stays). Also the #91 plan merge note rides along.

## Change (user, 2026-12-12, after the first build)

One `Steps` course instead of five: list row `Steps` / `5k - 25k steps`; its detail has a Step goal card - a
number field plus − / + 1,000 buttons (user: "Both"), limited to 5,000 - 25,000 (Start disabled and the hint red
outside it), default 10,000, remembered in `CardioPrefs.stepGoal`. The course is named after the goal
(`12,500 steps`) once picked - title, saved session, Recent / Calendar.
The field shows thousands commas while typing (`groupDigits` + a VisualTransformation); the text stays digits.

## Also (user, 2026-12-12)

- Legend order: Today, Workout, Planned, then Meals, Diary (Period / Predicted after, with cycle tracking).
- Bug: leaving the app mid-course and reopening from the launcher showed Home with the run gone. Cause: the
  task stacked a new `MainActivity` (standard launch mode; logcat `LAUNCH_MULTIPLE`, `numActivities=4`) when
  the app had been started another way (scripts / Android Studio). Fix: `android:launchMode="singleTop"` -
  verified, the run kept counting. Process death still loses a run (foreground-service follow-up from #85).

## Decisions (mine)

- `CardioCourse.steps: Int?` next to `distanceKm`; `isDistance` becomes "has a goal" for the shared rules
  (no `+5 min`, Skip in the main part = Cool down now).
- Cadence estimate (steps / min) from speed: walking (< 7.5 km/h) `100 + 6 x (kmh - 4)`, running
  `150 + 2.5 x (kmh - 8)` - rises with speed, so a faster pace covers the steps sooner. Placeholder, like
  the speed targets; a real sensor could replace it later.
- `CourseRun` counts `steps`; the main part ends when steps so far + the estimated cool-down steps reach
  the target. Steps saved on `CardioSession.steps` and shown in its summary.
- Step courses are listed after 10K, only for activities with `hasSteps`.
- `formatClock` shows `h:mm:ss` from an hour (a 10,000-step walk is ~1:30:06, not `90:06`); a 60 min timed course now
  reads `1:00:00`. The list meta stays in minutes (`about 135 min`).
- End dialog and saved session summary add `· 10,050 steps` on step courses only.

## Checklist

- [x] Outward start batch: `enhancement` label + `## Checks` on #108, card -> In Progress
- [x] Backend: step courses, cadence, plan, run engine, text, session field + tests
- [x] Frontend: run screen `steps left`, any copy that assumes km
- [x] Calendar: remove `Missed` legend item
- [ ] test lint assembleDebug; emulator QA; /verify, screenshots `docs/screenshots/108-step-courses/`, PR

## Draft Manual steps

1. Workout -> Cardio -> Walking - expect one `Steps` course after 10K, `5k - 25k steps`
2. Running, Treadmill, Cross trainer - expect it too; Cycling, Rowing, Jumping - expect it missing
3. Open Steps - expect a Step goal card at `10,000`; − / + change it by 1,000; the title, profile and Duration follow
4. Type a goal (e.g. 12500) - expect `12,500` in the field and it used; type 3000 or 30000 - expect the hint in red and Start disabled
5. Start - expect `… steps left` counting down; no `+5 min`
6. Raise the speed with + - expect the steps left to fall faster and the course to finish sooner
7. Skip during the main part - expect Cool down now
8. End and save - expect `12,500 steps` (the goal) in Recent / Calendar with its steps
9. Leave and reopen Steps - expect the last goal remembered
10. Calendar month legend - expect no `Missed` item; missed days keep their grey dashed outline
11. Calendar month legend order - expect Today, Workout, Planned, Meals, Diary (+ Period / Predicted)
12. Start a course, leave the app (Home), open it again from the launcher - expect the course still running

## Next

Reworked to one Steps course; tests / lint / build green (StepCourseTest 8, CardioViewModelTest 8). Emulator QA:
steps 1, 3, 5, 10 pass (− / + once each); 2 / 4 / 6 / 8 / 9 for the user. Next: update #108's Manual steps (outward),
then the user ticks; then commit, push, PR, /verify + screenshots.
