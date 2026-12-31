# One

**One** is an Android app for tracking gym and life in one place - workouts, calendar, meals, and diary.

**Latest release:** [0.1.0](docs/releases/0.1.0.md) (2026-12-29) · [All releases](docs/releases/README.md) ·
[Testing](docs/testing/README.md) · [Security](docs/security/README.md) · [Flowcharts](docs/flowcharts/README.md)

Built with **Kotlin** and **Jetpack Compose** on the client and **Firebase** (Authentication + Cloud
Firestore) as the backend, in a single module split into `backend/` and `frontend/`.

---

## CI/CD

GitHub Actions (`.github/workflows/unit-tests.yml`) runs three jobs on every PR and on pushes to
`develop`/`master`: `test` (unit and screen tests), `lint` (Android Lint + ktlint) and `build` (`assembleDebug`).
Three more workflows:

| Workflow | Runs |
| -------- | ---- |
| `e2e.yml` | The end-to-end flows on an Android emulator, only when someone starts it |
| `release-check.yml` | On PRs into `master`: branch name, version and release notes |
| `release.yml` | When a version tag is pushed: creates the GitHub release and the PR back into `develop` |

The same checks run locally:

```bash
./gradlew assembleDebug          # build debug APK
./gradlew installDebug           # build + install on a connected device/emulator
./gradlew test                   # unit and screen tests, no device needed
./gradlew lint                   # static analysis (Android Lint + ktlint)
./gradlew connectedAndroidTest   # instrumented tests (needs a device/emulator)
scripts/emulator.sh              # boot the Pixel_7 AVD if needed, install + open the app
scripts/ui.sh dump               # drive the app on the emulator (tap / type / swipe / shot) - the /verify QA pass
scripts/e2e.sh --smoke           # quick end-to-end check
scripts/pen-test.sh              # attack the Firestore rules on the local Firebase emulators
```

Each change is tracked as an issue with a checklist of automated and manual checks; see
`.claude/rules/test-execution.md`.

---

## Project Structure

```bash
.
├── app/                                          # the only Gradle module
│   ├── src/main/kotlin/app/theone/android/
│   │   ├── backend/                             # ViewModels and logic, one folder per component (auth, diary, meals, ...)
│   │   │   ├── database/                        # All reads and writes: FirebaseModule; <component>/ interfaces, dao/, dto/
│   │   │   └── utils/                           # Helpers used across components
│   │   ├── frontend/                            # Screens, same components as backend/
│   │   │   ├── navigation/                      # Bottom nav destinations (per-section accents) + NavHost
│   │   │   ├── shared/                          # Shared UI and Compose theme (theme/)
│   │   │   └── utils/                           # Units, week start, version and profile labels
│   │   ├── notifications/                       # Habit reminders (WorkManager), Do Not Disturb in workouts
│   │   └── MainActivity.kt
│   ├── src/main/assets/                          # Exercise catalog, ingredient nutrition, tips and guides
│   ├── src/main/res/                             # strings.xml, themes, launcher icons
│   ├── src/test/                                 # JVM unit tests and screen tests
│   ├── src/androidTest/                          # Instrumented tests
│   └── build.gradle.kts
│
├── gradle/
│   ├── libs.versions.toml                        # Version catalog - the only place versions live
│   └── gradle-daemon-jvm.properties              # Self-provisioning JDK 25 toolchain
│
├── docs/                                         # Releases, testing, security, flowcharts, ideas and screenshots per ticket
├── e2e/                                          # Maestro end-to-end flows
├── scripts/                                      # Emulator, E2E, pen test and release scripts
├── .github/workflows/                            # CI, E2E on demand, release checks
├── .claude/                                      # Claude Code rules, skills and agent guidance
├── firebase.json                                 # Firestore rules and the local emulators
├── firestore.rules                               # Per-user data scoping, enforced server-side
└── README.md
```

