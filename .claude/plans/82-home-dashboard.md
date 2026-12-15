# Plan: #82 - Home dashboard redesign, phase 1 (section snapshots)

**Status: done** - #82 closed. Kept as the record of decisions; the checklist and Next below are historical.

Issue: https://github.com/ClaudiaMarques1/one/issues/82 (card In Progress)
Branch: `feature/cmarques/82-home-dashboard` from `develop` (`dfdab8c`, after #80 / PR #81).
Type: front-facing + backend + data (water and habit writes go through the existing Meals / Goals repositories).
Design: `C:\Users\claud\Downloads\OneApp-designs\Home\design_handoff_home_dashboard` - README + `Home Redesign.dc.html`
turn 3 (**3a** light, **3b** dark). Phase 2 (tips, guides, Guide page 3c/3d) = Todo card "Home: tips, nutrition
guides and Guide page (dashboard phase 2)".

## Decisions (user, 2026-11-29)

- **Water:** reuse Meals' water (Firestore `water/{date}`, `setWaterGlasses`) and its goal from Settings -> Meals
  (`waterGlasses`, default 10) - not the handover's new local count with a fixed 8.
- **This week middle stat:** `PRs` this week (reuse `SessionDetail`'s PR rule), not "kg lifted, +8%" (#48 decided a
  summed volume isn't meaningful).
- **Two phases**; this ticket has no tips / guides / Guide page / DataStore saved ids.
- **Goals card read-only** (2nd round, 2026-11-29): up to 3 habits, no checkboxes, `See all` -> Goals - **always shown** (user, 2026-12-11), not only past 3 as in the handover, since the rows are read-only. Habits have
  no per-day done state (and no icon) - check-ins are their own Ideas card (needs a Goals design).
- **Training day:** top-bar ` · Training day` from the **plan** (planned today); ring targets and the `+200` note
  from **Meals** (`MealsDay.targets` / `isTrainingDay`), so Home and Meals always agree.
- **Water row** shrinks to fit the whole goal + `+` in one row (design size at 8).
- **Up next duration:** `about … min` from the last session of that template; left off if never done.
- Home stays neutral (no `SectionTheme`); snapshots use their section's accent (fill / ink / tint) - read them from
  the theme (`ui/theme/`), never `Color(0x...)` in the screen.

## Approach (decided by Claude - flag in the PR)

- **No cross-feature repositories.** Home reads each section through that section's existing ViewModel, as it already
  does with `DiaryViewModel`: Meals (`MealsViewModel`), planner (`TrainingPlanViewModel`), sessions
  (`StrengthViewModel`), Diary, Goals (`GoalViewModel`). Writes (water, habit toggle) call those ViewModels' existing
  functions.
- **Mapping in `dashboard/backend/`** as pure functions (greeting, date line, ring progress / over, week strip states,
  PRs this week, avg sleep, meals-logged line, diary summary, habits shown) -> unit tests without fakes.
- Composables in `dashboard/frontend/` only render. Check each source ViewModel exposes what's needed; if one lacks
  a value (e.g. PRs across a week), add it to that feature's backend, not to Home.

## Checklist

- [x] Read 3a / 3b (headless Edge render -> scratchpad; the phone frame clips below This week, README covers the rest)
- [x] Inventory (2026-11-29): Meals - `MealsViewModel.day` (`eaten`, `targets`, `isTrainingDay`, `waterGlasses`,
      `waterTargetGlasses`, `slots`) + `tapWaterGlass`; Start - `StrengthViewModel.startSessionFromTemplate`;
      Diary - `DiaryViewModel.entries`; Goals - `GoalViewModel.goals`. **Gaps:** planner doesn't expose today's
      planned session / next session / per-day week states (only `TrainingWeek` counts) -> add to
      `workout/planner/backend`; PRs across a week -> week-level helper next to `SessionDetail`'s PR rule in
      `workout/sessions/backend`; template duration -> last session of that template (sessions list).
- [x] Planner gap: `workout/planner/backend/PlanSnapshot.kt` (`PlanSnapshots.build`: 7 `PlanDay`s with Calendar's
      `DayState`, `TrainingWeek` counts, `plannedToday`, `next` + `nextTemplate`) exposed as
      `TrainingPlanViewModel.snapshot`; `PlanSnapshotsTest` (8) green
- [x] Sessions gap: `workout/sessions/backend/WeekStats.kt` (`weekPrs` on Session detail's PR rule -> count +
      latest `PersonalBest`; `lastDurationMinutes` by template **name** - sessions don't store the id);
      `WeekStatsTest` (6) green
- [x] `dashboard/backend/DashboardText.kt` - pure copy/mapping (greeting, date line, ring, eaten / water lines,
      training note, week range, week cells incl. MISSED/SKIPPED -> rest look, workouts `done / done+planned`, avg
      sleep, New best line, Up next label/detail, meals line, diary line, goal rows); `DashboardTextTest` (15) green
- [x] `dashboard/backend/DashboardUi.kt` - `DashboardUi.build(...)` assembles the whole screen state from the
      sections' data (no test yet - see tomorrow)
- [x] Theme: `ui/theme/HomeColors.kt` (`HomePalette` light/dark + `HomeAccent` fill/ink/tint for Workout, Meals,
      Calendar, Diary - handover values)
- [x] Navigation: `Destination.Workout.KEY_START_TEMPLATE`, `Destination.Diary.KEY_OPEN_GOALS`; `OneNavHost` passes
      Home's callbacks (Start -> Workout tab + key; Meals tile -> `KEY_OPEN_DATE` today; Diary; Goals See all);
      `WorkoutScreen(startTemplateId, onStartHandled)` starts it once templates load, never replaces a running
      workout (skips the Start sheet, as designed); `DiaryScreen(openGoals, onOpenGoalsHandled)` -> Goals tab
- [x] `dashboard/frontend/DashboardScreen.kt` rewritten: top bar, Today (Canvas ring, macro bars, water row that
      shrinks to fit), Up next (+ Start), This week (strip w/ dashed planned ring, stats, New best banner), Meals +
      Diary tiles, Goals (read-only, dot + name, See all). **Compiles** (`compileDebugKotlin` green, 2026-11-29).
      Not yet run on the emulator, not yet compared with 3a/3b.
- [x] Unit test for `DashboardUi.build` (`DashboardUiTest`, 6, green 2026-12-11) (upNext only with a template; Start id only today; week range from plan
      days; no plan -> empty strip + `0 / 0`)
- [x] Remove now-unused strings in `res/values/strings.xml`: `dashboard_no_entries`, `dashboard_latest_suffix`,
      `dashboard_card_*` (4), `dashboard_coming_soon`, `dashboard_overview_title`, plural `dashboard_entry_count`
      (keep `dashboard_open_profile`). `./gradlew lint` will flag them otherwise
- [x] Emulator: `scripts/emulator.sh`, look at Home light + dark next to 3a / 3b (re-render: headless Edge command
      below); fix spacing / sizes
- [x] E2E: the greeting replaces the "Overview" title, which the flows rely on - `subflows/sign-up.yaml` (waits
      for it), `subflows/sign-out.yaml` (`leftOf: "Overview"` finds the avatar), `02-tabs`, `auth-*` flows. Switch
      them to the greeting regex (`Good (morning|afternoon|evening).*`) in the same change, then
      `--include-tags happy` (~3 min) - **not** the full suite
- [ ] `./gradlew test lint assembleDebug`, then `/verify` (QA pass), screenshots in `docs/screenshots/82-home-dashboard/`
      + on the issue (redact name/email), commit, PR

## Notes for the PR

- Icon swap: `event_upcoming` isn't in material-icons-extended 1.7.6 -> Up next uses `EventRepeat` (planner's icon).
- Home imports other features' ViewModel factories (`mealsViewModel()`, `trainingPlanViewModel()`,
  `strengthViewModel()`) - never their repositories. Home gets its own instances (scoped to the Home entry).
- `lastDurationMinutes` matches sessions by template **name**: renaming a template hides `about … min` until it's
  done again under the new name.
- Goals card right-hand count (`1 of 3 today`) left off - no check-ins yet.

## Next session - start here (2026-11-30)

1. Read this plan. `git status` on `feature/cmarques/82-home-dashboard` - everything since `dfdab8c` is uncommitted.
2. `DashboardUi.build` unit test, then remove the unused dashboard strings.
3. `scripts/emulator.sh` (boots Pixel_7, installs, opens). Check Home light + dark against 3a / 3b - render the
   design again with: `"/c/Program Files (x86)/Microsoft/Edge/Application/msedge.exe" --headless=new --disable-gpu
   --hide-scrollbars --force-device-scale-factor=2 --window-size=1000,1050 --virtual-time-budget=5000
   --screenshot=<scratchpad>\home-3a3b.png "file:///C:/Users/claud/Downloads/OneApp-designs/Home/design_handoff_home_dashboard/Home%20Redesign.dc.html"`
   Try: Start (opens the workout), water taps (Meals shows the same count), Meals / Diary tiles, See all -> Goals tab.
4. Update the E2E flows for the greeting; run `--include-tags happy` only.
5. Checks, `/verify`, screenshots, commit, PR - then stop at the review gate.

## 2026-12-11

- `DashboardUiTest` (6) green; unused `dashboard_*` strings removed (`dashboard_open_profile` kept).
- `./gradlew test lint` green after ktlint `-F` on the new/changed files (82 style violations from 2026-11-29,
  mostly argument wrapping in `DashboardScreen.kt`). Formatting was done with a scratchpad init script running
  the project's `ktlintCli` config with `-F --baseline=...` on named files - no repo change needed.
- **Next:** step 3 of "Next session" above (emulator, compare with 3a / 3b).
- Emulator pass (empty test account), light + dark vs 3a / 3b: fixed loose text spacing - Home Texts set only
  `fontSize` and inherited bodyLarge's 24sp line height; `DashboardScreenContent` now provides `LocalTextStyle`
  with `lineHeight = Unspecified`. Meals / Diary tiles now equal height (`IntrinsicSize.Max`). Glass
  descriptions say `, full` / `, empty` like Meals.
- Checked OK: water tap on Home -> Meals shows the same count (reset to 0 after); Meals tile -> Food Diary today;
  Diary tile -> Journal; dark palette matches 3b. `test lint installDebug` green.
- **Not yet checked (needs data):** Up next + Start, week strip done / planned / today states, New best banner,
  Goals rows + See all -> Goals tab.
- With QA data (template "QA Push", Fri + Sat routine, 2 sessions 20 kg / 25 kg × 5, goal with 4 habits) all
  checked OK: top bar `· Training day`; Up next `6:00 PM` + Start -> opens the workout directly; after logging:
  Up next `Sat`, no Start, `about 1 min`; strip F done / S planned; `1 / 2`, PRs `1`, New best banner; training
  targets + `+200` note once a workout is logged; Goals shows 3 habits + See all (4th hidden) -> Goals tab.
  QA data removed afterwards, except an **empty routine** (no delete in the app): Calendar now says
  "By weekday: no training days" instead of "No routine yet".
- E2E: `"Overview"` -> `"Good (morning|afternoon|evening).*"` in 02-tabs, auth-*, subflows sign-up / sign-out
  (14 places). `scripts/e2e.sh --include-tags happy`: 6/6 passed (2m 51s).
- **Open for the user:** (1) Goals card with <= 3 habits has no route to Goals (design rows were tappable; ours
  are read-only) - show See all always? (2) Planned-but-not-logged day: top bar says Training day while the ring
  shows rest targets (decided: ring follows Meals). (3) Deleting a session from Session detail lands on Home,
  not Workout - pre-existing, not #82.
- **Next:** `./gradlew test lint assembleDebug`, `/verify`, screenshots (redact), commit, PR - confirm the
  outward-facing batch with the user first.
- User 2026-12-11: (1) See all always shown - `GoalRows.seeAll` removed. (2) Training day / ring mismatch on a
  planned-not-logged day: keep. Go for the verify / screenshots / commit / PR batch.
- 2026-12-11: committed (7 commits), pushed, Automated ticked + /verify comment on #82, **draft PR #106**.
  Card stays In Progress until the user ticks the Manual steps (1, 3, 9 are theirs; issue step 6 wording is out
  of date - See all always shows). **Next:** user reports CI done -> `gh pr checks 106` once; when every issue
  item is ticked: tick the PR's CI + Checks items, `gh pr ready 106`, card -> In Review, stop for the review.
- 2026-12-11: CI green (build / lint / test). All issue items ticked; step 6 reworded to "See all always shown".
  User merged PR #106 into `develop`; #82 closed, card in Done. **Ticket complete.**
