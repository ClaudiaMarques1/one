# #125 Recipe photos

Branch `feature/cmarques/125-recipe-photos`, from `develop` at e56450e.

## Decisions (user, 2026-12-30)

- Two steps. **This one:** TheMealDB's photos in the search results, on the recipe page and on recipes saved from the search. No Firebase Storage.
- **Later:** the user's own photos on recipes they write. Needs Firebase Storage, which needs the Blaze plan: the user still has to decide.
- Current Meals style, no handover: a small rounded photo on each row, a wide one at the top.
- Only the photo's address is saved with the recipe (`Recipe.imageUrl`). Recipes saved before this have none and show a plate icon.
- "Photo from TheMealDB" under the wide photo links to their site: their terms ask for it. An app store release also needs their paid key.

## Checklist

- [x] Photos in search, recipe idea, own recipes; editing keeps the photo
- [x] Tests, lint, build; screenshots in `docs/screenshots/125-recipe-photos/`
- [x] QA on the emulator: photos in search, idea, Owned and the saved recipe; the credit opens TheMealDB
- [x] Smoke test passed (56 s), once the attached phone had authorized this PC
- [x] Issue #125 has its `## Checks` list
- [ ] Draft PR ("Part of #125"), the user's Manual steps, CI, review
