# #126 Suggested recipes below search

Branch `feature/cmarques/126-suggested-recipes`, from `develop` at 5e341b9.

## Decisions (user, 2026-12-30)

- In Search Recipe, below the search box, until something is searched: cuisine buttons with recipes from the chosen one.
- Cuisines: Italian, Japanese, Chinese, Thai, Indian, French, Spanish, Greek, Mexican, Turkish. Korean later: TheMealDB has none.
- Current Meals style, no handover.

## How

- TheMealDB files some cuisines under the country ("France", "India"): `Cuisine.mealDbArea` holds the label it uses.
- `filter.php?a=` gives only name and photo; `lookup.php?i=` gets the full recipe when one is tapped. Limit: 60 requests per 10 seconds.
- A cuisine is loaded when it is first shown and kept while Meals is open. 10 recipes show at first, "Show more" adds 10.
- Emptying the search box brings the suggestions back.

## Checklist

- [x] Repository, ViewModel, screen
- [x] Tests, lint, build, smoke test, QA, screenshots (`docs/screenshots/126-suggested-recipes/`)
- [ ] PR, the user's Manual steps, CI, review
