# #146 Screen tests for the other sections

Branch `feature/dsantana/146-screen-tests` from `develop` (0c69327). Follows #132 (PRs #142 and #144).

## Decisions

- Each section gets one `*ScreenTest`, over the fake repositories. No app code changes.
- A flow is removed when a screen or unit test covers it. One stays per section where it is the only test of a real save:
  `foods-happy`, `workout-happy`, `routine-happy`, `diary-happy`, `settings-happy`. `auth-*` and `smoke` stay too.
- A change to the units also runs the calendar section, which shows calories and distance.

## Checklist

- [x] Screen tests: workout, calendar and planner, diary, home, settings, own foods and meal names
- [x] CI green with the flows still in place, then 11 flows removed
- [x] App broken on purpose in nine places on a throwaway branch, to see the tests fail
- [x] Docs: `docs/testing/README.md`, `test-execution.md`, README, `maestro-e2e.md`
- [ ] Smoke and auth flows run on an emulator (not possible on Diogo's machine)
- [ ] PR reviewed and merged