The code has two parents, `backend/` and `frontend/`, each split by component; there is no `domain/` and no `di/`.
Repositories and stored models live in `backend/database/<component>/`. `backend/` never imports `frontend/`. See
`.claude/rules/architecture.md` for the invariants and reference implementations.

---

## Tech Stack

### Build

| Layer                | Technology                              | Version          |
| -------------------- | --------------------------------------- | ---------------- |
| Language             | Kotlin                                  | 2.1.0            |
| Build system         | Gradle (Android Gradle Plugin)          | AGP 9.4.0        |
| JDK toolchain        | Self-provisioning Foojay toolchain      | JDK 25           |
| Java source/target   | Java compatibility level                | 11               |
| Newer Java APIs      | Core library desugaring (`java.time`)   | 2.1.5            |
| Code style           | ktlint (Gradle plugin + CLI)            | 12.1.1 + 1.0.1   |
| SDK levels           | `minSdk` / `targetSdk` / `compileSdk`   | 24 / 37 / 37     |

### App

| Layer                | Technology                              | Version          |
| -------------------- | --------------------------------------- | ---------------- |
| UI toolkit           | Jetpack Compose (Material 3)            | BOM 2024.12.01   |
| Material components  | com.google.android.material             | 1.12.0           |
| Navigation           | Navigation Compose                      | 2.8.5            |
| Lifecycle / ViewModel| androidx.lifecycle (+ savedstate)       | 2.8.7            |
| Core KTX             | androidx.core:core-ktx                  | 1.13.1           |
| Activity Compose     | androidx.activity                       | 1.9.3            |
| Splash screen        | androidx.core:core-splashscreen         | 1.0.1            |
| Auth                 | Firebase Authentication                 | BOM 33.7.0       |
| Google Sign-In       | Credential Manager + googleid           | 1.3.0 + 1.1.1    |
| Barcode scanner      | Google code scanner (Play services)     | 16.1.0           |
| Database             | Cloud Firestore                         | BOM 33.7.0       |
| Coroutines interop   | kotlinx-coroutines-play-services        | 1.9.0            |
| Image / GIF loading  | Coil 3                                  | 3.0.4            |
| Background work      | WorkManager                             | 2.12.0           |
| Local settings       | DataStore Preferences                   | 1.1.1            |
| Drag to reorder      | sh.calvin.reorderable                   | 2.4.3            |
| Google Services      | com.google.gms.google-services plugin   | 4.4.2            |

### Testing

| Layer                | Technology                              | Version          |
| -------------------- | --------------------------------------- | ---------------- |
| Unit tests           | JUnit 4                                 | 4.13.2           |
| Coroutine tests      | kotlinx-coroutines-test                 | 1.9.0            |
| Screen tests         | Compose UI test + Robolectric           | BOM + 4.18.1     |
| Instrumented tests   | androidx.test.ext:junit                 | 1.1.5            |
| UI tests             | Compose UI test + Espresso              | BOM + 3.5.1      |
| End-to-end tests     | Maestro CLI + Firebase Emulator Suite   | 2.12.1 / 15.37.0 |

> All Gradle versions live in `gradle/libs.versions.toml` (the E2E tools are CLIs, not Gradle dependencies). Never put a literal version string in
> `app/build.gradle.kts`.

---

## Setup

### Prerequisites

1. **Android Studio** - latest stable, with the Android SDK for API 37 installed.
2. **JDK** - none needed locally. The Gradle daemon provisions its own JDK 25 toolchain
   (`gradle/gradle-daemon-jvm.properties`); it downloads on first build.
3. **A device or emulator** running Android 7.0 (API 24) or newer.
4. **Firebase CLI** (optional - to deploy Firestore rules and for the E2E emulators) -
   `npm install -g firebase-tools`.
