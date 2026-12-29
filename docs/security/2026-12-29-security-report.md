# 🔍 Security report - 2026-12-29

[← Security](README.md) · [Pen test report →](2026-12-29-pen-test-report.md)

> [!NOTE]
> **No way was found for one user to reach another user's data.** The findings are mostly about what stays on a phone after
> signing out. They matter on a shared, lent or sold phone.

| 🔴 Critical | 🟠 High | 🟡 Medium | 🔵 Low |
| :---------: | :-----: | :-------: | :----: |
| 0 | 0 | 1 | 6 |

**Scope:** the whole app. The first review ([#152](https://github.com/ClaudiaMarques1/one/pull/152)) read the code at `eee1124`. A
second pass the same day ran the app checks on `develop` after [#143](https://github.com/ClaudiaMarques1/one/issues/143), and added
findings 5 to 7.

## Summary

| # | Finding | Severity | How we know | Ticket |
| :-: | ------- | :------: | ----------- | ------ |
| 1 | [A signed-out user's data stays on the phone](#1-a-signed-out-users-data-stays-on-the-phone) | 🟡 Medium | Confirmed by running it | [#155](https://github.com/ClaudiaMarques1/one/issues/155) |
| 2 | [Habit reminders stay scheduled after sign-out](#2-habit-reminders-stay-scheduled-after-sign-out) | 🔵 Low | Confirmed by running it | [#155](https://github.com/ClaudiaMarques1/one/issues/155) |
| 3 | [Google sign-out doesn't clear the saved account](#3-google-sign-out-doesnt-clear-the-saved-account) | 🔵 Low | Code | [#155](https://github.com/ClaudiaMarques1/one/issues/155) |
| 4 | [Recipe links are opened without checking them](#4-recipe-links-are-opened-without-checking-them) | 🔵 Low | Code | [#156](https://github.com/ClaudiaMarques1/one/issues/156) |
| 5 | [Sign-in messages reveal whether an account exists](#5-sign-in-messages-reveal-whether-an-account-exists) | 🔵 Low | Seen on the local backend | [#156](https://github.com/ClaudiaMarques1/one/issues/156) |
| 6 | [The Firebase client config is in the public git history](#6-the-firebase-client-config-is-in-the-public-git-history) | 🔵 Low | Git history, by file name | By hand |
| 7 | [Firebase writes the email to the device log](#7-firebase-writes-the-email-to-the-device-log) | 🔵 Low | Confirmed by running it | Accept |

## Findings

### 1. A signed-out user's data stays on the phone

**🟡 Medium** · [`AuthViewModel.kt:67`][auth-out]

- **What happens:** signing out only ends the session. Firestore's offline copy (diary, body measurements, periods, meals) is never
  cleared. A test user's goal was still in the app's storage after signing out.
- **How it could be abused:** it takes a rooted or unlocked developer phone, or access to a backup: backups are on, with nothing
  excluded. The next user also inherits local settings, including whether cycle tracking is on.
- **Fix:** clear the offline copy and the personal settings on sign-out, and leave the copy out of backups.

### 2. Habit reminders stay scheduled after sign-out

**🔵 Low** · [`AuthViewModel.kt:67`][auth-out], [`HabitReminderScheduler.kt`][reminders]

- **What happens:** reminders are only cancelled when a goal is changed or deleted. After signing out, the test user's reminder was
  still queued.
- **How it could be abused:** whoever holds the phone sees the previous user's habit and goal names.
- **Fix:** cancel all habit reminders on sign-out.

### 3. Google sign-out doesn't clear the saved account

**🔵 Low** · [`GoogleAuthClient.kt:40`][google-out]

- **What happens:** signing out ends the Firebase session, but not the choice Android's Credential Manager remembers.
- **How it could be abused:** the last account may be offered straight away to the next person.
- **Fix:** also call `credentialManager.clearCredentialState(...)`.

### 4. Recipe links are opened without checking them

**🔵 Low** · [`RecipeIdeaDialog.kt:99`][recipe]

- **What happens:** "View original recipe" opens whatever address TheMealDB returns.
- **How it could be abused:** if that site were tampered with, the link could lead to a phishing page or another app. An address no
  app can open may crash this one.
- **Fix:** only show `http://` and `https://` links, and handle a failed open.

### 5. Sign-in messages reveal whether an account exists

**🔵 Low** · [`AuthViewModel.kt:54`][auth-error]

- **What happens:** the app shows Firebase's own text, which differs for a wrong password and an unknown email.
- **How it could be abused:** someone can find out whether a person uses the app.
- **Not known:** whether the real project does this. It depends on "Email enumeration protection" in the Firebase console.
- **Fix:** one message for both, and check that setting.

| Wrong password | Unknown email |
| :------------: | :-----------: |
| <img src="images/2026-12-29-wrong-password.png" width="220" alt="Sign-in screen saying the password is invalid"> | <img src="images/2026-12-29-unknown-email.png" width="220" alt="Sign-in screen saying there is no user record"> |

### 6. The Firebase client config is in the public git history

**🔵 Low** · old commits, 2026-09-12 to 2026-09-21

- **What happens:** the file was removed and is ignored now, but the old commits are public. It was found by its name and not opened.
- **How it could be abused:** it ships inside every Android app, so it isn't a password. An unrestricted API key can still be misused.
- **Fix:** in the Google Cloud console, restrict the Android API key to `app.theone.android` and its signing certificate.

### 7. Firebase writes the email to the device log

**🔵 Low** · the Firebase library, not the app's code

- **What happens:** at sign-up the email appears once in the device log, and the user ID several times.
- **How it could be abused:** only with a computer connected through USB debugging, or a shared bug report. Other apps can't normally
  read it.
- **Fix:** suggested to accept. The app itself logs nothing.

## Worth knowing

- The rules don't check what users store in their own area: 200 kB of text and an unknown field were accepted. It only affects their
  own account and the project's storage use.
- Email sign-up doesn't ask to confirm the address.
- `release.yml` can write to the repo and uses `actions/checkout@v7` by version. Pinning the exact commit is safer.

<details>
<summary><b>Checked and fine</b></summary>

- Search words and barcodes are cleaned before they go into a web address.
- All web addresses in the code use https.
- Workflow inputs reach the shell through `env`.
- A release build ignores the `e2e` launch option.
- No keystores, `.env` files or service account keys in the git history, by file name.

</details>

[auth-out]: https://github.com/ClaudiaMarques1/one/blob/e10ec42/app/src/main/kotlin/app/theone/android/backend/auth/AuthViewModel.kt#L67
[auth-error]: https://github.com/ClaudiaMarques1/one/blob/e10ec42/app/src/main/kotlin/app/theone/android/backend/auth/AuthViewModel.kt#L54
[google-out]: https://github.com/ClaudiaMarques1/one/blob/e10ec42/app/src/main/kotlin/app/theone/android/backend/auth/GoogleAuthClient.kt#L40
[reminders]: https://github.com/ClaudiaMarques1/one/blob/e10ec42/app/src/main/kotlin/app/theone/android/notifications/HabitReminderScheduler.kt
[recipe]: https://github.com/ClaudiaMarques1/one/blob/e10ec42/app/src/main/kotlin/app/theone/android/frontend/meals/search/RecipeIdeaDialog.kt#L99
