# #156 Recipe links and sign-in messages

Branch `feature/cmarques/156-links-and-sign-in-messages`, from `develop` at 2be0bb4. Findings 4 and 5 of `docs/security/2026-12-29-security-report.md`.

## Decisions

- One text, "Email or password is incorrect.", for a wrong password, an unknown email and a disabled account. A badly formatted email and
  connection problems keep their own text (`backend/auth/SignInError.kt`).
- Sign-up keeps "already in use" (Claude's choice, for the user to confirm): without it people wouldn't know why sign-up fails.
- The recipe link only shows for `http://` and `https://` (`backend/meals/search/RecipeLink.kt`). If no app can open it, a line under it says so.

## Checklist

- [x] Both changes, with unit and screen tests
- [x] `auth-unhappy` flow: new text, plus the unknown email
- [x] Security overview and README
- [x] 641 tests, lint, builds. On the emulator: smoke, a wrong password and a real recipe link pass (shorter flows from `chore/shorter-e2e`)
- [ ] PR `Closes #156`, the user's Manual steps

## Next

Push and open the PR once the user agrees.
