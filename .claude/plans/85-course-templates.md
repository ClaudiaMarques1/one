# #85 Cardio courses (course templates)

**Status: done** - #85 closed. Kept as the record of decisions; the checklist and Next below are historical.

## Merged 2026-12-12

PR #107 merged into `develop` on the user's go-ahead (CI green); #85 closed, card Done. Merged without
/verify, the Manual steps or screenshots (user's call) - the notes below are kept as history.

## RESUME HERE (paused 2026-12-11 - superseded by the merge above)

**State:** all of #85's code is built and green locally (`./gradlew test lint assembleDebug`, 2026-12-11)
and was checked on the emulator. Nothing is merged; the PR isn't open yet. The card is In Progress.
What's left is only the hand-over part of the ticket lifecycle (`.claude/rules/test-execution.md`).

**Start of the next session:**
1. `git fetch && git switch feature/cmarques/85-course-templates && git pull`. `develop` will have moved on
   in two months - if it has, merge `origin/develop` into the branch and fix conflicts first (most
   likely spots: `OneNavHost.kt`, `CalendarScreen.kt`, `WorkoutHomeContent.kt`, `SettingsRepository.kt`).
2. `export JAVA_HOME="/c/Program Files/Android/Android Studio/jbr"` then
   `./gradlew :app:compileDebugKotlin --rerun test lint assembleDebug` (the `--rerun` avoids the stale
   incremental-compile trap in test-execution.md "Known failures").
3. `scripts/emulator.sh`, then look over Workout -> Cardio with the user (screens are listed below).
4. Ask the user what changed while away (new handovers in `OneApp-designs/Workouts/`? still want the
   same scope?) before carrying on.

**Remaining steps (one outward batch, confirm with the user first - memory "confirm steps in batches"):**
1. Write #85's Manual steps (issue body still has a placeholder step 1) - draft list below.
2. `/verify` (ticks Automated items, comments results on #85, QA pass via `scripts/ui.sh`).
3. Screenshots -> `docs/screenshots/85-course-templates/` + README index; redact personal data
   (the Strength tab shows a test template "gje"; no emails on these screens). Post inline on #85 with
   SHA-pinned raw URLs.
4. Commit (Conventional Commits, **no Co-Authored-By**), push, PR to `develop` with `Closes #85`, body
   from `.github/pull_request_template.md`. Card -> In Review once every issue item is ticked; stop for
   the user's review (never merge without their explicit "merge").
5. Suggest follow-up tickets (enhancements, one at a time): (a) foreground service + ongoing notification
   + minimise button (5e), also makes a run survive process death; (b) Stretching / Yoga / Pilates -
   **design first** in Claude Design; (c) delete a saved cardio session; (d) a cardio session detail
   screen (Calendar / Recent rows open nothing yet); (e) real body weight for kcal (70 kg placeholder).

**Draft Manual steps for #85:**
1. Workout tab - expect Strength / Cardio tabs, Strength first; Strength shows `N workouts this week` + Template
2. Cardio - expect the rail (Running, Walking, Treadmill, Cycling, Cross trainer, Rowing, Jumping), 7 courses
   for Treadmill; Jumping shows only Interval 1-1 / 1-2 / 1-4
3. Search `interval`, then change activity - expect `3 RESULTS`, then the search clears
4. Length stepper - expect 20-60 min in 5s, metas update (`30 min · 10 × 1 min hard`); 5K/10K ignore it
5. Open a course - expect profile, Duration / Intervals / Hard time, Scenery, Steps; pick a scene
6. Start course - expect the photo, timer, profile filling, step countdown; − / + changes the Target
7. Skip, +5 min, Cool down now, +2 min cool-down, Pause / Resume - expect the profile and times to follow
8. 5K: expect `km left`; a faster speed finishes the main part sooner
9. Back (or End) - expect the End dialog, timer paused; No resumes
10. Yes, end with Save on - expect `Saved to Calendar · Today`; the course in Workout -> Recent and on
    Calendar's day; Home / Workout / Calendar counts include it; Meals treats the day as a training day
11. Yes, end with Save off - expect `Course ended · not saved`, nothing saved
12. Dark theme - expect 5a / 5b colours from the handover; 5e looks the same in both

**Emulator data left by QA:** one saved "Interval 1-1" (Treadmill, 6 min) on 2026-12-11 on the emulator
account - no in-app delete for cardio yet (Firestore console if it needs to go).

Branch `feature/cmarques/85-course-templates`. Issue #85 (enhancement), card In Progress.
Handover: `OneApp-designs/Workouts/design_handoff_workout_cardio/` (README + `Workout Redesign.dc.html`
turns 5-6), 2026-12-11. Screens: 6a/6b Workout home with Strength / Cardio tabs, 5a/5c course list
(Cardio tab body), 5b/5d course detail, 5e course in progress (+ End dialog).

## Facts from the handover

- Courses are bundled data, same 7 for every activity: Stay Fit, Fat Burner, Interval 1-1 / 1-2 / 1-4,
  5K, 10K. Activities: Running, Treadmill, Cycling, Cross trainer, Rowing.
- Plan = 5:00 warm-up + main + 5:00 cool-down. Timed: main = length - 10 min, cycle repeats
  floor(main / cycle). Length 20-60 step 5, default 30. 5K/10K: main = km / moderate speed.
- Targets per activity/intensity are placeholders (table in README).
- Session: +5 min (up to +30), Cool down now, +2 min cool-down (up to +10), Pause, Skip, End dialog
  with Save to Calendar (default on). Keep screen on; foreground service + ongoing notification.
- Persistence: last activity / length / scene in DataStore; saved course -> `CardioSession`
  shown in Calendar and Workout -> Recent.
- Three bundled road photos (Coast / Forest / Desert) - supplied by the user with the handover.

## Existing code it touches

- `workout/frontend/WorkoutScreen.kt` + `WorkoutHomeContent.kt` (1a -> Strength tab).
- `calendar/backend/CalendarViewModel.kt` already reads `StrengthRepository` (precedent for Calendar
  reading a workout repo).
- `material-icons-extended` and DataStore are already dependencies.
- Manifest has no `<service>` and no FOREGROUND_SERVICE permission yet.

## Decisions

User 2026-12-11:
- Foreground service + notification: **follow-up ticket**. #85 uses `FLAG_KEEP_SCREEN_ON`; the timer
  lives in the ViewModel. The `keyboard_arrow_down` minimise is part of the follow-up.
- Distance / kcal: **estimated** - distance = speed x time per step, kcal = MET per intensity x body
  weight (no weight in the app yet: 70 kg placeholder). Heart rate `–`. "If they update the time to be
  faster, go with that as the new duration vs speed": the run uses the user's adjusted speed, so a
  faster 5K/10K finishes its main part sooner. (UI for adjusting speed: not in the handover - asked.)
- Storage: **new `CardioSession`** + `CardioRepository` at `users/{uid}/cardioSessions`.
- Road photos: the user adds them to the handover folder; dark placeholder until then.

Mine:
- Package `workout/cardio/{backend,frontend}/`.
- Engine `CourseRun` = pure data class advanced by `tick()` (one call per second from the VM), so the
  timing rules are unit-testable without coroutines. Elapsed = position on the profile (Skip jumps it).
- 5K/10K main part ends when its km are covered (dynamic); `+5 min` is hidden on them (it can't extend
  a distance). Skip during a distance main = Cool down now.
- Speeds per activity/intensity and the session-metric values come from the mock's `RUN5` table.
- UI decisions: tab bar copies Diary's Journal / Goals row (the handover allows it); 5e minimise button
  hidden until the foreground-service follow-up; 5e panel is near-solid `#121012` at 88% (Compose can't
  blur what's behind a view); photos bundled as JPEG in `drawable-nodpi/road_*.jpg` (~270 KB); a saved
  course in Calendar / Recent opens nothing (no cardio detail designed).
- User 2026-12-11: **Walking** (all 7 courses, pace targets 13:20-8:35 /km, walking METs) and **Jumping**
  (skipping rope: intervals 1-1 / 1-2 / 1-4 only, jumps /min targets, no distance, ±10 /min) added to the
  rail. **Stretching waits for a design** - with Yoga and Pilates later, it needs its own routines.
  `CardioActivity` got `hasDistance`, `courseIds`, per-activity `met`.

## Checklist

- [x] Backend (`workout/cardio/backend/`): `CardioCourse` + 7 courses, `CardioActivity` targets /
      speeds, `CoursePlan` builder, `CardioText` (meta, stats, steps), `CoursePlanTest`
- [x] Session engine `CourseRun` + `CourseRunTest`; speed − / + (`SpeedStep.kt`) + `SpeedStepTest`
- [x] `CardioSession` + `CardioRepository` / `FirestoreCardioRepository` (`users/{uid}/cardioSessions`,
      covered by the existing owner-only rule) + `FakeCardioRepository`
- [x] `CourseRunViewModel`, `CardioViewModel`, `CardioPrefs` on `SettingsRepository` + tests
- [x] 6a/6b tabs (`workout/frontend/WorkoutTabs.kt`), Strength header without the big title
- [x] 5a list (`CardioListContent.kt`), 5b detail (`CourseDetailScreen.kt`), 5e run + End dialog
      (`CourseRunScreen.kt`); routes `WorkoutCourse` / `WorkoutCourseRun`; colours `ui/theme/CardioColors.kt`
- [x] Calendar (`DayActivity.cardio`, dot, week count, agenda, day card) + Workout Recent (`RecentEntry`)
- [x] Walking + Jumping
- [x] Cardio counts everywhere (user 2026-12-11): Workout `N workouts this week` (`workoutsThisWeek`, per
      session), Home Workouts + Calendar training week (planner `loggedDates` includes cardio days, per day),
      Calendar week agenda count.
- [x] Meals: a cardio day is a training day too (user 2026-12-11) - `meals/backend/LoggedWorkout.kt`
      (strength first, then cardio) feeds `MealsViewModel` and `MealsWeekViewModel` + tests.
- [x] `test lint assembleDebug` green; checked on the emulator (list, detail, run, Skip, End save / not
      saved, back -> End, Recent, Calendar day). E2E flows unaffected (they tap the nav "Workout").
- [ ] Manual steps on #85, /verify, screenshots (`docs/screenshots/85-course-templates/`), commit, PR
- [ ] Follow-up tickets to suggest: foreground service + minimise; Stretching / Yoga / Pilates (design first)

## Next

See "RESUME HERE" at the top. The #82 plan note (#82 merged / closed) rides along in this branch's commits.
