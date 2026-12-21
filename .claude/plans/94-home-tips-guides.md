# #94 Home: tips, nutrition guides and Guide page (dashboard phase 2)

Branch `feature/cmarques/94-home-tips-guides` (from `develop` at 92a3f6e, 2026-12-21; first commit
`docs(plan): #104 merged` carries #104's plan update). Issue #94. Phase 1 was #82.
Handover: `OneApp-designs/Home/design_handoff_home_dashboard/` (README "Tip card", "Nutrition guides",
"3c Guide page", "Data and wiring"; `Home Redesign.dc.html` 3a-3d).

## RESUME HERE (2026-12-21)

Built, `./gradlew test lint assembleDebug` green (NutritionTextTest 9, NutritionViewModelTest 4), installed,
QA pass done (below), screenshots 01-06 redacted + README - **nothing committed since `docs(plan): #104 merged`**.
Next: ask the user for the outward batch (commit feat + docs, push, PR `Closes #94`, /verify ticks +
results comment, screenshots comment).

## Scope

- **Tip card** on Home after Goals (handover order): Meals tint, `Tip · <tag>`, `n of 5`, Save / Saved
  (bookmark fills), Next tip (loops). First tip changes daily; on training days `Training day` / `Recovery`
  tips first.
- **Nutrition guides** row after the tip card: scrolls sideways, 150 dp cards (accent tile, title, read
  time); `See all` opens the first guide until a list is designed.
- **Guide page** `guide/{id}`, outside the bottom nav: back, bookmark, tag pill, title, intro, sections with
  food chips, Today card and **Plan today's meals** -> Meals on today.
- **Local state**: `savedTipIds`, `savedGuideIds` (Set<String>) in the existing DataStore settings repo.
- **Content**: `assets/tips.json` + `assets/guides.json`, read with `org.json` like `ExerciseCatalogLoader`.

## Decisions (user, 2026-12-21)

1. Guide copy: I draft Protein basics, Hydration guide and Reading food labels in the same shape as
   "Eating around training" (intro, 2-3 sections, food chips) - placeholder, marked for the user's review.
2. Tips: the handover's 5 starter tips as-is (placeholder, reviewed later; content-only change).

## Decisions (mine)

- Everything in `dashboard/guides/{backend,frontend}/` (feature-part layout, like `dashboard/support/`):
  `NutritionContent` (models), `NutritionContentLoader`, `NutritionText` (pure: tip order, cards, Today
  line, toggle), `NutritionViewModel` (tip index, saved ids, `_nutritionError`); frontend `NutritionCards.kt`
  (TipCard, GuidesSection), `GuideScreen.kt`, `nutritionViewModel()`.
- The loader stays untested: JVM tests only get Android's stub `org.json`, and a test dep would be new.
- Tip order on a "training day" = planned today (planner, the date line's "Training day") **or** a Meals
  training day. The Guide page's Today line follows **Meals** (`MealsDay.isTrainingDay` + `targets`), so it
  quotes the targets Meals actually uses. Pre-existing: Home's date line (planner) and Meals' targets
  (logged workout / not-rest switch) can disagree - e.g. 2026-12-21 "Training day" on Home, Rest day in
  Meals. Flag in the PR, don't fix unprompted.
- Guides row is a scrolling `Row` with `IntrinsicSize.Max` (not LazyRow) so the cards share one height.
- Plan today's meals pops the guide before switching to Meals, so the Home tab comes back on Home.
- Today line keeps numbers with their unit (`\u00A0`).

## Checklist

- [x] Outward start batch (user OK 2026-12-21): issue retitle `feat(dashboard): ...`, `enhancement`, `## Checks`; push branch;
      card stays In Progress
- [x] Content JSON + loader; saved ids in settings repo (+ Fake); NutritionText + NutritionViewModel + tests
- [x] Tip card + guides row on Home; Guide page + route `guide/{guideId}` + Plan today's meals
- [x] `./gradlew test lint assembleDebug` green; installed
- [x] QA pass (2026-12-21): 1 pass; 2 Next 1->2 of 5 pass (full loop = user); 3 Save + relaunch pass;
      4 training-day order pass (Recovery, then Training day); 5 row scrolls sideways, page doesn't - pass;
      6 guide page, no bottom nav, Back - pass; 7 rest-day line matches Meals (rest day today) - pass,
      training-day line = user; 8 bookmark persists - pass; 9 Plan today's meals -> Meals Mon 21, Home tab
      back on Home - pass; 10 See all -> Protein basics - pass; 11 dark + light - pass. Test tip / guide
      un-saved after; theme put back to Dark.
- [x] Screenshots 01-06 (greeting name + Diary summary painted over) + README
- [ ] Outward: commit, push, PR `Closes #94`, /verify, screenshots comment
- [ ] User: Manual steps, CI, review, "merge"
