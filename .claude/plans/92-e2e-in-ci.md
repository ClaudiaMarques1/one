# #92 E2E flows in CI, on demand

Branch `feature/cmarques/92-e2e-in-ci` from `develop` (0c69327, after #142 and #144).

## Decisions (approved by the user, 2026-12-29)

- `workflow_dispatch` only: never on PRs or pushes, not a required check.
- One input, `run`: `smoke` (default), `all`, or sections (`meals,diary`).
- Reuses `scripts/e2e.sh`, which skips the Google sign-back-in when `CI` is set. Placeholder Firebase config, no secrets.
- Report, screenshots and logs as the `e2e-report` artifact, kept 14 days.
- Firestore rules tests stay out (own Ideas card).
- GitHub shows "Run workflow" only once the file is on `develop`, so a temporary `push` trigger runs the smoke test on
  this branch while building. Remove it before review.
- Emulator: `reactivecircus/android-emulator-runner`, pinned to a commit. Maestro is checked against its SHA-256.

## Checklist

- [x] Workflow, script change, docs
- [x] Smoke run green on GitHub (run 52618659206: 9 min in all, the flow itself 2m 41s). The first run failed: the
      emulator action was pinned to v2.9.0, an old release; now v2.38.0.
- [x] Remove the temporary trigger
- [ ] PR (`Closes #92`)
- [ ] After the merge: start it once from the Actions tab
