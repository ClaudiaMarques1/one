# #143 Restructure into backend/ and frontend/

The user changed the target on 2026-12-29 after seeing step 1. This replaces the `api/` layout in the ticket.

## Target

- Two top-level parents, `backend/` and `frontend/`, each split by component. No `backend/` or `frontend/` folder below them.
- `backend/database/<component>/` holds the data access: repository interfaces, `dao/`, `dto/`.
- General helpers in `backend/utils/` and `frontend/utils/`; a component gets its own `utils/` or `libs/` only when needed.
- No behaviour changes: files move, packages and imports follow.

## Decisions

- Each old nested `backend/` went to `backend/<component>/`, ViewModels included. The ticket had approved ViewModels in
  `frontend/<section>/viewmodels/`; the new layout replaces that. **The user still has to confirm this one.**
- Parts stay nested (`diary/journal/`, `workout/sessions/`).
- `ui/` is now `frontend/shared/` (the name from the ticket) with `theme/`; its small helpers are in `frontend/utils/`.
- `formatDisplayDate` is in `backend/utils/`: both sides use it, and `backend/` never imports `frontend/`.
- `notifications/` does not move: Android stores the worker's class name.
- `AuthViewModel` and `GoogleAuthClient` still call `FirebaseModule` themselves; changing that is not a move.

## Checklist

- [x] Mixed files split, so stored models don't depend on screen logic
- [x] Data access in `backend/database/`
- [x] Everything else in `backend/<component>/` and `frontend/<component>/`
- [x] Keep rules, ktlint baseline, E2E section map, `architecture.md`, `CLAUDE.md`, README and skills updated
- [x] Same 621 tests as before, lint, debug and release builds, smoke test
- [ ] Ticket text updated to this layout; PR into `develop`
- [ ] Next: split the largest screens (`CalendarScreen.kt` first) into `components/`
