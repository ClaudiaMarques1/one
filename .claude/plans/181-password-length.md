# 181 - 8-character passwords and a clear message when sign-in is blocked

Ticket: https://github.com/ClaudiaMarques1/one/issues/181. Branch `feature/cmarques/181-password-length` from `develop`
(`aa19e88`). Part of release 0.3.0, with #99.

## Decisions (user, 2026-12-30)

- New passwords need 8 characters, at sign-up, in Change password and on Firebase's reset page.
- Shorter passwords people already have keep working: no "force upgrade on sign-in".
- No password history and no forced change after wrong tries.

## How

- `MIN_PASSWORD_LENGTH` in `PasswordChange.kt`; the app checks it before asking Firebase.
- The reset page is Firebase's own, so only the password policy in the Firebase Console covers it. The user sets it once the new
  version is on their devices.
- `otherErrorMessage` turns Firebase's block into plain words. The reset link has its own text, as "reset your password" is no help there.

## Checklist

- [x] Code, unit tests, `auth-boundary` flow, README
- [x] test (710), lint, assembleDebug
- [x] Smoke, screenshots
- [x] Commit, push, draft PR
- [ ] User: password policy, Manual steps, CI

## Next step

The user's password policy, Manual steps and CI, then PR ready.
