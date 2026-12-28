# #124 Workout: bottom bar during a workout

Branch `feature/cmarques/124-workout-bottom-bar`, started from the #87 branch (PR #123 in review) - merge #123 first.

## Decisions (user, 2026-12-28)

1. The workout bar **replaces** the main bottom bar while a workout runs.
2. Items: **Notes**, **Settings**, **Watch** (refresh the watch connection).
3. Watch is shown but does nothing until there is a watch connection (Wear OS idea cards): dimmed, not tappable.
4. No design handover: same look as the main bar in the Workout style, other icons and labels.

## Approach (mine)

- `OneNavHost` picks the bar: on the Workout route with an active workout -> `ActiveWorkoutBar`, else the main bar.
- Notes opens the workout's notes in a sheet (moved there from the end of the list); Settings opens a sheet with the
  Settings -> Workout controls (`WorkoutSettingsSection`, shared with the Settings screen).
- **Back during a workout goes to Home and keeps it running.** The main bar is the way back in. Without this, Back pops the
  Workout entry and its SavedStateHandle: the running workout would be lost, and Back is now the only way out.
- Add exercise and Discard stay in the list, Finish in the header.

## Checklist

- [x] Code
- [x] `./gradlew test lint assembleDebug`; QA on the emulator (2026-12-28); screenshots 01-04
- [x] Outward batch (user OK 2026-12-28): issue title, label, Checks; commit, push, draft PR `Closes #124`, /verify comment
- [ ] User: Manual steps, CI, review, "merge"
