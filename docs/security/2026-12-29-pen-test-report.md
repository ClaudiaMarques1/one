# ⚔️ Pen test report - 2026-12-29

[← Security](README.md) · [Security report →](2026-12-29-security-report.md)

> [!NOTE]
> **All 21 attacks on the backend were refused.** On the phone, 4 of 7 checks showed something to improve.

| Part | ✅ Passed | ❌ Failed |
| ---- | :-------: | :-------: |
| Backend attacks | 21 | 0 |
| App checks | 3 | 4 |

**Where it ran:** the local Firebase emulators (project `demo-one`) and a debug build on an Android emulator, with made-up accounts.
Never the real project.

## Backend

```mermaid
flowchart LR
    A["👤 Owner"] -->|"✅ allowed"| D[("Owner's data")]
    B["🕵️ Another user"] -->|"⛔ refused"| D
    C["🚪 Signed out"] -->|"⛔ refused"| D
```

### `scripts/pen-test.sh`: 10 attacks

| Who | Attack | Result |
| --- | ------ | :----: |
| Another user | Read the owner's document | ✅ Refused |
| Another user | List the owner's collection | ✅ Refused |
| Another user | Overwrite the owner's document | ✅ Refused |
| Another user | Create a document for the owner | ✅ Refused |
| Another user | Delete the owner's document | ✅ Refused |
| Another user | Search every user's goals | ✅ Refused |
| Signed out | Read a user's document | ✅ Refused |
| Signed out | Write a user's document | ✅ Refused |
| Owner | Write a top-level collection | ✅ Refused |
| Owner | Write the `users/{uid}` document itself | ✅ Refused |

### By hand: 11 more

<details open>
<summary><b>Other ways in</b></summary>

| Who | Attack | Result |
| --- | ------ | :----: |
| Another user | Write the owner's document through the commit API | ✅ Refused |
| Another user | Change their own and the owner's document in one go | ✅ Refused, nothing half-written |
| Another user | Read the owner's document in a batch | ✅ Refused |
| Another user | Count the owner's goals | ✅ Refused |
| Another user | List the owner's collections | ✅ Refused |
| Another user | List all users | ✅ Refused |
| Another user | Reach the owner's data with an encoded path | ✅ Refused |
| Another user | Search every user's diary | ✅ Refused |
| Owner | Write below their own document, outside the allowed depth | ✅ Refused |
| Broken token | Read the owner's document | ✅ Refused |
| Signed out | Search every user's goals | ✅ Refused |

</details>

### Can the script be trusted?

It was also run on copies of the rules weakened on purpose:

| Rules | Attacks that got through | Script |
| ----- | :----------------------: | ------ |
| The real ones | 0 of 10 | Passes |
| Any signed-in user is allowed | 5 of 10 | Fails, as it should |
| Open to everyone | 10 of 10 | Fails, as it should |
| Emulators off | - | Says nothing was tested |

## App

| Check | Result | Details |
| ----- | :----: | ------- |
| Data on screen after sign-out | ✅ Pass | Only the sign-in screen |
| Second user sees the first user's goal, also offline | ✅ Pass | Nothing shown |
| Parts other apps can open | ✅ Pass | Only the main screen and standard library parts |
| Files left after sign-out | ❌ Fail | The goal is still in storage: [finding 1](2026-12-29-security-report.md#1-a-signed-out-users-data-stays-on-the-phone) |
| Reminders after sign-out | ❌ Fail | Still queued: [finding 2](2026-12-29-security-report.md#2-habit-reminders-stay-scheduled-after-sign-out) |
| Sign-in messages | ❌ Fail | Different for an unknown email: [finding 5](2026-12-29-security-report.md#5-sign-in-messages-reveal-whether-an-account-exists) |
| Personal data in the device log | ❌ Fail | The email at sign-up: [finding 7](2026-12-29-security-report.md#7-firebase-writes-the-email-to-the-device-log). No password, sign-in token or goal text |

<p align="center">
  <img src="images/2026-12-29-second-user-offline.png" width="220" alt="The Goals tab of the second user in airplane mode, with no goals"><br>
  <em>The second user in airplane mode: none of the first user's goals.</em>
</p>

## Not tested

> [!WARNING]
> Not tested means unknown, not safe.

- The real Firebase project's settings, such as "Email enumeration protection"
- Restoring the app from a real backup
- Google sign-in
- Whether a queued reminder really appears after signing out

## Run it again

```bash
firebase emulators:start --only auth,firestore --project demo-one   # in a second terminal
scripts/pen-test.sh
```

Or `/pen-test` in Claude Code, which also checks the app and writes new reports here.
