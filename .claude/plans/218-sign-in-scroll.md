# #218 - sign-in screen scrolls and keeps the email on rotation

## Decisions
- Scroll, don't lock rotation: large screens ignore orientation locks, and scrolling also covers large fonts,
  split screen and the keyboard.
- `SignInForm` holds the typed state so a screen test can recreate it (`AuthViewModel` needs Firebase).
- Email and mode are `rememberSaveable`; the password stays `remember` (#154).

## Checklist
- [x] Scroll + saved state, screen tests
- [x] `test lint assembleDebug`, smoke, QA pass (steps 1-2 pass)
- [x] Push, PR (`Closes #218`)
- [ ] User: Manual steps; CI; "merge"
