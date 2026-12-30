# #133 Calories below zero

Branch `feature/cmarques/133-calories-below-zero`, from `develop` at 381f415. First of three Meals tickets; then #125 (recipe images), #126 (cuisines).

## Decisions (user, 2026-12-30)

- Past the target, Meals shows a minus number: "-250 kcal over today". The macro tiles do the same: "-12 g over".
- Home's ring shows the same minus number, with "kcal over". It showed "250 over" before.
- No design handover: only numbers and words change. Replaces "Left = max(0, target - eaten)" in the Meals handover.

## Checklist

- [x] Meals number and tiles, Home ring, tests
- [x] 644 tests, lint, builds, smoke test
- [ ] PR `Closes #133`, the user's Manual steps
