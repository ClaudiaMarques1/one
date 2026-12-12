# #88 Recipe servings

Branch `feature/cmarques/88-recipe-servings` (from `develop` at a3e16eb, 2026-12-12). Issue #88 (plan in the issue).

## Done

- `PlannedMeal.servings` (default 1.0 - older meals read as 1). `Recipe.toPlannedMeal(date, slot, servings)` stores
  kcal / macros per portion x servings, rounded (`meals/backend/RecipeServings.kt`).
- `MealsViewModel.addPicks(..., servings: Map<recipeId, Double>)`; Add sheet -> Recipes: a picked recipe shows a
  Servings stepper (0.5 - 20, steps of 0.5, default 1).
- Shopping list: ingredients x servings / portions.
- Meal rows (Today + timeline) add `· 2 servings` when a recipe isn't at one serving.
- Copy day / week keep servings (they copy the meal).

## Not done (the issue's "optional")

Editing the servings of a meal already on the day.

## Next

User ticks the Manual steps on #88; then CI and "merge".
