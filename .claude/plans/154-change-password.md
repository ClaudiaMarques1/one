# 154 - Change password and "Forgot password?"

Ticket: https://github.com/ClaudiaMarques1/one/issues/154. Branch `feature/cmarques/154-change-password` from `develop`
(`7a7c26c`).

## Decisions (user, 2026-12-30)

- "Change password" row in Account details, only for email and password sign-ins; Google accounts change theirs with Google.
- Current password, new password, new password again. Current Account details style, no handover.
- "Forgot password?" on the sign-in screen emails a reset link.

## How

- `PasswordChange` (rules and state, no Firebase) signs in again with the current password, then saves the new one.
- At least 6 characters, Firebase's minimum and the same as at sign-up.
- The reset message is the same for an unknown email, so it doesn't reveal who has an account (#156).
- Full-screen form like the app's other forms, not a pop-up: a text field in a normal-sized pop-up never settles in Robolectric.

## Checklist

- [x] Password change, reset, screens, unit and screen tests, E2E flow `auth-password`, docs
- [x] test (704), lint, assembleDebug
- [x] Smoke + `auth-password`, screenshots
- [x] Security checklist: nothing logged, passwords not in saved state, rules and manifest untouched
- [x] Ticket `## Checks`, commit, push, draft PR
- [ ] User's Manual steps (a real reset email) + CI, PR ready

## Next step

The user's Manual steps and CI, then PR ready.
