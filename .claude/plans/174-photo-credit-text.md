# 174 - TheMealDB's photo credit is text, the link is in About

Ticket: https://github.com/ClaudiaMarques1/one/issues/174. Branch `feature/cmarques/174-photo-credit-text` from `develop`
(`d86cb63`).

## Decisions (user, 2026-12-30)

- "Photo from TheMealDB" under a recipe's photo stays, as plain text: as a link it was tapped by accident.
- Their terms say to name them as the source and "link back to our website where appropriate", so the link moves to
  Settings -> About: "Recipes and photos from TheMealDB". This replaces the link decided in #125.
- A recipe's own source link stays.

## Checklist

- [x] Credit as text, About row, tests
- [x] test (684), lint, assembleDebug
- [x] Smoke, screenshots; on the emulator the credit does nothing and the About row is there
- [x] Ticket updated, commit, push, PR
- [ ] User's Manual steps + CI, PR ready

## Next step

User's Manual steps + CI, then PR ready.
