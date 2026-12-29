# #143 Split the largest screens into components/

Last step of #143, after the move into `backend/` and `frontend/` (PR #153). Branch `feature/cmarques/143-screen-components`.

## Decisions

- The four files over 600 lines: Calendar (1,448 lines), active workout (901), training plan sheet (676), Home (667).
- Each piece goes to `components/` inside its component. The screen file keeps the screen, its state and its previews.
- Function bodies don't change. `private` becomes `internal` only where another file needs it.
- Calendar's own dashed border is replaced by the shared one, as the note in `DashedBorder.kt` asked. It draws the same.
- `CalendarWeightLabels.kt` sits next to Calendar's other label files.

## Checklist

- [x] Files split, no code lost (compared line by line)
- [x] Same 621 tests, lint, debug and release builds
- [x] `scripts/e2e.sh --changed`: smoke, routine, settings and workout flows
- [ ] PR `Closes #143`
