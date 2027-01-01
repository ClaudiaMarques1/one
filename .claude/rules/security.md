# Security Review

Read on demand. The project's checklist, used by the `security-review` skill (`/security-review` or `/pen-test`), which
reviews the code, attacks the backend on the local emulators and writes two reports to `docs/security/`. Decision (#149): that
skill replaces the built-in command, which #27 had chosen when there was no pen test.

## When it applies

Run it before a release, and when a change touches any of: `firestore.rules`, `auth/`,
a repository's collection path, `AndroidManifest.xml`, `.github/workflows/`, or logging.

## Checklist

| Area | Check | Current baseline |
|---|---|---|
| Firestore rules | Every path stays under `users/{uid}/...` with `request.auth.uid == uid`; no wildcard widening, no `allow ... if true` | `firestore.rules:9-11` - owner-only, deny by default |
| New collections | Repository writes under `users/{uid}/<collection>`, so the existing rule covers it; a top-level collection needs its own rule | `FirebaseModule.userCollection(name)` (`backend/database/FirebaseModule.kt`) |
| Auth | Errors surface via `_authError` without leaking tokens/credentials. Sign-out removes everything personal from the phone (#155): reminders, coming calendar events (#101), settings, Google account choice, Firestore's offline copy. New local storage gets a step there | `backend/auth/AuthViewModel.kt` `removeUserData()`; what stays: `PHONE_KEYS` in `DataStoreSettingsRepository.kt` |
| Manifest | New `<activity>`/`<receiver>`/`<service>` is `exported="false"` unless it needs an intent filter; new permissions justified | Only `MainActivity` exported (launcher); `INTERNET`, `POST_NOTIFICATIONS` |
| Logging | No user data (diary text, emails, uids, tokens) in `Log.*` or `println` | No `Log.*` calls in `app/src/main` |
| Secrets/config | `app/google-services.json` never read, echoed, or committed (gitignored); no keys in source or workflows | CI uses a placeholder, no repo secrets |

## Known, not a fresh finding

`android:allowBackup="true"` (`AndroidManifest.xml:38`) - since #155 backups leave out databases and shared preferences (Firestore's offline copy,
Firebase's sign-in); settings are included. Raise it only if a change adds sensitive local storage elsewhere.

## More on the baseline

- **Auth:** the clean-up follows the Firebase user, so it also runs when the app starts with nobody signed in (`AuthViewModel.onUser`).
- **Passwords (#154):** changing one asks for the current password first, `PasswordChange.kt`; "Forgot password?" answers the same for an
  unknown email, `PasswordReset.kt`. Typed passwords stay out of saved state (`remember`, not `rememberSaveable`).
- **Manifest:** the app also has the permissions `VIBRATE` and `ACCESS_NOTIFICATION_POLICY` (do not disturb during a workout), and
  `READ_CALENDAR` / `WRITE_CALENDAR` (#101, asked when calendar sync is turned on).
