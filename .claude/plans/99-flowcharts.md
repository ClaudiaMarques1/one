# 99 - Flowcharts of the app

Ticket: https://github.com/ClaudiaMarques1/one/issues/99. Branch `feature/cmarques/99-flowcharts` from `develop` (`aa19e88`).
Part of release 0.3.0, with #181.

## Decisions (user, 2026-12-30)

- One page, `docs/flowcharts/README.md`, approved as drafted: 13 charts of the frontend, the backend, storage and releases.
- Mermaid text instead of images: GitHub draws it, and a change is a few lines.

## Notes

- "Opening the app" shows the password rules at sign-up, which come with #181 (PR #184): merge that one first.
- Checked against the code: links between screens (`OneNavHost.kt`), ViewModels per screen, repositories per ViewModel, Firestore
  collections, reminders and sign-out.

## Checklist

- [x] Charts, links from README and CLAUDE.md
- [x] Every chart parses with Mermaid
- [x] Ticket `## Checks`, commit, push, draft PR
- [ ] User: the charts look right on GitHub; CI

## Next step

The user's Manual steps and CI, then merge after #181.
