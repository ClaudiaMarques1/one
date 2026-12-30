# 114 - Cardio in the workout routine planner

Ticket: https://github.com/ClaudiaMarques1/one/issues/114 - "Add Cardio as an option template to add to the routine
split for the planned days on calendar". Branch `feature/cmarques/114-cardio-in-planner` from `develop` (`736023d`).

## What is there now

- A planned session only knows a `templateId` (`WeekdaySlot`, `TrainingRoutine.splitOrder`, `DayOverride`), and
  `TrainingSchedule.build` drops sessions whose id is not a stored template.
- The choices come from `PlanSheetUi.templates` and `TrainingPlanViewModel.templates` (`WorkoutTemplate`): weekday
  menu, split order menu, day editor chips. With no templates the planner offers nothing.
- A saved cardio session already makes its day done (#85), so Done / Missed needs no change.
- Home's "next" uses `PlanSnapshot.nextTemplate`, a strength template: a cardio day needs its own way to start.

## Proposal

- Keep the stored models: cardio uses a reserved id in the `templateId` fields, so saved routines stay valid and
  `firestore.rules` needs no change.
- The planner gets its own small option type (id + name) made of the user's templates plus cardio, instead of passing
  `WorkoutTemplate` to the menus.
- Cardio is always on offer, also without any strength template.

## Decisions

- One option per activity (user, 2026-12-30), stored as `cardio:RUNNING` (`backend/workout/planner/PlanOption.kt`).
- Current planner style, no design handover (user, 2026-12-30).
- "Add a workout" in a split keeps adding templates; cardio is picked in the row (it adds cardio only without templates).
- A planned cardio day counts as a training day, like a strength day (calorie target, week counts).
- Any saved workout or cardio makes the day done, as before (#85) - it doesn't have to be the planned activity.
- Home's Start on a cardio day opens Workout -> Cardio on that activity; the course is still the user's choice.

## Checklist

- [x] Planner options, schedule, ViewModel, unit tests
- [x] Weekday menu, split order, day editor chips, Upcoming, week card
- [x] Home: a planned cardio day opens cardio
- [x] test (669), lint, assembleDebug; smoke; planner looked at on the emulator (nothing saved)
- [x] Ticket `## Checks`, commit, push, PR
- [ ] User's Manual steps + CI, PR ready

## Next step

CI, then merge (the user already said merge on 2026-12-30).
