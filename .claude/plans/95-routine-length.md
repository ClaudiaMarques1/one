# 95 - Routine length: forever or N weeks

Ticket: https://github.com/ClaudiaMarques1/one/issues/95. Branch `feature/cmarques/95-routine-length` from `develop`
(`d86cb63`). No handover: 4a's styles (decided 2026-11-25).

## Decisions

- `TrainingRoutine.weeks` (null = forever, 1-52). Existing routines have no value, so they stay forever.
- Second field `weeksAnchor`, like `splitAnchor`: every edit saves a new version from today, so counting from
  `effectiveFrom` alone would restart the weeks with each small change. An edit of a running plan keeps its end date.
- The weeks can't be set lower than the week the plan is in. "Weeks" starts on 8, or what the plan had.
- After the end nothing is planned and older versions don't come back. Changes to routine days after the end are
  dropped; a workout added to a single day stays, as it does without any routine.
- Saving an ended plan starts it again from today (weeks and split order).
- Week card: "Plan ended Sun 18 Jan" with Edit routine visible, nothing to expand. Home's target is 0, as without a routine.

## Checklist

- [x] Model, schedule, ViewModel, Runs for card, week card, tests, README
- [x] test (690), lint, assembleDebug; smoke; a real save of 7 weeks on the emulator; screenshots
- [x] Ticket `## Checks`, commit, push, PR
- [ ] User's Manual steps + CI, PR ready

## Next step

User's Manual steps + CI, then PR ready.
