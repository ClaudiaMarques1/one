# 189 - Deleting a session from Session detail returns to Home

Ticket: https://github.com/ClaudiaMarques1/one/issues/189. Branch `feature/cmarques/189-delete-session-back` from `develop`.

## Cause

Delete went back twice: `deleteSession(onDeleted = onBack)`, and the screen's own "session is gone" effect. The second step
left the Workout tab for Home. Reproduced by `SessionDetailScreenTest` (2 steps back instead of 1).

## Decision

Delete only deletes; the effect in `SessionDetailScreen` is the one place that goes back. It also covers a session deleted
elsewhere. A failed delete keeps the session, so the screen stays and shows the error.

## Checklist

- [x] Screen test failing first, then the fix
- [x] `/verify`: test, lint, assembleDebug, install, smoke; QA pass 3 of 3
- [x] Screenshots, commit, push, draft PR #194
- [ ] User: Manual steps; CI

## Next step

The user's Manual steps and CI; then tick the PR items, mark it ready, card to In Review.
