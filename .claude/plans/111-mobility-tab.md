# 111 - Workout: Mobility tab

Ticket: https://github.com/ClaudiaMarques1/one/issues/111. Branch `feature/cmarques/111-mobility-tab` from `develop`.
Design: `OneApp-designs/Workouts/design_handoff_workout_mobility` (7a-7d).

## Decisions

- (user, 2026-12-31) **Start routine** is left out until the in-progress screen is designed.
- The bookmark button is left out too: saved routines aren't designed.
- Routines are bundled in `assets/mobility.json`, exported from the design file's `MOB` constant. No backend changes.
- The routine content is sample content: a qualified instructor reviews it before release.
- The rail and search field moved to `frontend/workout/WorkoutRail.kt`, shared with Cardio.
- A Mobility section guide (ⓘ and Support), like every other tab.
- "Remember the last tab" works as for Cardio: while the app stays open, not across restarts.

## Checklist

- [x] Model, loader, ViewModel, tab, routine page, guide, tests
- [x] `/verify`: smoke, QA pass 6/6, screenshots
- [x] Commit, push, draft PR (#196)
- [ ] User: Manual steps; CI

## Next step

The user's Manual steps and CI on PR #196; then ready for review.
