# #102 Section guides (ⓘ) and Support

Branch `feature/cmarques/102-section-guides` (from `develop` at b45605b, 2026-12-15). Issue #102.
Handover: `OneApp-designs/Home/design_handoff_section_guides/` (README + `Home Redesign.dc.html` 4a-4f).

## RESUME HERE (2026-12-20, user away at lunch)

PR #117 open (2026-12-20): committed, pushed, /verify ticked Automated + comment, screenshots on the issue.
One guide per tab added after the user's first Manual pass (local, not pushed yet - ask first).
Waiting for: push, CI (user reports it), the user's Manual ticks on #102, review, "merge".

## Scope (user, 2026-12-15)

- ⓘ on Calendar, Workout, Meals, Diary, Goals opens a guide in a bottom sheet (intro, numbered steps, Got it).
  The same five guides on a new **Support** screen, from a Support row under Settings in the profile drawer.
- **Placement (user's choice):** no section has a top app bar, so the ⓘ is the last item of each top row:
  Strength / Cardio tabs, Food Diary / Recipes tabs, Journal / Goals tabs (Journal -> Diary guide, Goals tab
  -> Goals guide), and Calendar's month header (after the arrows).
- **Copy (user's choice):** the handover draft corrected to match the app. Changes vs the draft:
  - Calendar 2: "Swipe or use the arrows" -> "Use the arrows" (no swipe). Calendar 3: "Colours show the
    workout type... red outline means missed" -> "The legend under the month explains the marks. A dashed blue
    outline means planned; a dashed grey one means missed." (CalendarScreen.kt "5a outline (#78)").
  - Workout: no Mobility tab yet (#111) - intro / step 1 / step 2 / Support line drop Mobility; step 3 "starts
    on its own" -> "starts when you tick a set". Support line "Templates and cardio courses".
  - Meals 1: "Tap a meal slot, like Plan breakfast, to add food."
  - Diary 1: "Tap New entry"; 3: body map "or in the list below it"; 4: "Save entry", "listed under Journal".
  - Goals rewritten: goals are named habits with reminder times (no target / date / progress). Support line
    "Habits you're building".
- **One guide per tab (user, 2026-12-20, during the Manual steps):** Workout and Meals each get two guides like
  Diary / Goals - Strength + Cardio, Food Diary + Recipes - so 7 guides; the ⓘ follows the selected tab and
  Support lists all 7 in bottom-bar order. New copy written from the app: Strength (templates), Cardio (activity
  rail, − / + length, Start course, Faster / Slower, Save to Calendar), Recipes (New recipe, Owned, per portion,
  add from a meal slot's Recipes tab). Food Diary = the old Meals guide.
- #94 (tips & guides) was set aside by the user on 2026-12-15 ("ignore this card") - not started, no branch.

## Decisions (mine)

- Shared parts in `ui/` (five features use them): `SectionGuides.kt` (data + `visibleSteps`),
  `SectionGuideSheet.kt` (`GuideInfoButton`, `SectionGuideSheet`, `GuideSection.icon`). Copy in `strings.xml`
  as the handover asks.
- Support screen in `dashboard/support/frontend/SupportScreen.kt` (the drawer lives in `dashboard/`), not a
  new top-level `support/` package - avoids a CLAUDE.md package-list line (always-loaded budget is 219/220).
- Sheet wrapped in `NeutralTheme` so it's neutral inside any `SectionTheme`; existing tokens only
  (`DrawerSurface`, `NeutralIconTile`, `WarmHandle`, `WarmBodyText`).
- The Calendar cycle step shows only when cycle tracking is on (Calendar passes `cycle != null`; Support
  reads `cycleViewModel()`).

## Files

New: `ui/SectionGuides.kt`, `ui/SectionGuideSheet.kt`, `dashboard/support/frontend/SupportScreen.kt`,
`test/.../ui/SectionGuidesTest.kt` (5), `docs/screenshots/102-section-guides/` (8 + README).
Changed: `res/values/strings.xml`, `navigation/Destination.kt` (`Support`), `navigation/OneNavHost.kt`
(route + drawer `onSupport`), `dashboard/frontend/ProfileDrawer.kt` (Support row), `workout/frontend/WorkoutTabs.kt`,
`meals/frontend/MealsControls.kt`, `diary/frontend/DiaryScreen.kt`, `calendar/frontend/CalendarScreen.kt`.

## Checklist

- [x] Outward: `enhancement` label + `## Checks` (8 Manual steps) on #102 (user OK 2026-12-15)
- [x] Build: guides data + sheet + ⓘ in 4 top rows + Support screen + drawer row + route; unit tests
- [x] `./gradlew test lint assembleDebug` green; installed on the emulator
- [x] QA pass (below); screenshots checked for personal data (drawer redacted)
- [x] Outward batch (user OK 2026-12-20): commit, push, PR #117 `Closes #102`, /verify
      ticks Automated + results comment, screenshots comment (raw URLs pinned to the commit SHA)
- [ ] User: Manual steps on #102, CI, review, "merge"

## QA pass (2026-12-20, emulator, real account; nothing saved, cycle tracking turned on and back off)

1. pass - Workout ⓘ opens "Workout" sheet: intro, 4 steps, Got it (`01`)
2. pass - Meals and Calendar ⓘ open their own guides
3. pass - Diary: Journal -> Diary guide; Goals tab -> Goals guide (`04`)
4. pass - Calendar 4 steps with cycle tracking off; 5 with it on (`03`, `03-...-cycle`)
5. pass - Got it, Back, tap outside and swipe down each close it; screen behind unchanged
6. pass - drawer Support row under Settings; Support shows the label and five cards (`05`, `06`)
7. pass - each Support card opens its section's sheet; Back returns to Home
8. needs you - dark mode not checked (changing the theme was left to the user)

For the user to judge: the ⓘ makes each tab row's two tabs slightly narrower, so the tab labels and
indicator sit a little left of centre (see `01`); the corrected copy.

## Next

PR #117 waits on CI, the Manual ticks and "merge". Then: #111 Mobility tab (handover
`Workouts/design_handoff_workout_mobility`) or #104 help/feedback/about - ask which. #86 PR #116 still waits
on Gym visual's permission. At the end: full E2E (`scripts/e2e.sh`), then the debug APK for the phone.
