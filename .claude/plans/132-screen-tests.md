# #132 Screen tests

Branch `feature/dsantana/132-screen-tests` (from `develop` at 4ddb9de), PR #144. Goes with PR #142
(`132-review-e2e-tests.md`), which reworks the E2E flows. **Merge #142 first.** This PR only adds: it changes no flow.

## Decisions

- User (Diogo), 2026-12-29: a test starts on the screen it checks - no sign-in or navigation unless that is what it
  tests. What unit tests cover isn't repeated in E2E.
- Robolectric approved by Claudia (2026-12-29, passed on by Diogo).
- 2026-12-29: adjusted to #142. The flows this PR had removed are back, and its extra `parseAmount` cases are dropped because
  #142 adds the same ones. Removing flows is a follow-up, once both are merged and Claudia agrees.
- Robolectric is pinned to SDK 35 (`app/src/test/resources/robolectric.properties`): Compose's test library brings in an
  older Espresso. Trying 37 is a follow-up.

## Done

- [x] `meals/frontend/MealsScreenTest.kt` (4 tests)
- [x] Proved they fail: two deliberate breaks in Meals (wrong slot, decimals accepted) were caught
- [x] Guide: `docs/testing/README.md`, linked from the README and `test-execution.md`

## Next (moved to #146, see `146-screen-tests.md`)

- [ ] Remove `meals-boundary`, `meals-edge`, `meals-invalid`
- [ ] Screen tests for the other sections, one PR each; the status table is in `docs/testing/README.md`
