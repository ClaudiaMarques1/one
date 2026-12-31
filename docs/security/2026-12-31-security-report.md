# 🔍 Security report - 2026-12-31

[← Security](README.md) · [Pen test report →](2026-12-31-pen-test-report.md)

> [!NOTE]
> **Nothing new was found, and no way for one user to reach another user's data.** Checked before release 0.3.0. The three
> open points were already known from [2026-12-29](2026-12-29-security-report.md). The fixes from then held up.

| 🔴 Critical | 🟠 High | 🟡 Medium | 🔵 Low |
| :---------: | :-----: | :-------: | :----: |
| 0 | 0 | 0 | 3 |

**Scope:** the whole app on `develop` at `6d6c9d7`: the security checklist, sign-in and account code, data access and rules, local
storage and backups, the manifest, web requests and links, reminders, and the workflows.

## Summary

| # | Finding | Severity | How we know | Status |
| :-: | ------- | :------: | ----------- | ------ |
| 1 | [Signing up with a used email says it is in use](#1-signing-up-with-a-used-email-says-it-is-in-use) | 🔵 Low | Code | Kept on purpose |
| 2 | [The Firebase client config is in the public git history](#2-the-firebase-client-config-is-in-the-public-git-history) | 🔵 Low | Git history, by file name | Check by hand |
| 3 | [Firebase writes the email to the device log](#3-firebase-writes-the-email-to-the-device-log) | 🔵 Low | Confirmed by running it | Suggested to accept |

## Findings

### 1. Signing up with a used email says it is in use

**🔵 Low** · [`AuthViewModel.kt:103`][sign-up]

- **What happens:** sign-up shows Firebase's own text for an email that already has an account.
- **How it could be abused:** someone can find out whether a person uses the app.
- **Fix:** none planned. Without the message, people wouldn't know why sign-up fails.

### 2. The Firebase client config is in the public git history

**🔵 Low** · old commits

- **What happens:** `app/google-services.json` is ignored now, but it is still in the public history. It was found by its name and
  not opened.
- **How it could be abused:** it ships inside every Android app, so it isn't a password. An unrestricted API key can still be misused.
- **Fix:** in the Google Cloud console, restrict the Android API key to `app.theone.android` and its signing certificate. Whether
  this has been done was not checked.

### 3. Firebase writes the email to the device log

**🔵 Low** · the Firebase library, not the app's code

- **What happens:** the email appears in the device log at sign-up, sign-in and password reset, and the user ID more often.
  On 2026-12-29 only sign-up was noted.
- **How it could be abused:** only with a computer connected through USB debugging, or a shared bug report. Other apps can't normally
  read it.
- **Fix:** suggested to accept. The app itself logs nothing, and no password or sign-in token was in the log.

## Worth knowing

- The password rules are checked by the app and by the password policy in the Firebase console. The local emulator has no policy
  and took a 6-character password, so on the real project only the console setting stops someone who skips the app.
- The rules don't check what users store in their own area: 200 kB of text and an unknown field were accepted.
- Email sign-up doesn't ask to confirm the address.
- Google sign-in sends no nonce. Adding one is a small hardening step.
- Support messages carry a `userId` and `replyTo` set by the app. Anything that later emails them must not trust either.
- `release.yml` can write to the repo and uses `actions/checkout@v7` by version. Pinning the exact commit is safer.
- Known and unchanged: `android:allowBackup="true"`; databases and shared preferences are left out of backups, settings are included.

<details>
<summary><b>Checked and fine</b></summary>

- Every repository stays under `users/{uid}/<collection>`, which the one rule covers.
- Sign-out removes reminders, personal settings, the Google account choice and Firestore's offline copy.
- A wrong password and an unknown email give the same text at sign-in and at "Forgot password?".
- Changing the password asks for the current one first. Typed passwords stay out of saved state.
- Search words and barcodes are cleaned before they go into a web address, and all web addresses in the code use https.
- Recipe source links open only if they are web addresses, and photos load only over https.
- Workflow inputs and pull request titles reach the shell through `env`.
- Only a debug build can be switched to the local emulators.
- No keystores, `.env` files or service account keys in the git history, by file name.
- The release manifest has no debug-only parts.

</details>

[sign-up]: https://github.com/ClaudiaMarques1/one/blob/6d6c9d7/app/src/main/kotlin/app/theone/android/backend/auth/AuthViewModel.kt#L103
