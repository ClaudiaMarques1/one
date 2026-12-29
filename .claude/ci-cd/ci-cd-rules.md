# CI/CD Rules

## CI - `.github/workflows/unit-tests.yml`

| Trigger | Condition |
|---|---|
| `pull_request` | targeting `develop`, `master`, `release/**` or `hotfix/**` |
| `push` | `develop`, `master` (a release branch is covered by its PR into `master`) |
| `workflow_dispatch` | manual re-run from the Actions tab |

Three parallel jobs on `ubuntu-latest`, each: checkout -> `gradle/actions/setup-gradle` (caches
`~/.gradle`, including the JDK 25 daemon toolchain) -> placeholder `app/google-services.json` (shared
composite action `.github/actions/placeholder-google-services`) -> one Gradle task:

| Job | Runs | On failure |
|---|---|---|
| `test` | `scripts/tests/release-test.sh`, then `./gradlew test` | uploads `app/build/reports/tests/testDebugUnitTest/` as `unit-test-report` |
| `lint` | `./gradlew lint` (Android Lint + ktlint against the baseline) | uploads `lint-results-debug.html` as `lint-report` |
| `build` | `./gradlew assembleDebug` | - |

They mirror the Automated items of a ticket's checklist (`.claude/rules/test-execution.md`). Job names
are the status-check names - renaming one breaks a branch-protection rule that requires it.

- No `actions/setup-java` and no repository secrets: the runner's preinstalled JDK launches the
  wrapper, which provisions JDK 25 itself via `gradle/gradle-daemon-jvm.properties`. If that
  download proves flaky, add `setup-java` with JDK 25 - don't downgrade the toolchain.
- `app/google-services.json` is gitignored, so CI writes a placeholder (dummy project, package
  `app.theone.android`, one web OAuth client for `R.string.default_web_client_id`). CI never
  reaches Firebase. A build that needs real Firebase (e.g. `assembleRelease`) needs the real
  file as a repository secret - that's its own ticket.
- `gradlew` and `scripts/*.sh` must stay executable in git (`100755`); fix with
  `git update-index --chmod=+x <file>`.
- Required status checks on `master` are set in the GitHub ruleset `Protect master`, not in code; `develop` has none.

## E2E on demand - `.github/workflows/e2e.yml` (#92)

Only `workflow_dispatch`, never on PRs or pushes, not a required check. Start it from the Actions tab or with
`gh workflow run e2e.yml --ref <branch> -f run=<what>`; `run` is `smoke` (default), `all` or sections (`meals,diary`).

- One job: build the APK, install Maestro and the Firebase CLI (versions pinned in the file), boot an API 34 emulator,
  then `scripts/e2e.sh`. With `CI` set the script skips the Google sign-back-in.
- The `e2e-report` artifact has the report, screenshots and logs. No secrets: placeholder config, `demo-one` project.
- Keep the Maestro and Firebase versions in step with the README table.

## Releases

Process: `docs/releases/README.md`. Both workflows run `scripts/release-check.sh`.

| Workflow | Trigger | Does |
|---|---|---|
| `release-check.yml` | PR into `master` | Fails unless branch, `versionName`, `versionCode`, notes, index row and title agree, with no `TODO` left |
| `release.yml` | tag `X.Y.Z` pushed | Checks the tag is on `master`, creates the GitHub release from the notes, opens the `chore/back-merge-X.Y.Z` -> `develop` PR |

- `release.yml` is the only workflow with write permissions, and uses the built-in token, no secret. Opening the PR
  needs the repo setting "Allow GitHub Actions to create and approve pull requests"; without it the step only warns.
- The PR title and branch name reach the script through `env`, never inside `run:` text.

## Local equivalents

```
scripts/tests/release-test.sh        # release rules, runs in the test job
./gradlew test lint assembleDebug    # what the three CI jobs run
scripts/emulator.sh                  # boot Pixel_7 if needed, install + open the app for manual testing
scripts/e2e.sh                       # Maestro E2E flows vs the Firebase emulators (#80); in CI on demand
```

## Not in CI (separate tickets)

`connectedAndroidTest` (needs an emulator), `assembleRelease` (#14, R8) and a coverage report (#37 Phase 2).
