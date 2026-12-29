# Releases

One document per release, named after its tag (`0.1.0.md`). It is written on the release branch and becomes
the body of the GitHub release.

| Release | Date | Notes |
| ------- | ---- | ----- |
| [0.1.0](0.1.0.md) | 2026-12-29 | First release: workouts, meals, diary, goals and calendar in one app |

## Versioning

`versionName` in `app/build.gradle.kts` is the version. Tags are the same number, with no `v`: `0.1.0`.

| Part  | Bumped for                         | Example                      |
| ----- | ---------------------------------- | ---------------------------- |
| Major | Launch-level change                | `1.0.0`: public launch       |
| Minor | A feature set                      | `0.2.0`                      |
| Patch | Hotfix only                        | `0.1.1`: fix on top of 0.1.0 |

`versionCode` goes up by exactly 1 per release, counted from `master`. The script sets both.

## When to release

- **Release:** about 3 to 6 finished cards that belong together, or once a month when work is slow. Small releases
  are easier to test, and it's easier to find what broke something.
- **Hotfix:** only for something broken in the released version that can't wait. Other fixes go in the next release.

Every release and hotfix has its own ticket, `chore(release): X.Y.Z`, linked with its PR. `master` only changes
through that PR.

## Release

1. **Cut the branch** from an up-to-date, green `develop`:

   ```bash
   git switch develop && git pull
   git switch -c release/X.Y.Z
   ```

2. **Prepare it** with `/release` in Claude Code. It bumps the version, writes the notes, waits for your
   approval, then pushes, creates the release ticket and opens the PR into `master`. Without Claude: run `scripts/release-prepare.sh`
   and follow the steps it prints.
3. **Stabilise.** CI and the Release check run on the PR. Only fixes for this release go on the branch, through
   `fix/` PRs into `release/X.Y.Z`. New work keeps going to `develop`.
4. **Merge** the PR with **Create a merge commit** - never squash or rebase, or `develop` and `master` diverge.
5. **Tag** the merge commit. Pushing the tag publishes the release:

   ```bash
   git switch master && git pull
   git tag -a X.Y.Z -m "X.Y.Z"
   git push origin X.Y.Z
   ```

   The Release workflow checks the tag, creates the GitHub release and opens the `master` -> `develop` PR.

6. **Merge back.** Merge that PR with a merge commit. **Don't click "Delete branch"** - the branch is `master`.
   If the workflow couldn't open it:
   `gh pr create --base develop --head master --title "chore(release): merge X.Y.Z back into develop"`.
7. **Manual steps.** Do the ones listed in the notes, such as deploying `firestore.rules`.
8. **Close the release ticket** by hand: GitHub only closes tickets by itself for PRs into `develop`.

## Hotfix

Same steps, cut from `master` with the patch bumped:

```bash
git switch master && git pull
git switch -c hotfix/X.Y.Z
```

Run `/release`, commit the fix on the branch, describe it in the notes, and continue from step 3. If a release
branch is open at the same time, merge `master` into it after the hotfix and raise its `versionCode` by 1.

## Automation

| Piece                                 | Does                                                                      |
| ------------------------------------- | ------------------------------------------------------------------------- |
| `scripts/release-prepare.sh`          | Version bump and draft notes on the current branch; never pushes          |
| `scripts/release-check.sh`            | The checks behind both workflows                                          |
| `.github/workflows/release-check.yml` | Gates every PR into `master`                                              |
| `.github/workflows/release.yml`       | On `X.Y.Z` tags: verifies, GitHub release, back-merge PR                  |
| `scripts/lib/release.sh`              | Shared rules, tested by `scripts/tests/release-test.sh` (runs in CI)      |

## One-time setup (repo owner)

- Settings -> Actions -> General: enable "Allow GitHub Actions to create and approve pull requests", so the
  workflow can open the back-merge PR.
- Settings -> Rules -> `NoDeletion`: add `master` and `develop` as target branches and set it to Active.
