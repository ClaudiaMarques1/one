# 100 - Week and Day show the same meal count

Ticket: https://github.com/ClaudiaMarques1/one/issues/100. Branch `feature/cmarques/100-calendar-meal-counts` from
`develop` (`d86cb63`).

## Cause

Week's agenda counted every planned meal ("4 meals"); Day counted only the eaten ones on past days ("2 meals logged").

## Decisions

- Week uses Day's label (`mealsCardTitle`): "2 meals logged" on past days, "1 of 4 meals eaten" from today on.
- Week's calories follow the same meals and say so: "800 kcal eaten" on past days, "1,850 kcal planned" from today on.
- Asked for by the user (2026-12-30): an empty day also has "Log meal", which opens Meals on that date.
- Month's tile (eaten / planned) and the "meal days" count in Week's header were already right and stay.

## Checklist

- [x] Labels, Week agenda, unit and screen tests
- [x] test (684), lint, assembleDebug; smoke; screenshots
- [x] Ticket `## Checks`, commit, push, PR
- [ ] User's Manual steps + CI, PR ready

## Next step

User's Manual steps + CI, then PR ready.
