# #143 Restructure into api/ and frontend/

Approved as written by the user on 2026-12-29, including ViewModels in `frontend/<section>/viewmodels/`. One PR per step.
The target structure is in the ticket. No behaviour changes in any step.

## Step 1: data access into `api/` (branch `feature/cmarques/143-api-data-access`)

- `api/<section>/` holds the repository interfaces, `dao/` what reads and writes (Firestore, DataStore, web, assets),
  `dto/` the stored models. Flat per section: diary's four parts share `api/diary/`.
- `api/` never imports from a feature or `ui/`. Seven pieces were split out of mixed files first (own commits), so the move
  commit only relocates files: cycle settings, stored habit reminders, body check-in text, cardio defaults, cardio
  session text, the "no music app" value, the cardio activity's course list and target text.
- Stays in its feature until step 2: ViewModels, calculations, text, and `IngredientNutritionLoader` (it builds a
  calculator, not a stored model). `AuthViewModel` and `GoogleAuthClient` still call `FirebaseModule` themselves.
- `notifications/` does not move: Android stores the worker's class name.
- Fakes and model tests move with the class they belong to.

## Checklist

- [x] Mixed files split
- [ ] Files moved; `rules.keep`, ktlint baseline, `e2e-sections.sh` and docs updated
- [ ] Same 621 tests as before, lint, debug and release builds, smoke test
- [ ] PR for step 1 (`Part of #143`)
- [ ] Step 2: screens into `frontend/`, one section per commit
- [ ] Step 3: split the largest screens into `components/`
- [ ] Step 4: `architecture.md`, `CLAUDE.md`, README, skills
