# Security report - 2026-12-29

Branch `feature/dsantana/149-security-skills`, app code as on `develop` (eee1124). Scope: the whole app.
File paths are the ones after the restructure in #143, which came just after this review.
Not tested: every check on the running app, because this machine has no Android emulator or `adb`.

## Result
No way was found for one user to reach another user's data on the server: all 10 attacks were refused. The findings are about
what stays on a phone after signing out. They matter on a shared, lent or sold phone.

Critical 0, High 0, Medium 1, Low 3.

## Findings

### 1. A signed-out user's data stays on the phone - Medium
- **Found by:** review. Not confirmed by running it.
- **Where:** `backend/auth/AuthViewModel.kt:67`, `backend/database/FirebaseModule.kt`, `backend/database/settings/dao/DataStoreSettingsRepository.kt`
- **How it could be abused:** signing out only ends the session. Firestore's offline copy (diary, body measurements, periods,
  meals) is on by default and never cleared, so it stays in the app's private storage. `allowBackup` is on with no exclusions,
  so it can also end up in device backups. Reading it takes a rooted or unlocked developer phone, or access to a backup. The
  next user of the app also inherits local settings, including whether cycle tracking is on and the cycle length.
- **Suggested fix:** on sign-out, end the Firestore connection, clear its offline copy, and reset the personal settings. Leave
  the Firestore cache out of backups in `data_extraction_rules.xml` and `backup_rules.xml`.

### 2. Habit reminders keep coming after sign-out - Low
- **Found by:** review. Not confirmed by running it.
- **Where:** `backend/auth/AuthViewModel.kt:67`, `notifications/HabitReminderScheduler.kt:35`
- **How it could be abused:** reminders are only cancelled when a goal is deleted or changed. After signing out, notifications with
  the previous user's habit and goal names still appear, to whoever holds the phone.
- **Suggested fix:** cancel all habit reminders on sign-out.

### 3. Google sign-out doesn't clear the saved choice - Low
- **Found by:** review.
- **Where:** `backend/auth/GoogleAuthClient.kt:40`
- **How it could be abused:** `GoogleAuthClient.signOut()` only signs out of Firebase, which `AuthViewModel` already does. Google's
  advice is to also clear the Credential Manager state, so the last account isn't offered straight away to the next person.
  `security.md` said this was already done; it isn't.
- **Suggested fix:** call `credentialManager.clearCredentialState(...)` there.

### 4. Recipe links are opened without checking them - Low
- **Found by:** review.
- **Where:** `frontend/meals/search/RecipeIdeaDialog.kt:99`
- **How it could be abused:** "View original recipe" opens whatever address TheMealDB returns. If that site were tampered with,
  the link could open another app or a phishing page. An address no app can open may also crash this one.
- **Suggested fix:** only show the link when it starts with `https://` or `http://`, and catch a failed open.

## Pen test results

| Check | Result | Note |
|---|---|---|
| Owner reads and writes own data (control) | pass | |
| Another user reads, lists, changes, creates or deletes the owner's data | pass | 5 attacks refused |
| Another user searches every user's goals | pass | refused |
| Signed out: read and write | pass | 2 attacks refused |
| Writing outside `users/{uid}/<collection>` | pass | 2 attacks refused |
| Data on screen after sign-out | not tested | needs an emulator |
| Second user sees none of the first user's data | not tested | needs an emulator |
| Sign-in messages reveal whether an account exists | not tested | the app shows Firebase's own message; the answer depends on "Email enumeration protection" in the real project's settings |
| Personal data in the device log | not tested | the code has no `Log` calls |
| Files left after sign-out | not tested | would confirm finding 1 |
| Exported components | not tested | the app's own manifest exports only `MainActivity` |

## Worth knowing
- The rules don't check what a user writes to their own data: 200 kB of text and an unknown field were accepted. A user can only
  affect their own account and the project's storage use.
- Email sign-up doesn't ask to confirm the address.
- `release.yml` can write to the repo and uses `actions/checkout@v7` by version, not by exact commit. Pinning the commit is safer.
- Checked and fine: no secrets in git, search words and barcodes are cleaned before they go into a web address, all web
  addresses use https, workflow inputs reach the shell through `env`, and a release build ignores the `e2e` launch option.
