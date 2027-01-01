# #167 - first-time app tour

## Decisions
- A walkthrough, not full-screen pages (user, 2027-01-01): after the splash, a popup over Home (grey), then
  Next moves to Calendar, Workout, Meals and Diary, each popup slightly transparent in the tab's colour.
- Back / next arrows, Skip, Get started on the last; Skip and Get started end on Home.
- Once per phone after sign-in, existing users too. `tourSeen` is in `PHONE_KEYS`, so sign-out keeps it.
- Replay: Settings -> General -> App tour, starting on Home. Design handover is #200.
- `OneNavHost` switches tab from `TourViewModel.step`; `TourPopup` is a `Dialog`.
- E2E: `e2e/subflows/skip-tour.yaml`. The real-account restore leaves the tour for the user.
- `scripts/e2e.sh --studio` stopped with TaskStop leaves the Firestore emulator on :8080; stop it too.

## Checklist
- [x] Code, unit and screen tests
- [x] `test lint assembleDebug`
- [x] Smoke, QA pass, screenshots
- [ ] User: approve commit / PR; new checklist on #167; Manual steps; CI
