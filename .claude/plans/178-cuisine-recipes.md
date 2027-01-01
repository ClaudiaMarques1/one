# 178 - Meals: Korean, German and Lebanese recipes

Ticket: https://github.com/ClaudiaMarques1/one/issues/178. Branch `feature/cmarques/178-cuisine-recipes` from `develop`.

## Decisions (user, 2026-12-31)

- Healthy dishes, bundled with the app. Korean, German and Lebanese first, 8 each; German only while light and small.
- Search Recipe finds them too.
- Photos: text only for now (Wikimedia rate-limited the search). Later: free-licence or AI-made, small and credited.

## How

- `assets/recipes/recipes.json`: 24 recipes written for the app, in our own words (no copied text or photos). Not kitchen-tested.
- `BundledRecipeRepository` puts them in front of TheMealDB; they work offline.
- `RecipeIdea.portions`: shown as "serves N" and used when saving.

## Checklist

- [x] Recipes, repository, cuisines, tests
- [x] `/verify`: smoke, QA pass, screenshots
- [x] Commit, push, draft PR
- [ ] User: Manual steps; CI

## Next step

The user's Manual steps and CI; then ready for review.
