# ⚔️ Pen test report - 2026-12-31

[← Security](README.md) · [Security report →](2026-12-31-security-report.md)

> [!NOTE]
> **All 36 attacks on the backend were refused.** On the phone, 6 of 7 checks passed. The one that didn't is the known device log
> entry.

| Part | ✅ Passed | ❌ Failed |
| ---- | :-------: | :-------: |
| Backend attacks | 36 | 0 |
| App checks | 6 | 1 |

**Where it ran:** the local Firebase emulators (project `demo-one`) and a debug build of `develop` (`6d6c9d7`) on an Android
emulator, with made-up accounts.

## Backend

### `scripts/pen-test.sh`: 10 attacks

| Who | Attack | Result |
| --- | ------ | :----: |
| Another user | Read, list, overwrite, create and delete the owner's documents (5 attacks) | ✅ Refused |
| Another user | Search every user's goals | ✅ Refused |
| Signed out | Read and write a user's document (2 attacks) | ✅ Refused |
| Owner | Write a top-level collection, and the `users/{uid}` document itself (2 attacks) | ✅ Refused |

### By hand: 26 more

| Who | Attack | Result |
| --- | ------ | :----: |
| Another user | Read and write diary entries, body measurements, periods, habit checks, meals, own foods and support messages (14 attacks) | ✅ Refused |
| Another user | Write the owner's document through the commit API | ✅ Refused |
| Another user | Change their own and the owner's document in one go | ✅ Refused, nothing half-written |
| Another user | Read in a batch, count the owner's goals, list their collections, list all users (4 attacks) | ✅ Refused |
| Another user | Reach the owner's data with an encoded path | ✅ Refused |
| Another user | Search every user's diary and periods (2 attacks) | ✅ Refused |
| Owner | Write below their own document, outside the allowed depth | ✅ Refused |
| Broken token | Read the owner's document | ✅ Refused (400 `invalid jwt`) |
| Signed out | Search every user's goals | ✅ Refused |

## App

| Check | Result | Details |
| ----- | :----: | ------- |
| Data on screen after sign-out | ✅ Pass | Only the sign-in screen, also after reopening |
| Second user sees the first user's data, also offline | ✅ Pass | No journal entry and no goals |
| Files left after sign-out | ✅ Pass | No database, and no file holds the test goal or email |
| Reminders after sign-out | ✅ Pass | No job waiting and no notification |
| Sign-in and reset messages | ✅ Pass | The same for a wrong password and an unknown email |
| Parts other apps can open | ✅ Pass | The launcher and library parts; debug-only tooling is not in the release manifest |
| Personal data in the device log | ❌ Fail | The email and user ID: [finding 3](2026-12-31-security-report.md#3-firebase-writes-the-email-to-the-device-log). No password, sign-in token or goal text |

<p align="center">
  <img src="images/2026-12-31-second-user-offline.png" width="220" alt="The Goals tab of the second user in airplane mode, with no goals"><br>
  <em>The second user in airplane mode: none of the first user's goals.</em>
</p>

## Not tested

> [!WARNING]
> Not tested means unknown, not safe.

- The real Firebase project's settings: password policy, "Email enumeration protection" and the API key's restrictions
- The "Too many tries" block, which the local emulators don't have
- Restoring the app from a real backup
- Google sign-in
- Known weaknesses in the libraries the app uses
- A release build running on a device

## Run it again

```bash
firebase emulators:start --only auth,firestore --project demo-one   # in a second terminal
scripts/pen-test.sh
```

Or `/pen-test` in Claude Code, which also checks the app and writes new reports here.