5. **Maestro CLI** (optional, E2E only) - see [End-to-end tests](#end-to-end-tests-e2e).

### Clone & Open

```bash
git clone https://github.com/ClaudiaMarques1/one.git
cd one
```

Open the project in Android Studio, or build straight from the command line.

### Firebase Configuration

1. Create a Firebase project and add an Android app with package name `app.theone.android`.
2. In Firebase Console -> Authentication -> Sign-in method, enable **Email/Password** and **Google**.
3. Add your debug (and later release) keystore SHA-1 under Project settings -> your Android app ->
   SHA certificate fingerprints. Get it with:

   ```bash
   ./gradlew signingReport
   ```

4. Download `google-services.json` from Firebase and place it at `app/google-services.json`.
5. Deploy the Firestore security rules so per-user scoping is enforced server-side, not just by
   convention in the client:

   ```bash
   firebase login
   firebase use <your-firebase-project-id>
   firebase deploy --only firestore:rules
   ```

### Build & Run

```bash
./gradlew installDebug
```

### Run Tests

```bash
./gradlew test                   # JVM unit tests and screen tests (no device needed)
./gradlew connectedAndroidTest   # instrumented tests (device/emulator required)
./gradlew lint                   # static analysis
scripts/e2e.sh                   # end-to-end flows (see below)
```

Which kind of test to write, and how to write a screen test: [`docs/testing/README.md`](docs/testing/README.md).
Security reviews and pen test reports: [`docs/security/README.md`](docs/security/README.md).

### End-to-end tests (E2E)

[Maestro](https://maestro.dev) flows in `e2e/flows/` drive the real debug app on an emulator against the
local **Firebase Emulator Suite** (Auth + Firestore, project `demo-one`) - no real Firebase data, no secrets.

```bash
scripts/e2e.sh --smoke                  # quick check, once per ticket: sign up and two real saves
scripts/e2e.sh --changed                # smoke + the sections this branch changed (--plan: only print them)
scripts/e2e.sh --section meals,diary    # auth, dashboard, calendar, workout, meals, diary
scripts/e2e.sh --include-tags happy     # by kind: happy, unhappy, boundary, edge, invalid
scripts/e2e.sh                          # every flow - on request only
scripts/e2e.sh e2e/flows/foods-happy.yaml   # one flow
scripts/e2e.sh --restore --smoke        # sign back in with the device's Google account afterwards
```

A run turns the emulator's animations off and puts them back at the end. It leaves the app signed in as a test user, unless
you add `--restore`.

The script installs the debug build, starts empty emulators (or reuses running ones), runs the flows, stops
what it started, and writes a pass/fail page to `build/e2e/report.html`. Failure screenshots land in
`~/.maestro/tests/<run>/`. Each flow signs up its own `e2e-<timestamp>@one.test` account; shared steps
(sign up, sign out, create a template...) are in `e2e/subflows/`.

Needs a booted emulator (`scripts/emulator.sh`), the **Firebase CLI** (`npm install -g firebase-tools`) and
the **Maestro CLI** (unzip a release from github.com/mobile-dev-inc/maestro to `~/maestro`). Both run on
Android Studio's JDK, which the script picks up. Close Maestro Studio first - only one Maestro can drive a
device. To run them on GitHub instead: Actions tab -> **E2E** -> **Run workflow** (`smoke`, `all` or sections); the report
is attached to the run. Google Sign-In isn't covered (it can't run against the emulator).

The app only talks to the emulators when a **debug** build is launched with the `e2e=true` extra (Maestro
does this); a normal launch, and every release build, uses the real project.

---

## Configuration

This app has no `.env` file. Configuration lives in these files:

| File                                | Purpose                                                                 |
| ----------------------------------- | ----------------------------------------------------------------------- |
| `app/google-services.json`          | Firebase client config (project id, API key, OAuth client ids). Generated by Firebase Console - never hand-edit, never paste its contents anywhere. |
| `app/build.gradle.kts`              | `applicationId`, `versionName`, `versionCode`, SDK levels.              |
| `gradle/libs.versions.toml`         | Every dependency and plugin version.                                    |
| `gradle.properties`                 | Gradle JVM args and configuration cache.                                |

Permissions declared in `app/src/main/AndroidManifest.xml`:

```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />          <!-- habit reminders -->
<uses-permission android:name="android.permission.VIBRATE" />                     <!-- rest timer -->
<uses-permission android:name="android.permission.ACCESS_NOTIFICATION_POLICY" />  <!-- Do Not Disturb in workouts -->
```

> **Note:** without `app/google-services.json`, the build fails at the `google-services` plugin step -
> authentication and Firestore cannot be configured at all.

---

## Key Features

### Authentication

- Firebase Authentication with **email/password** and **Google Sign-In** (via Credential Manager +
  `googleid`), handled by `backend/auth/GoogleAuthClient.kt`
- New passwords need at least 8 characters, with an uppercase letter, a lowercase letter, a number and a special character
  (`PasswordRules.kt`). Set the same rules in Firebase Console -> Authentication -> Settings ->
  Password policy, without "force upgrade on sign-in"
- **Forgot password?** on the sign-in screen emails a link to choose a new one; the message is the same for an email without
  an account
- Sign-in renders on a fixed black-and-white screen, independent of the rest of the app's theme
- Signing out removes the user's data from the phone: the offline copy, reminders and personal settings. It asks first when
  changes made offline aren't saved yet. Reminders come back after signing in again
- Errors surface through `AuthViewModel`'s `_authError: MutableStateFlow<String?>`, wrapped in
  `runCatching { }.onFailure { }`

### Home

- **Today** - calories left (or how far over), macros and water for the day, against the training or rest-day targets
- **Up next** - the next planned workout or cardio activity, with Start when it is today
- **This week** at a glance, Meals and Diary tiles, and your goals: tap to cross off today's
  habits and open tasks
- A **tip** you can save and four **nutrition guides**, each with its own page
- The profile picture (account photo, or initials) opens the **profile drawer**: Account details (name, email,
  sign-in method, Change password for email accounts, Sign out), Settings, Support, FAQ, Contact us and Report a problem

### Settings

Stored on the device with DataStore, so they work offline.

| Where | What you can set |
| ----- | ---------------- |
| Top level | Theme (Light / Dark / System) and the day the week starts on |
| Workout | Rest timer vibration, default rest timer, Do Not Disturb during workouts, music app, kg / lb, km / miles |
| Meals | Slots and their times, training and rest-day targets (macros as a percentage split), water goal, litres / UK fl oz, kcal / kJ |
| Diary | cm / inches, menstrual cycle tracking and the usual cycle length |
| About | Terms, privacy policy, a link to TheMealDB (where the recipes and photos come from) and the app version |

Data is always stored in metric; units only change what is shown and typed.

### Help

- An info button in each section opens a short guide; **Support** in the profile drawer lists them all
- **Contact us** and **Report a problem** save the message to Firestore. Forwarding it by email isn't built yet

### Workout - Strength Training

- **Home** - workouts this week, template cards (exercise and set counts, last done, Start) and the
  three most recent sessions with set count and duration. A session opens its details: sets, records,
  comparison with last time, Edit sets and Repeat workout
- Build reusable **templates** (name, optional description, exercise list) with drag-to-reorder
  (`sh.calvin.reorderable`), picking exercises from a body-part rail with selection counts, a search
  across all categories, thumbnails and a tray of picks
- **Start** opens a sheet with each exercise's last-time summary; the active workout shows a Previous
  column, kg/reps fields, a tick per set (empty fields fill from Previous), elapsed time and progress
- Tapping an exercise shows its demo GIF. While a workout runs, a bottom bar opens Notes, Music and Settings
  (Watch is there for later)
- Ticking a set starts that exercise's rest timer (Off to 3:00, chosen per exercise and remembered on
  the template) in a floating bar with -30/+30/Skip and a vibration when it ends
