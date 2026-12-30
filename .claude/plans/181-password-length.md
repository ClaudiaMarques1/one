# 181 - 8-character passwords and a clear message when sign-in is blocked

Ticket: https://github.com/ClaudiaMarques1/one/issues/181. Branch `feature/cmarques/181-password-length` from `develop`
(`aa19e88`). Part of release 0.3.0, with #99.

## Decisions (user, 2026-12-30)

- New passwords need 8 characters, at sign-up, in Change password and on Firebase's reset page.
- Also an uppercase letter, a lowercase letter, a number and a special character (user set these in the console, same day).
- Shorter passwords people already have keep working: no "force upgrade on sign-in".
- No password history and no forced change after wrong tries.

## How

- `PasswordRules.kt` has the same rules as the console; the app checks them before asking Firebase and names what is missing.
  The rules show at sign-up and in Change password.
- The reset page is Firebase's own, so only the password policy in the Firebase Console covers it. The user sets it once the new
  version is on their devices.
- `otherErrorMessage` turns Firebase's block into plain words. The reset link has its own text, as "reset your password" is no help there.

## Checklist

- [x] Code, unit tests, `auth-boundary` flow, README
- [x] test, lint, assembleDebug, smoke, screenshots for 8 characters
- [x] The same again with the other rules (714 tests), plus `auth-password`
- [x] Commit, push, draft PR
- [ ] User: password policy, Manual steps, CI

## Next step

The user's password policy, Manual steps and CI, then PR ready.
