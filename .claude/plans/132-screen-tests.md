# #132 E2E review: screen tests instead of most E2E flows

Branch `feature/dsantana/132-screen-tests` (from `develop` at 4ddb9de). The review and the flow-by-flow table are in
the comments on #132.

**Status: waiting for Claudia's OK on Robolectric** (a new test-only dependency). Don't merge before that.

## Decisions

- User, 2026-12-29: a test starts on the screen it checks - no sign-in or navigation unless that is what it
  tests. What unit tests cover isn't repeated in E2E.
- Proposed: E2E keeps one auth flow and `smoke`; the rest become screen tests over the `Fake*Repository` classes.
- A flow is removed only once its replacement passes.
- Robolectric is pinned to SDK 35 (`app/src/test/resources/robolectric.properties`): Compose's test library brings in an
  older Espresso. Trying 37 is a follow-up.

## Done

- [x] Working example: `meals/frontend/MealsScreenTest.kt` (3 tests) + amount cases in `MealsLabelsTest.kt`; green in CI
- [x] Proved they fail: two deliberate breaks in Meals (wrong slot, decimals accepted) were caught

## Next

- [ ] Claudia: Robolectric yes / no
- [ ] Remove `meals-*` and `05-meal` (`smoke` still adds a real meal)
- [ ] Screen tests: planner, templates, diary, calendar, dashboard, workout; remove their flows one by one
- [ ] One auth flow (sign up, out, wrong password, in); remove the other auth flows, `01`-`04`
- [ ] Update `test-execution.md`, `maestro-e2e.md`, `e2e-sections.sh`, README and `architecture.md`
