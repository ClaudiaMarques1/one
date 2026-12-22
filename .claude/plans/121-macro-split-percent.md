# #121 Macro targets as a % split of calories (Settings -> Meals)

Branch `feature/cmarques/121-macro-split-percent` (from `develop` at 42d8662, 2026-12-21; first commit
`docs(plan): #94 merged` carries #94's plan update). Issue #121 (user's own, 2026-12-21). No design handover:
Settings -> Meals was built without one (#53) - reuse its card / stepper style.

## Status

Built, `test lint assembleDebug` green (MacroSplitTest 8/8), installed, QA pass done, screenshots 01-06 + README.
Outward batch done 2026-12-21: 1305a65 feat + 1529791 docs pushed, draft PR #122, /verify + screenshots comments.
**Merged 2026-12-21** (PR #122, b0aafc6); issue closed, card Done.

## Scope

- In both "Training day targets" and "Rest day targets": Calories stays a typed number; Carbohydrates, Fat and
  Protein become **% of calories** in **5% steps** (- / + steppers, like Daily water), each showing its grams.
- Grams = kcal x % / kcal-per-gram (carbs 4, protein 4, fat 9), rounded. Issue example: 1500 kcal, 40/25/35 ->
  150 g / 42 g / 131 g.
- Must add up to 100%: a total line ("Total 100%", or red "Total 95% - add 5%"); targets are only saved while
  it's 100%. Changing calories recalculates the grams.
- Everything that reads `MealTargets` grams (Meals, Home Today card, Guide page) keeps working unchanged.

## Decisions (user, 2026-12-21)

1. Existing Settings card style, no handover.
2. - / + steppers, 5% per tap.
3. Not 100%: show what's left, don't save until it's 100%.
4. Applies to both training and rest calories ("this change will be for all kcals updated of both training or
   rest days") - read as: each block keeps its own calories and its own split. Confirm in the start batch.

## Approach (mine)

- `MealTargets` gains `carbsPct`, `fatPct`, `proteinPct` (defaulted); grams stay stored fields, recalculated
  from kcal + % on every change, so readers don't change.
- Pure helper in `meals/backend/` (e.g. `MacroSplit.kt`): grams from kcal + %, total, and a one-off
  conversion of old grams-only targets to the nearest 5% that sums to 100 (defaults -> 45/30/25). Unit-tested.
- DataStore: new `<prefix>CarbsPct` / `FatPct` / `ProteinPct` keys; missing -> converted from the stored grams.
- Draft split (while not 100%) lives in the composable as input state, like `TargetField`'s text.

## Checklist

- [x] Start batch (user OK 2026-12-21): issue title `feat(meals): macro targets as a 5% split of calories`, label
      `enhancement`, body + `## Checks`; push branch; card stays In Progress
- [x] MacroSplit helper + tests (8); MealTargets % fields; DataStore % keys + conversion; defaults now 45/30/25
- [x] Settings UI: % steppers, grams, total line; E2E `meals-edge.yaml` grams updated (144 / 259 / 77)
- [x] `./gradlew test lint assembleDebug`; installed; QA pass (below); screenshots + README
- [x] Outward: 1305a65 + 1529791, draft PR #122, /verify, screenshots comment
- [x] User: Manual steps, CI, review, "merge" - merged 2026-12-21 (PR #122, b0aafc6)

## QA pass (2026-12-21)

1 layout pass; 2 conversion pass (defaults -> 45/30/25); 3 1500 at 40/25/35 -> 150/42/131 pass; 4 105% red, Meals
kept the saved split pass; 5 back to 100% saves pass; 6 calories recalculates grams pass; 7 Meals rest day (Tue 22)
and Home training targets pass (Home rest day = user - today is a training day); 8 relaunch keeps split pass;
9 light + dark pass. Rest targets put back to 2300 at 45/30/25; theme Dark.
Seen: fast `adb input text` into the Calories field scrambled digits ("15002") - `TargetField` saves on every
keystroke and resets its text when the value changes (pre-existing, #53). Typing one key at a time was fine.
Flag to the user; not changed.

## Decisions (later)

- 5. Defaults change slightly (rest 150/250/75 g -> 144/259/77 g, training 160/280/80 -> 156/281/83) so they fit
  the 5% split; existing users' targets are converted the same way on first read. In the PR notes.
