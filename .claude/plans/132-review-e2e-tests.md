# #132 Review of the E2E tests, their setup and seed data

Branch `feature/cmarques/132-review-e2e-tests` from `develop` (4ddb9de). #92 (run them in CI on demand) comes after
this one, as its own PR: the flows should be independent and steady first, and the seed data decision shapes its job.

## Findings (2026-12-29, from reading all flows, the script and the app code)

**Setup**
1. 02-04 only work after 01 (and 04 after 03); every other flow signs up its own account. With sections this is
   fragile: `--section workout` needs 01 before 03. `config.yaml` also stops everything at the first failure there.
2. 01, 02 and 03 repeat what others cover: sign-up is in every flow, `smoke` opens every tab and saves a template.
3. The scripts/e2e.sh start, stop and real-account steps work. If a run is killed, the Firestore emulator can stay
   behind and the next run reuses it, with old data. Harmless while each flow signs up its own account.

**Seed data**
4. A saved emulator data set won't work as things are: the emulators store data under the app's Firebase project id,
   which comes from `google-services.json` (off-limits, and a placeholder in CI). It would need an app change.
5. No flow needs history yet. The cases that would: PRs and "Previous", a week of meals, older diary entries.
6. `planner-edge` skips its move case on Saturdays and its rest-day case on the last day of a month.

**Coverage**
7. Never tested: finishing a workout, cardio, recipes and shopping list, a food saved by hand, body check-ins,
   changing a setting (units, theme, week start), editing or deleting anything.
8. Tested twice: `planner-boundary` taps the time stepper 46 times and takes 4 min; `DayEditorTest` covers both limits.
   `meals-invalid` tries 6 bad values in 4 fields; the parsing itself belongs in `MealsLabelsTest`.
9. `auth-invalid` passes whether the odd email is accepted or refused, so it only catches crashes (2 min 30 s).
10. A change in `settings/` runs only the dashboard section, though units show in workout, meals and diary.

**Workout draft flow**
11. A new template has no sets, so a first workout starts with none and there is nothing to tick. The flow must tap
    "Add set" first. Not an app bug as far as the code shows; not run yet.

## Decisions (approved by the user, 2026-12-29)

- Seed data: none. Flows keep creating what they need through the app.
- Remove 01-03; 04 becomes `routine-happy` and 05 `meals-happy`, each with its own sign-up. No order left.
- New flows: `workout-happy` (with "Add set", checks Recent), `foods-happy` (food by hand, amount, favourite),
  `settings-happy` (switch a unit, see it change), body check-in added to `diary-happy`.
- Shorten `planner-boundary` (time stepper), `meals-invalid` (bad values in one field, one in the others; the rest as
  unit tests) and `auth-invalid` (one odd email).
- `settings/backend/Units.kt` also runs workout, meals and diary.
- Release-flow fixes from the PR #134 review, as their own commit.

## Still not covered

Reminders, cardio, recipes and shopping list, editing or deleting anything, theme and week start, PRs and "Previous" (need history).

## Checklist

- [x] Review written
- [x] User's decision on the proposal
- [x] Flow changes, each new or changed flow run (2026-12-29): workout-happy, settings-happy, diary-happy, routine-happy,
      planner-boundary (2m 32s, was 4m), meals-invalid (1m 58s, was 2m 30s), auth-invalid (29s, was 2m 30s) pass;
      foods-happy failed once on a wrong selector, passes since. meals-happy (only renamed) passes too.
- [x] Smoke run passes; 592 unit tests, lint and build pass
- [x] Release-flow fixes + `scripts/tests/release-test.sh` (39 pass). The back-merge step runs first at the next release.
- [x] Docs: `notes/maestro-e2e.md`, `test-execution.md`, README
- [ ] Push + PR (`Closes #132`), then #92