- Exercise menu to duplicate or remove, long-press a set to remove it, add exercises mid-session;
  Finish logs only the ticked sets and asks whether the template keeps all its sets or only those
- The active session is held in a `SavedStateHandle`, so it survives rotation and process death
- Finishing a session writes the session to history **and** carries the performed reps/weight back
  onto the template in a single Firestore **transaction**
  (`FirestoreStrengthRepository.addSessionAndUpdateTemplate`), so a partial failure applies neither write

### Workout - Cardio

- Seven activities: Running, Walking, Treadmill, Cycling, Cross trainer, Rowing and Jumping
- Guided courses: Stay Fit, Fat Burner, intervals (1-1, 1-2, 1-4), 5K and 10K, plus a **Steps** course with a goal
  you choose (Running, Walking, Treadmill and Cross trainer)
- The running course shows the current step, its target and the time left; saving it adds it to the Calendar
- Distance, steps and calories are estimates. Heart rate stays empty until a sensor can be connected

### Workout - Training Planner

- **Training plan sheet** (Calendar -> Training this week -> Edit routine): repeat **by weekday** (a
  template and time per day) or as a **rotating split** (training days, an A-F order of templates, one
  start time), plus a weekly target and how long it runs: forever, or 1-52 weeks. Save plan stores a new routine
  version from today, so past days keep the plan they had; editing a running plan keeps its end date
