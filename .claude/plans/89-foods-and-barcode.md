# #89 Own foods: by hand, word search, barcode

Branch `feature/cmarques/89-foods-and-barcode`, from develop after #129.

## Decisions (user, 2026-12-28)

1. Three ways to add a food: by hand, word search, barcode. Values per 100 g / ml, per 1 g / ml and per pack.
2. Google code scanner (`play-services-code-scanner`) approved as a new dependency; no camera permission.
3. Current Meals style, no design handover.
4. Recipes stay separate but suggest saved foods (rice in a recipe -> the rice already saved).

## Approach (mine)

- `meals/foods/`: `SavedFood` in `users/{uid}/foods` (existing rule covers it), values per 100 g or ml, marked with their source.
- Lookup: Open Food Facts over `HttpURLConnection`, on submit only. Word search tries Ireland first, then everywhere.
- Barcode: own foods first, then Open Food Facts, else the form opens with the barcode kept.
- A found product always opens in the form to check before it is saved: the data is crowd-sourced.
- Logged meals copy the values, so editing a food never changes past days.
- UI: a Foods tab in the Add sheet (with amounts) and a Foods section in Meals -> Recipes (add / edit without logging).
- Recipes: an ingredient can link a saved food (`RecipeIngredient.foodId`), which then feeds the estimate. New recipes estimate
  until a value is typed; saved ones only after "Estimate from the ingredients".
- The recipes guide has a fifth step on Foods (user, 2026-12-28).
- Not in this ticket: a shared Irish `foods` collection (needs its own rule), sending items to Open Food Facts.

## Checklist

- [x] Model, storage, lookup, view model + tests
- [x] Scanner, form, Add sheet tab, Recipes -> Foods
- [x] Recipe suggestions + tests
- [x] test lint assembleDebug, QA, screenshots, docs, notices
- [x] E2E happy flows 6/6; outward batch (user OK 2026-12-28): issue, card, commit, push, draft PR
- [x] User: barcode scan on the phone works (2026-12-28)
- [ ] User: other Manual steps, CI, review, "merge"

## QA pass (2026-12-28, emulator, live Open Food Facts)

Pass: empty state; word search (Irish shops first); a product with values missing opens with them blank; save; Add sheet
amount, unreadable amount, Whole pack, logged to Dinner; recipe suggestion (rice 200 g -> 700 kcal from the saved food);
a saved recipe keeps its values until asked; over 100 g of macros blocked; scanner opens without a permission prompt and
closes; offline -> Try again; light + dark; by hand -> saved, logged, food deleted, meal kept. Test data deleted, theme back to Dark.
Seen: `scripts/ui.sh` can't find a label that contains double quotes (uiautomator single-quotes it) - use `tap-xy`.
