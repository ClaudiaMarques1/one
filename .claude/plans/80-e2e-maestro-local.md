# Plan: #80 - E2E: Maestro smoke flows against the Firebase emulators (local)

**Status: done** - #80 closed. Kept as the record of decisions; the checklist and Next below are historical.

Issue: https://github.com/ClaudiaMarques1/one/issues/80 (ticket 1 of 2; card In Progress)
Branch: `feature/cmarques/80-e2e-maestro-local` from `develop` (`06dd2c9`, after #78 / PR #79).
Type: build / tooling + platform (debug-only emulator switch + debug-only network config).
**Nothing on this branch is committed yet** (state at end of 2026-11-25 below).

## Decisions (user, 2026-11-25)

- **Maestro** over Appium: YAML flows, finds elements by text / accessibility, a CLI - no app code or
  Gradle dependency.
- **Firebase Emulator Suite** (Auth + Firestore, project `demo-one`) over a test Firebase project: no CI
  secrets, no real data. Email sign-in only (Google can't run against the emulator).
- **Local first** (#80); CI job second (Todo card "CI: run the Maestro E2E flows on demand (E2E ticket 2)").
  **On demand only** (user, 2026-11-29): `workflow_dispatch`, started by the user for a big change - never per
  PR/push. Locally too: full suite only for E2E work or on request; happy tag when a flow's screen changes.
- **One emulator only**: the original **Pixel_7** (`emulator-5554`). A second AVD (`Pixel_7_E2E`) was tried
  and deleted - Studio and the CLI just take turns, they never run at the same time.
- **Test coverage wanted** (user): happy path, unhappy path, boundary, edge, random invalid input (special
  chars, negative, positive int, decimal...) - as Maestro **tags** (matrix below).
- Training planner phase 4 dropped: Meals keeps using **logged** workouts for training-day targets; phase 4
  card deleted; routine-length card back in Ideas. README line fix is on this branch's TODO.
- Physical phone: not used (user, 2026-11-25).

## Done (uncommitted)

- `data/E2eMode.kt` - `useEmulators(debuggable, extra)`: debug build + `e2e=true` launch extra only.
- `data/FirebaseModule.kt` - `useEmulators(host=10.0.2.2, 9099, 8080)`, idempotent.
- `MainActivity.kt` - calls it in `onCreate` before Firebase is touched (comment explains why it's not in a
  repository - a deliberate exception to "only repositories touch FirebaseModule").
- `app/src/debug/AndroidManifest.xml` + `res/xml/network_security_config.xml` - cleartext to `10.0.2.2`
  only (the emulators speak HTTP). Release builds unaffected.
- `firebase.json` - `emulators`: auth 9099, firestore 8080, ui off, `singleProjectMode: false`.
- `scripts/e2e.sh` - installs debug build, starts empty emulators (or **reuses** running ones), runs
  `maestro --device <serial> test e2e/flows`, stops what it started. `E2E_DEVICE=<serial>` when >1 device;
  `--studio` = install + emulators only, kept running (Studio backend); extra args pass to `maestro test`.
- `e2e/flows/`: `config.yaml` (order 01..05, stop on first failure) + 5 happy-path flows. 01 signs up
  `e2e-<timestamp>@one.test` (evalScript) so runs never collide.
- **2026-11-29: all 5 happy flows green** (`scripts/e2e.sh`, ~2 min). Fixes: 03 adds the exercise first, then
  types the name (tap `below: "Template name"`) + `hideKeyboard`; 05 opens the sheet via "Plan breakfast".

## Learned the hard way (keep)

- **Only one Maestro may drive a device.** Studio open (even just in the tray - 5 "Maestro Studio.exe"
  processes) + CLI = `DeviceServerDiedException ... UNAVAILABLE`. Close Studio fully, then
  `adb shell am force-stop dev.mobile.maestro` (+ `.test`) before a CLI run.
- **Never start/stop/kill an emulator Studio is streaming** - Studio also boots AVDs itself.
- **`hideKeyboard` on Android = Back.** Use it only when the keyboard is surely open, or it leaves the screen.
- Text that appears twice (search box + result row) - tap by a unique label (icon contentDescription).
- `LabeledField` (template builder) draws its label as a separate Text **above** the field - tapping the label
  doesn't focus the field; use `tapOn: { below: "<label>", index: 0 }`. In-field `label =` texts are fine.
- Back from the exercise picker re-focuses the name field and its keyboard covers Save - order steps so the
  last thing typed is right before one `hideKeyboard`.
- Meals empty slots are "Plan <slot>" timeline rows; "Add to <slot>" is only the sheet footer / filled card.
- If Maestro Studio quits, the AVD it booted goes with it - `scripts/emulator.sh` boots Pixel_7 again.
- **No browser Studio in CLI 2.x**: `maestro studio` (2.12.1) only says "no longer bundled" + a link to the
  desktop app. Browser Studio needs a 1.x CLI (not installed - user's call).
- Compose buttons: `enabled` lives on the clickable Button node, the Text child always says enabled -> use
  `containsChild: "<label>"` + `enabled: false`. `enabled: true` didn't match an enabled button (2.12.1), so
  prove "enabled" by tapping and checking the result instead.
- Cold start after `clearState` once took 20 s (`Displayed ... +20s253ms`, no crash) - `subflows/fresh-launch.yaml`
  waits up to 30 s for "Continue with Google". Every clean launch goes through it.
- A flow that ends with the keyboard open can leave the next clean launch with Email focused and the sign-up
  link covered: flows end with the keyboard closed, and `fresh-launch` hides it only when the link isn't visible.
- **Emulator "failed to attach"**: twice in a long session the app process forked but never attached (no app
  log lines, blank screen 30 s+, then killed). Emulator-side, not the app. `fresh-launch` retries the launch
  (Maestro `retry`, 3 tries x 25 s). A cold boot of the AVD between long sessions may help.
- Added meals count as **planned** ("0 eaten of 2,300 · 300 more planned") until ticked eaten - "kcal left"
  doesn't drop on add. The big number + caption are one node: `'2,300\s+kcal left today'` (single quotes:
  YAML double quotes reject `\s`).
- Maestro types emoji and accents on Android (2.12.1) - checked with a screenshot.
- Don't splice YAML with awk + a Windows path (`\U...` escapes ate the line) - use the Edit tool.
- `takeScreenshot` saves under `~/.maestro/tests/<run>/<flow>/takeScreenshot/`, not the repo.
- **Maestro Studio's screen streaming is blocked by Windows**: its bundled `simulator-server.exe` exits with
  `0xC0E90002` (`STATUS_SYSTEM_INTEGRITY_POLICY_VIOLATION`) - a Windows code-integrity policy, most likely
  Smart App Control. Not fixable from the repo; changing it is the user's call (turning Smart App Control
  off often can't be undone without a Windows reset - not recommended for this). Alternatives below.
- Firebase CLI 15.37.0 runs on Node 26 (engine warnings only). Maestro CLI 2.12.1 in `~/maestro/bin`.
  Both need Java: Android Studio's JBR (script sets it). `.bat` tools need a **Windows-style** JAVA_HOME.
- The Firestore emulator writes `firestore-debug.log` in the repo root - add to `.gitignore`.
- Seeding through REST isn't possible: the Firestore path needs the app's project id, which lives in
  `google-services.json` (off-limits). Flows create their own data through the app instead.

## Next session - start here

1. Read this plan. Check: `adb devices` (only `emulator-5554`), no Maestro Studio running
   (`tasklist | grep -i "maestro studio"`), no emulators on 8080.
2. User watches the Pixel_7 window during `scripts/e2e.sh` (option a). Desktop Studio streaming still blocked
   (re-checked 2026-11-29); browser `maestro studio` + `scripts/e2e.sh --studio` not tried yet. Don't change
   Windows security settings. Failure screenshots: `~/.maestro/tests/<run>/<flow>/screenshots` - copy into
   the scratchpad to view.
3. Happy flows 01-05 green, unit test added, #80 body updated (all 2026-11-29). Next: step 5, tagged flows.
   **Tagged flows so far (2026-11-29, all 9 green in ~7 min):** happy = 01-05 + `auth-happy` (sign up -> out
   -> in); unhappy = `auth-unhappy`, `template-unhappy`, `planner-unhappy`. Shared steps in `e2e/subflows/`
   (`fresh-launch`, `sign-up`, `sign-out`, `create-template` with `TEMPLATE_NAME`, `add-bench-press`).
   Tagged flows are self-contained (own fresh account), only 01-05 depend on order.
   **Boundary (2026-11-29, green):** `auth-boundary` (5-char password rejected, 6 ok), `meals-boundary` (0 and
   2147483647 kcal added, 2147483648 -> Add disabled), `planner-boundary` (target 1..7, split 1..6, today's time
   05:00..23:00 via 46 step taps, ~4 min). `scripts/e2e.sh` now writes `build/e2e/report.html` each run.
   Full suite is > 10 min now - run it in the background.
   **Edge + invalid (2026-11-29, green):** `planner-edge` (no templates msg; skip/undo; move to tomorrow/reset;
   plan on a rest day/remove - date-dependent parts skip themselves when tomorrow is next week / next month),
   `meals-edge` (kcal-only meal = "P 0 · C 0 · F 0", counted as planned), `meals-invalid` (-5, 3.5, abc, !@#,
   "1 2", emoji in every amount field -> Add disabled; spaces-only kcal disabled; positive control adds),
   `text-invalid` (symbols, emoji + accents, 200 chars in meal + template names -> saved and shown),
   `auth-invalid` (odd emails -> Home or an error; emulator accepted all three). 17 flows total.
   **Docs done (2026-11-29):** README (E2E section, prerequisites, test table, Meals + Status lines fixed),
   `rules/test-execution.md` (when to run E2E + 2 known failures), `ci-cd/ci-cd-rules.md`, `notes/maestro-e2e.md`,
   `architecture.md` (MainActivity exception, still 219 always-loaded lines), `.gitignore`. `./gradlew test lint
   assembleDebug` green.
   **2026-11-29: `/verify` done, draft PR #81** (no screenshots - no UI change). Last full E2E run 16/17
   (`meals-edge`, a test-side keyboard issue, fixed; pair re-run green twice); the user stopped a second full
   run - "scripts/e2e.sh all flows green" stays unticked. **Next (user):** Manual steps 1-2 on #80, decide on the
   full-run item, CI result -> then mark #81 ready + card In Review. Merge only on "merge".
   **Findings (report, don't fix):** empty email/password on sign-in shows the SDK text "Given String is empty
   or null" (AuthViewModel shows `it.message` as-is).
4. Update #80's body with the matrix below + the decisions above (confirm the batch with the user first).
5. Add the tagged flows; run by tag (`scripts/e2e.sh --include-tags unhappy`). A flow that fails because the
   **app** is wrong is reported to the user as a finding - not "fixed" by changing the test.
6. Docs: README (E2E section, prerequisites, the Meals-line fix), `.claude/rules/test-execution.md`,
   `.claude/ci-cd/ci-cd-rules.md`, a `.claude/notes/` entry for the Maestro gotchas above; `.gitignore`
   `firestore-debug.log`. Then checks, `/verify`, commit, PR.

## Test matrix (agreed scope, to build)

Expected results come from the code today (`meals/frontend/MealsLabels.kt` `parseAmount`: whole numbers
>= 0, blank = 0; Template Save needs a name + >= 1 exercise; Auth errors come from Firebase).

| Tag | Area | Cases |
|---|---|---|
| happy | Auth / Workout / Planner / Meals | sign up -> sign out -> sign in; template; routine -> week card; meal listed + counted |
| unhappy | Auth | wrong password; existing email on sign up; invalid email -> error shown, stays on sign-in |
| | Template | no name / no exercise -> Save template disabled |
| | Planner | split with no days -> "Pick at least one training day..." |
| boundary | Planner | target stops at 1 and 7; day time stops at 05:00 / 23:00; split max 6, min 1 |
| | Auth | password 5 chars rejected, 6 accepted |
| | Meals | 0 kcal ok; 2147483647 ok; 2147483648 rejected |
| edge | Planner | no templates -> "Create a workout template first"; skip/undo; move/reset; plan on rest day/remove |
| | Meals | blank macros count as 0 |
| invalid | Meals | kcal/P/C/F `-5`, `3.5`, `abc`, `!@#`, emoji, spaces -> Add disabled |
| | Text fields | special chars, emoji, 200-char string in template / meal name / email -> saved + shown, or a clear error |

## Checklist

- [x] Emulator switch (debug only) + debug network config
- [x] `firebase.json` emulators
- [x] `scripts/e2e.sh` (start or reuse emulators, install, run, stop; `E2E_DEVICE`, `--studio`)
- [x] Happy flows 01-05 green (2026-11-29)
- [x] Unit test for `E2eMode.useEmulators` (`data/E2eModeTest.kt`, 4 tests green)
- [x] #80 body: matrix + decisions (posted 2026-11-29; Checks section kept, nothing ticked - that's `/verify`)
- [ ] Tagged flows: [x] happy [x] unhappy [x] boundary [x] edge [x] invalid; findings listed above
- [x] Docs + `.gitignore`; `test lint assembleDebug` green
- [x] `/verify`, commit, draft PR #81
- [ ] User: Manual steps, CI green -> PR ready, card In Review, merge on "merge"
