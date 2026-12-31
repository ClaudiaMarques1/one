# CLAUDE.md

Guidance for Claude Code working in this repo — `one`, a Kotlin/Compose/Firebase gym-and-life
Android app (package `app.theone.android`).

## Terminal Commands

```
./gradlew assembleDebug          # build debug APK
./gradlew installDebug           # build + install on connected device/emulator
./gradlew test                   # JVM unit tests
./gradlew lint                   # static analysis
./gradlew connectedAndroidTest   # instrumented tests (needs a connected device/emulator)
```

The Gradle daemon uses a self-provisioning JDK-25 toolchain
(`gradle/gradle-daemon-jvm.properties`) — it downloads on first build. `./gradlew` itself still
needs a JDK to launch: if `JAVA_HOME` is unset, use Android Studio's `jbr` (see test-execution.md).

## Architecture Overview

Single `:app` module, two top-level parents under `app/src/main/kotlin/app/theone/android/`, each split by component - no `domain/`, no `di/`:

```
backend/<component>/   ViewModels and logic: auth, calendar, dashboard, diary, exercise, meals, settings, workout
backend/database/      FirebaseModule (only Firebase singleton); <component>/ repository interfaces, dao/ reads + writes, dto/ stored models
backend/utils/         helpers used across components
frontend/<component>/  screens, sheets, cards and their labels - same components
frontend/navigation/   bottom nav destinations (per-section accent colors) and NavHost
frontend/shared/       shared UI and the Compose theme (theme/)
frontend/utils/        units, week start, version and profile labels for the screens
notifications/         reminder channel, worker + scheduler: must not move, WorkManager stores the worker class name
```

A component's parts are nested folders (`diary/journal/`, `workout/sessions/`). `backend/` never imports `frontend/`.

## Key Constraints

- **Dependency versions**: `gradle/libs.versions.toml` (version catalog) only — never a literal
  version string in `app/build.gradle.kts`.
- **Data access**: only repositories touch `FirebaseModule` (`backend/database/FirebaseModule.kt`, the sole
  singleton — `object FirebaseModule` with `auth`/`firestore` as lazy vals). ViewModels and
  composables never call Firestore directly.
- **Reads/writes**: reads use `callbackFlow` + `.addSnapshotListener` + `awaitClose`; writes use
  `suspend fun` + `.await()` (see `backend/database/workout/dao/FirestoreStrengthRepository.kt`).
- **Firestore models**: all fields defaulted; repositories apply `.copy(id = doc.id)` after `toObject()`.
- **State**: ViewModels expose `stateIn(..., WhileSubscribed(5000), <empty>)`; composables only render.
- **Theme**: Material3, `SectionTheme` per-feature accent colors.
- **`minSdk = 24`.**
- **Never read or echo `app/google-services.json`** — the Firebase client config; gitignored and
  local-only (CI writes a placeholder). Treat it as off-limits content.
- **Naming**: `PascalCase` composables, `lowerCamelCase` members. Plain hyphens, no em-dashes.
- **Known limitations**: see README's Status section — don't treat those as fresh bugs to fix
  unprompted or duplicate into new issues.

See `.claude/rules/architecture.md` for the invariants and reference implementations behind these
rules.

## Git Flow

- `develop` is the default branch; PRs target it. `master` only takes release PRs (`docs/releases/README.md`).
- Branches: issue work uses `feature/<user>/<issue>-<kebab>` (e.g. `feature/cmarques/25-ci-unit-tests`);
  other work `feat|fix|chore|docs|test/<kebab-description>`.
- Conventional Commits. **No `Co-Authored-By:` trailers** on this repo — this overrides any
  default attribution guidance (see `.claude/agents/agents.md`).
- Never commit directly on `develop` or `master`. Branches aren't deleted after merge — keep all
  branches; only branch fresh for a new big milestone or feature, not every small fix.

## CI

`.github/workflows/unit-tests.yml` runs `test`, `lint`, `assembleDebug` jobs on PRs and `develop`/`master` pushes.

## On-Demand Docs

Not `@`-imported (0 tokens until read) - open the one that matches the task:

- `.claude/rules/test-execution.md` — checks per change type (unit tests for every app change, `scripts/e2e.sh --smoke` once per ticket), ticket workflow, known failures.
- `.claude/rules/security.md` — project checklist used by `/security-review` (review + pen test, reports in `docs/security/`).
- `.claude/rules/self-healing.md` — where a correction goes, and the format for a new rule.
- `.claude/ci-cd/ci-cd-rules.md` — CI triggers, job, placeholder config, local equivalents.
- `.claude/skills/skills.md` — every skill, its trigger, and its branch restrictions.
- `docs/flowcharts/README.md` - screens, data flow, storage and release charts; update it when a change makes one wrong.
- `.claude/notes/` — non-obvious gotchas (What / Why it matters / Reference).
- `.claude/plans/` — one plan per issue/branch (decisions, checklist, next step); read at session start.

`.claude/settings.json` holds shared, committed permissions; `.claude/settings.local.json` is
personal and gitignored.

## Imports

@.claude/agents/agents.md
@.claude/rules/architecture.md
