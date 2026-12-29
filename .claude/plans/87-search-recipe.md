# #87 Meals: Search Recipe - look up recipes for ideas

Branch `feature/cmarques/87-search-recipe` (from `develop` at b0aafc6; first commit `docs(plan): #121 merged`
carries #121's plan update). Issue #87 (split out of Meals phase 4, 2026-11-22). No design handover for this
tab: reuse the Meals handover's search field + list rows (Recipes tab) and the existing recipe dialogs.

## Status

v1 (973ad74 feat + 0fb5827 docs) reopened 2026-12-28 at the user's request: a saved recipe already has calories / macros per
serving ("Nutrition estimate" below). Pushed to draft PR #123 with the issue, PR text, /verify and screenshots updated.
Manual steps + CI done, PR #123 ready, card In Review (2026-12-28). Next: user review on GitHub, then their "merge".

## Decisions (user, 2026-12-21)

1. Source: **TheMealDB** (`https://www.themealdb.com/api/json/v1/1/...`). Test key `1` is public, not a secret
   - nothing to hide in git. Before any public / store release: a supporter key (reportedly ~GBP 10 once),
   then read from `local.properties` into BuildConfig. No macros, free-text measures, ~300 recipes.
2. HTTP: `HttpURLConnection` + `org.json` (like `ExerciseCatalogLoader`) - no new dependency.
3. UI: existing Meals style, no handover.
4. Save: "Save to my recipes" opens `RecipeEditorDialog` prefilled (name, ingredients); the user adds the
   macros (and portions), then it saves to Owned as usual.

## Approach (mine)

- `meals/search/backend/`: `RecipeIdea` model (id, name, category, area, thumb URL, instructions,
  ingredients as name + measure, source URL); `RecipeSearchRepository` interface + `TheMealDbRepository`
  (suspend `search(query)` / `lookup(id)` on `Dispatchers.IO`; not Firestore, so no snapshot listener);
  `RecipeSearchViewModel` (query, results, loading, `_searchError`, `stateIn`) with a Fake repo in tests.
- Pure + tested: measure parsing ("200g" -> 200 g, "1 1/2 cups" -> 1.5 cups, "pinch" -> 0 + "pinch"), a light
  aisle guess by keyword (else Other), `RecipeIdea` -> `Recipe` draft. JSON mapping stays thin and untested
  (JVM tests only get Android's stub `org.json`).
- Search runs on the keyboard's Search action / button, not every keystroke (no published limit; keep it light).
- Results: rows with name + "Category · Area"; tap -> detail dialog (ingredients, instructions, source link) with
  "Save to my recipes". Attribution line "Recipes from TheMealDB" on the tab.
- Photos: none in v1 (user OK 2026-12-21, text rows) - thumbnails would need Coil (new dependency) or a hand-written
  loader; a follow-up idea.
- Offline / error: message + Try again; empty results: "No recipes found for ...".
- `Recipe` has no steps field: instructions are shown in the search detail only, not saved (say so in the PR).

## Nutrition estimate (user, 2026-12-28)

- Estimated in the app from the ingredients, not a new recipe source (Spoonacular / Edamam need a secret key; public repo).
- `assets/ingredient_nutrition.tsv`: 310 foods, values from USDA FoodData Central SR Legacy (CC0), FDC id on each row; piece /
  pack weights are typical values, partly ours. `IngredientNutrition` (pure, tested) matches names + reads amounts.
- Portions start at 4 (TheMealDB has none). The editor's values follow portions and quantities until one is typed.
- What can't be read is listed as "Not counted". Deep-frying oil (500 g up, or "for frying") isn't counted.
- Checked against all 791 TheMealDB recipes: 587 fully counted, 146 with one ingredient missing, 58 with more; median 532 kcal
  per portion at 4. Known high: big cakes (they serve more than 4), "4 lamb legs".
- Saved foods (by hand, word search, barcode) and suggesting them in recipes are #89, not here.

## Checklist

- [x] Start batch (user OK 2026-12-21): issue title `feat(meals): search recipes (TheMealDB) and save to my recipes`,
      label `enhancement`, body + `## Checks`; commit `docs(plan): #121 merged`; push branch; card In Progress
- [x] Backend: `meals/search/backend/` RecipeIdea, RecipeIdeaText (+5 tests), TheMealDbRepository, RecipeSearchViewModel (+Fake, 5 tests)
- [x] `meals/search/frontend/` RecipeSearchContent + RecipeIdeaDialog; RecipesContent slot; MealsSearchField `onSearch`; editor blank 0s for a prefilled new recipe
- [x] `./gradlew test lint assembleDebug`; installed; QA pass; screenshots + README
- [x] Outward: 973ad74 + 0fb5827, draft PR #123, /verify, screenshots comment
- [x] Nutrition estimate: table, `IngredientNutrition` (8 tests), loader, editor, THIRD_PARTY_NOTICES
- [x] QA of the estimate (portions 4 -> 2 recalculates, a typed value sticks, Not counted, saved + deleted), screenshots
- [x] Outward batch for the estimate (user OK 2026-12-28)
- [x] User: Manual steps, CI
- [ ] User: review, "merge"

## QA pass (2026-12-22, live TheMealDB)

1 tab + attribution pass; 2 "chicken" -> results with category / cuisine / count pass; 3 "zzzz" -> No recipes found pass;
4 detail ingredients + instructions pass; 5 Save -> editor prefilled, calories blank, Save disabled until filled pass;
6 saved Chicken Karaage 520 / 35 / 40 / 22 -> Owned pass (then deleted via its menu); 7 airplane mode -> error + Try
again, back online Try again -> results pass; 8 switching Owned / Search keeps results pass; 9 light + dark pass. Theme
back to Dark. Found + fixed: "Potato starch" guessed Fruit & veg -> starch / cornflour / breadcrumb added to Cupboard.
Seen: TheMealDB measures can be messy ("225g new" potatoes, "2 fresh kaffir leaves" lime) - the extra words land in
the unit; editable. In the PR notes.
