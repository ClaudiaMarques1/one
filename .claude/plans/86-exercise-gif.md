# #86 Exercise GIF in a running workout

Branch `feature/cmarques/86-exercise-gif` (from `develop` at 0c51d3c, 2026-12-15). Issue #86.

## Scope (user, 2026-12-15)

- In a running workout, tap an exercise's name -> a simple dialog: the name, the looping GIF, the
  "© Gym visual" credit, Close.
- **No design handover** - the user chose a simple dialog in the existing workout style.
- **Merge waits for Gym visual's permission** (the GIFs are © Gym visual, not MIT - `THIRD_PARTY_NOTICES.md`).
  Build, verify and open the PR; don't merge until the user confirms the permission.

## Decisions (mine)

- No new dependency: Coil 3.0.4 + `coil-gif` are already in `libs.versions.toml`; `coil-gif` 3.x registers
  its decoder through a service loader, so the default `AsyncImage` loader plays GIFs.
- A workout exercise stores only its name (`ActiveExercise.name`), so the GIF is found by name in the catalog,
  trimmed and lower-cased (`exercise/backend/ExerciseMedia.kt`). No catalog match -> the name isn't tappable.
  Today every exercise comes from the picker with the raw catalog name, so in practice all match.
- The catalog is read once per active workout on `Dispatchers.IO` (`produceState` in `ActiveWorkoutContent`) -
  same approach as the picker (`ExercisePickerDialog.kt:109`). No Firestore involved.
- GIF at 180x180 dp, as the licence asks. Loading spinner; on failure a short "couldn't load" text.
- The dialog lives in `exercise/frontend/ExerciseDemoDialog.kt` (next to the picker, which already shows the
  same credit).

## Checklist

- [x] Outward: `enhancement` label + `## Checks` on #86 (user OK 2026-12-15)
- [x] Backend: name -> gifUrl lookup + unit test (`ExerciseMediaTest`, 4)
- [x] Frontend: dialog; tappable name in `ExerciseCardHeader`
- [x] test lint assembleDebug green; emulator QA (below); screenshots `docs/screenshots/86-exercise-gif/`
- [x] Issue: replace Manual step 4 (no custom exercises exist - names only come from the picker) with
      "the rest chip and ⋮ menu still open their own sheet / menu, not the demo"
- [x] Commit, push, PR #116; /verify ticked Automated + comment; screenshots comment
- [ ] Merge only after Gym visual's permission + the user's "merge"

## QA pass (2026-12-15, "legs" template, discarded after)

1. pass - "sled 45 degrees one leg press" opens the dialog; the GIF animates (frames differ 0.7 s apart)
2. pass - "© Gym visual — https://gymvisual.com/" under the GIF
3. pass - Close and a tap outside both close it; sets and timer unchanged
4. pass (new step) - rest chip opens the rest sheet, ⋮ opens Duplicate / Remove; no demo
5. pass - Wi-Fi + data off, "barbell deadlift": "Couldn't load the demo. Check your connection.", no crash

## Next

PR #116 open. Waiting for: CI (user reports it), the user's Manual ticks on #86, Gym visual's
permission, then "merge". After merge: card -> Done (it moves itself).
