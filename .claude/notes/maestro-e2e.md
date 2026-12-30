# Maestro E2E gotchas

**What:** Things that make a Maestro flow fail against this app for reasons other than an app bug (#80):

- **One Maestro per device.** Maestro Studio (desktop, even in the tray) + the CLI = `DeviceServerDiedException`.
  Studio's screen streaming is blocked on this machine anyway (Windows code integrity stops its
  `simulator-server.exe`), and CLI 2.x has no browser Studio (`maestro studio` only links the desktop app).
- **`hideKeyboard` on Android is Back.** With no keyboard open it leaves the screen (or the app). Only call it
  right after typing, or guarded (`runFlow: when: notVisible: <something the keyboard covers>`).
- **Labels drawn above a field** (`LabeledField` in the template builder) aren't the field - tap
  `below: "<label>"`. In-field `label =` texts (Meals, sign-in) are fine to tap while the field is empty;
  once it has a value, tap the value (`foods-happy`, #132).
- **Compose buttons:** `enabled` sits on the Button node, its Text child always reports enabled - assert
  `containsChild: "<label>"` + `enabled: false`. `enabled: true` didn't match (2.12.1): prove enabled by
  tapping and checking the result.
- **Regex everywhere:** `assertVisible`/`tapOn` text is a full-match regex - escape `$ ^ * ( ) + ?`, and use
  single quotes for `\s` (YAML double quotes reject it).
- **Text that appears twice** (search box + result row): tap a unique label (an icon's contentDescription).
- **Back from a picker re-focuses** the template name field and its keyboard covers Save.
- **A keyboard left open by one flow** can come back on the next flow's clean launch, focused on Email and
  covering the lower half of sign-in. `fresh-launch` waits for the logo ("One logo"), not a lower button, then
  closes the keyboard only if the sign-up link is hidden.
- **Emulator "failed to attach":** the app process sometimes never starts (blank screen 30 s+, no app log
  lines). Not the app - `subflows/fresh-launch.yaml` retries.
- Seeding through Firestore REST needs the project id from `google-services.json` (off-limits) - flows
  create their own data through the UI instead. Decision (#132): no seed data; every flow signs up its own account
  and makes what it needs, so any flow runs alone and in any order. Keep it that way for new flows.
- **After a run the flows leave the app signed in as an E2E user** (`…@one.test`, emulator-only), which can't
  save anything on the real project (`PERMISSION_DENIED`; 2026-12-11, and the user couldn't save entries on
  2026-12-12). `scripts/e2e.sh --restore` ends with `e2e/restore-real-account.yaml`: a normal launch with a clean
  state, then Continue with Google on the device's account.
  Without `--restore`, or when it prints "Couldn't sign back in", do that by hand: swipe the app away from recent apps, open it from its
  icon, then sign out and Continue with Google. Signing out alone keeps test mode (`MainActivity.restart()` passes the extras on), so
  Google sign-in fails with "Failed to connect to /10.0.2.2:9099" once the emulators have stopped (#125).
  The flows clear app state on every launch (`fresh-launch`), so local settings (theme, week start, cycle
  tracking) are back to defaults after a run.
- **"Pixel Launcher isn't responding"** can cover the app after many restarts, so a flow fails on a screen that did load. Look at
  the screenshot, close the pop-up and re-run (#155).

**Why it matters:** each of these cost a debugging round on 2026-11-25/29 and looks like an app bug at first.

**Reference:** `e2e/subflows/fresh-launch.yaml`, `e2e/flows/workout-happy.yaml`, `scripts/e2e.sh`,
plan `.claude/plans/80-e2e-maestro-local.md`.
