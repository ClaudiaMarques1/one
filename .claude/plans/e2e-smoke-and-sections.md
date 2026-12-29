# E2E: smoke test and per-section runs

Branch `test/e2e-smoke-and-sections`, on top of `feature/cmarques/89-foods-and-barcode` (the flows use its meal form).
Merge after PR #130.

## Decisions (user, 2026-12-29)

1. After every app change: unit tests, then a quick smoke test.
2. E2E runs by section (auth, dashboard, calendar, workout, meals, diary), picked from what changed - not the full suite.
3. Own branch, separate from the foods work.

## Approach (mine)

- A section is a tag in the flow; `scripts/lib/e2e-sections.sh` maps folders to sections.
- `scripts/e2e.sh --smoke`, `--section a,b`, `--changed` (smoke + changed sections, `--plan` only prints them).
- Smoke is one flow with one sign-up. Aim: about 2 minutes.
- `--changed` compares with `origin/develop`, so until #130 merges it also counts the foods changes.

## Checklist

- [x] Rules, `/verify`, issue template, README, CLAUDE.md
- [x] Options in `e2e.sh`, section tags on the existing flows
- [x] Smoke passes: 1m 44s, 2m 16s with setup (2026-12-29)
- [x] New dashboard flow passes
- [ ] New diary and calendar flows: failed on wrong test steps, corrected, not re-run yet (#132)
- [ ] Workout flow (start, tick a set, finish): not committed, "Mark set done" wasn't found and the cause is unknown (#132)
- [ ] Section runs (`--section`, `--changed`) tried end to end; only the smoke run and `--plan` were (#132)
- [ ] Push and PR, after the user's OK and after #130