- **Training this week** card in Calendar: `N of T done · M more planned`, progress bars and the routine;
  "Plan ended" once the last week is over
- **Day editor** (a day in Calendar, or a row in the sheet's Upcoming tab): change the workout or time
  for that day only, move it to a free day this week, skip it (a split's order carries on), reset, or
  plan a workout on a rest day. Changes are one-off overrides on the session's original date
- **Cardio** can be planned like a template, per activity (Running, Cycling, ...), also without any templates
- A routine day whose template was deleted counts as a rest day
- Reminders and Google Calendar sync are planned next

### Calendar

- **Month** - stat tiles (workouts, diary entries, meals eaten / planned), each day tinted with
  diagonal bands for what it holds (workout, meals, diary), dashed outlines on **planned** and
  **missed** training days, and a day sheet with the training plan, workouts, cardio, meals and the diary entry
- **Week** and **Day** views with an agenda; a Today button returns to the current period. An empty day
  offers Log workout, Log meal (opens Meals on that date) and Diary entry
- With cycle tracking on: logged and predicted period days, and a card to log a start or an end

### Diary

- **Journal** - "+ Add Entry" opens a composer: emoji mood, 1-10 energy and sleep sliders, a tappable
  body silhouette (plus chips for back/glutes/hamstrings) to mark sore areas, and a one-line
  reflection prompt
- **Goals** - goals made of daily habits and one-off tasks. Tap one to cross it off, again to undo. A habit with
  several times is crossed off per time; habits start again every day, a task stays done
- **Body check-in** card on the Journal tab: weight, waist, chest, hips, arm and thigh (all optional, one
  check-in a day), the weight change since the last one, and a history with edit / delete
- **Cycle tracking** (off by default) - period flow and symptoms in a journal entry, shown in the Calendar.
  Predictions are a simple average, not medical advice

### Notifications

- A clock icon on a habit schedules a repeating local reminder inside that habit's time window
- `notifications/HabitReminderScheduler.kt` maps each `(habitId, timeOfDay)` pair to one unique
  `PeriodicWorkRequest` (24h period, `ExistingPeriodicWorkPolicy.REPLACE`), delivered by
  `HabitReminderWorker` on its own notification channel

### Meals

- **Food Diary** - a weekly timeline with a Rest day switch, a Week plan (copy days or the whole week,
  clear a day), Add meal (favourites, your recipes, your foods or a whole meal typed as new), eaten ticks, water, and a shopping
  list built from planned recipes
- **Recipes** - the recipes you write, Search Recipe (TheMealDB, with photos, suggestions by cuisine, and estimated calories and macros), and Foods.
  Adding a recipe to a day asks for the number of servings
- **Foods** - your own foods with calories and macros per 100 g / 100 ml (worked out per 1 g / 1 ml and per pack), added
  by hand, by word search or by barcode (both Open Food Facts). Values can be typed for 1, 100 or the whole pack, in g or ml. Hearted foods show in the Add sheet's
  Favourites. Recipes suggest the foods you saved for their ingredients
- Training / rest-day targets, slots and slot times live in Settings -> Meals. A training day is a day
  with a logged workout (decided in #80: Meals doesn't read training days from the plan)

### Theming

- Material 3 with `SectionTheme` per-feature accent colors carried across the bottom nav and each
  section's screens: Calendar orange, Workout blue, Meals green, Diary purple
  (`frontend/navigation/Destination.kt`)
- Light and dark mode, following the phone by default
- `MonochromeTheme` drives the black-and-white sign-in screen

### Exercise Catalog

The exercise picker is backed by a trimmed, English-only copy of the
[hasaneyldrm/exercises-dataset](https://github.com/hasaneyldrm/exercises-dataset) (~1,300 exercises),
bundled as `app/src/main/assets/exercises.json` (name, body part, equipment, target muscle,
instructions). Thumbnails and animated GIFs are **not** bundled - Coil loads them on demand from that
dataset's jsdelivr CDN mirror and caches them to disk, so they work offline after first viewing
without copying ~1,300 copyrighted media files into this repo. The media is (c) Gym Visual, used with
attribution shown in the picker; commercial reuse needs separate permission from Gym Visual, so this
is a development-time stand-in until custom exercise content is prepared for a published release.

---

## Data Model

All app data is per-user and lives under `users/{uid}/`:

| Collection                          | Written by                          | Model                    |
| ----------------------------------- | ----------------------------------- | ------------------------ |
| `users/{uid}/diaryEntries`          | `backend/database/diary/dao/FirestoreDiaryRepository.kt` | `DiaryEntry`             |
| `users/{uid}/bodyMeasurements`      | `backend/database/diary/dao/FirestoreBodyCheckInRepository.kt` | `BodyCheckIn` (doc id = date) |
| `users/{uid}/periods`               | `backend/database/diary/dao/FirestoreCycleRepository.kt` | `PeriodLog` |
| `users/{uid}/goals`                 | `backend/database/diary/dao/FirestoreGoalRepository.kt` | `Goal` (+ habits)        |
| `users/{uid}/habitChecks`           | `backend/database/diary/dao/FirestoreHabitCheckRepository.kt` | `HabitChecks` (doc id = date) |
| `users/{uid}/strengthSessions`      | `backend/database/workout/dao/FirestoreStrengthRepository.kt` | `StrengthSession`        |
| `users/{uid}/cardioSessions`        | `backend/database/workout/dao/FirestoreCardioRepository.kt` | `CardioSession`         |
| `users/{uid}/workoutTemplates`      | `backend/database/workout/dao/FirestoreWorkoutTemplateRepository.kt` | `WorkoutTemplate`     |
| `users/{uid}/trainingRoutines`      | `backend/database/workout/dao/FirestoreTrainingPlanRepository.kt` | `TrainingRoutine` (one version per start date) |
| `users/{uid}/trainingOverrides`     | `backend/database/workout/dao/FirestoreTrainingPlanRepository.kt` | `DayOverride` (keyed by the original date) |
| `users/{uid}/meals`, `favourites`, `water`, `mealDays` | `backend/database/meals/dao/FirestoreMealsRepository.kt` | planned / eaten meals, favourites, water, rest-day choice |
| `users/{uid}/recipes`, `shopping`   | `backend/database/meals/dao/FirestoreRecipesRepository.kt` | recipes, shopping list |
| `users/{uid}/foods`                 | `backend/database/meals/dao/FirestoreFoodsRepository.kt` | your foods: values per 100 g / ml, pack size, barcode |
| `users/{uid}/supportMessages`       | `backend/database/dashboard/dao/FirestoreSupportRepository.kt` | `SupportMessage` (sent from Contact us / Report a problem) |

Settings (theme, week start, units, workout, meal and diary settings) are stored
on the device with DataStore, not in Firestore.

### Access Rules

Only repositories touch `backend/database/FirebaseModule.kt` - the app's single singleton, exposing `auth` and
`firestore` as `by lazy` vals plus a `userCollection(name)` helper that resolves
`users/{uid}/<name>` and returns `null` when signed out. ViewModels and composables never call
Firestore directly.

- **Reads:** `callbackFlow` + `.addSnapshotListener` + `awaitClose`, bounded with `.limit()`
  (365 for the workout, cardio, diary and check-in logs, 100 for templates and goals)
- **Writes:** `suspend fun` + `.await()`
- **Models:** all fields defaulted; the repository applies `.copy(id = doc.id)` after `toObject()`
- **State:** ViewModels expose
  `stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), <empty>)`

### Security Rules

There are no schema migrations (Firestore is schemaless), but `firestore.rules` is versioned in the
repo and must be deployed for scoping to be enforced:

```bash
firebase deploy --only firestore:rules
```

```js
match /users/{uid}/{collection}/{docId} {
  allow read, write: if request.auth != null && request.auth.uid == uid;
}
```

> Client-side uid filtering is a convention, not a guarantee. Deploy the rules before putting real
> data in a project.

---

## Troubleshooting

### Build fails on `google-services`

- Confirm `app/google-services.json` exists and its `package_name` is `app.theone.android`
- Re-download it from Firebase Console after changing the package name or adding a SHA-1

### Google Sign-In fails or shows no accounts

- Add the debug keystore SHA-1 to the Firebase Android app (`./gradlew signingReport`)
- Confirm Google is enabled under Authentication -> Sign-in method
- Credential Manager needs a Google account on the device/emulator (use a Play Services image)

### Firestore reads return nothing

- Confirm the user is signed in - `FirebaseModule.userCollection()` returns `null` when signed out
- Confirm the rules are deployed (`firebase deploy --only firestore:rules`); a rules rejection shows
  as a `PERMISSION_DENIED` snapshot listener error

### Habit reminders don't fire

- Grant the `POST_NOTIFICATIONS` runtime permission (Android 13+)
- WorkManager is inexact by design; timing drifts, and aggressive OEM battery managers (e.g. Huawei)
  may kill background work entirely

### Gradle / toolchain issues

```bash
./gradlew --stop           # stop the daemon
./gradlew clean build      # clean rebuild
```

The first build downloads the JDK 25 toolchain - allow it network access.

---

## Contributing

1. Create a feature branch from `develop`
2. Make your changes, following `.claude/rules/architecture.md`
3. Write/update tests
4. Ensure everything passes: `./gradlew test lint`, then `scripts/e2e.sh --smoke` once, before the PR, for app changes
5. Submit a PR to `develop`

Commits follow **Conventional Commits**. This repo does **not** use `Co-Authored-By:` trailers.
Never commit directly on `develop` or `master`. Branches are not deleted after merge - branch fresh
for a new milestone or feature, not for every small fix.

### Branch Strategy

| Branch          | Purpose                            |
| --------------- | ---------------------------------- |
| `master`        | Production-ready releases          |
| `develop`       | Default branch; integration target |
| `feature/<user>/<issue>-*` | Work on a ticket        |
| `feat/*`        | New features without a ticket      |
| `fix/*`         | Bug fixes                          |
| `chore/*`       | Tooling, config, maintenance       |
| `docs/*`        | Documentation                      |
| `test/*`        | Test-only changes                  |
| `release/X.Y.Z` | Release preparation                |
| `hotfix/X.Y.Z`  | Urgent fix on top of a release     |

Branch names use a kebab-case description, e.g. `feature/cmarques/25-ci-unit-tests` or `feat/rest-timer-presets`.

---

## Git Branching & Release Workflow

This project follows a **feature -> develop -> release -> master** workflow with semantic versioning. Each release has its own ticket.

```text
feature/* ──┐
            ▼
        develop
            │
    (create release branch)
            │
            ▼
    release/X.Y.Z
            │
    (/release: version + notes)
            │
            ▼
         master ── tag: X.Y.Z
            │
    (merge back into develop)
            ▼
        develop
```

### Releasing

Cut `release/X.Y.Z` from `develop`, run `/release` (or `scripts/release-prepare.sh`) to bump the version and write
the notes, merge the PR into `master`, then push the tag `X.Y.Z`. The tag creates the GitHub release and opens the
PR that merges `master` back into `develop`.

Full steps, hotfixes, versioning and the list of releases: [`docs/releases/README.md`](docs/releases/README.md).

---

## Status

Version **0.1.0** is the first release. Every section works end-to-end with Firestore: Home, Calendar, Workout (Strength and
Cardio), Meals and Diary.

### Next

| Area | Planned |
| ---- | ------- |
| Workout | Reminders and Google Calendar for the training plan ([#101](https://github.com/ClaudiaMarques1/one/issues/101)), a Mobility tab ([#111](https://github.com/ClaudiaMarques1/one/issues/111)) |
| App | More languages ([#97](https://github.com/ClaudiaMarques1/one/issues/97)), guest mode ([#98](https://github.com/ClaudiaMarques1/one/issues/98)), terms and conditions ([#103](https://github.com/ClaudiaMarques1/one/issues/103)) |

All open work is in the [issues](https://github.com/ClaudiaMarques1/one/issues).

### Known limitations

- Diary entries created before the journal redesign show blank mood/energy/sleep fields - the schema
  changed and there is no migration.
- Habit reminders use WorkManager rather than exact alarms, so timing can drift, especially on OEMs
  that aggressively kill background work.
- ViewModels are tested against in-memory fake repositories; the Firestore implementations
  themselves (queries, the session+template transaction) aren't unit-tested.
- The sign-in screen stays black-on-white in dark mode - neither design handover covers it.
- Settings are only stored on the phone, so signing out resets them (except theme, week start and units), also for the same user.
- Open security findings: [`docs/security/README.md`](docs/security/README.md).
- Goals only show what is done today: there is no history, and a reminder still fires for a habit that is already done.
  Tasks have no due date or reminder.
- CI has no device on pull requests: instrumented tests (`connectedAndroidTest`) and on-screen checks stay manual,
  on the emulator. The E2E flows can be started by hand on GitHub.

---

## License

Copyright (c) 2026 Claudia Marques. All rights reserved. The code is public to view, but it may not
be copied, modified, redistributed or published without written permission - see [LICENSE](LICENSE).

## Third-party content

- **Exercise data** - `app/src/main/assets/exercises.json` comes from
  [hasaneyldrm/exercises-dataset](https://github.com/hasaneyldrm/exercises-dataset), MIT License
  (c) Hasan Emir Yildirim. The full notice is in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
- **Exercise GIFs** - not included in this repository (`exercises.json` only holds their paths). The
  media is (c) Gym visual - https://gymvisual.com/ - and is not covered by the MIT License. The app
  loads them from the dataset's CDN and shows the "(c) Gym visual" credit. It is personal and non-commercial; any
  commercial use needs permission from Gym visual.
- **Recipes and foods** - recipe search uses [TheMealDB](https://www.themealdb.com), and food search and barcodes use
  [Open Food Facts](https://world.openfoodfacts.org).
