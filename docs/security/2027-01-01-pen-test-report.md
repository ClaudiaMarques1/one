# ⚔️ Pen test report - 2027-01-01

[← Security](README.md) · [Security report →](2027-01-01-security-report.md)

> [!NOTE]
> **All 10 attacks on the backend were refused. The app was not tested**, so this says nothing new about the phone.

| Part | ✅ Passed | ❌ Failed |
| ---- | :-------: | :-------: |
| Backend attacks | 10 | 0 |
| App checks | not tested | not tested |

**Where it ran:** the local Firebase emulators (project `demo-one`), with made-up accounts, on the rules of `de31779`.

## Backend

### `scripts/pen-test.sh`: 10 attacks

| Who | Attack | Result |
| --- | ------ | :----: |
| Another user | Read, list, overwrite, create and delete the owner's documents (5 attacks) | ✅ Refused |
| Another user | Search every user's goals | ✅ Refused |
| Signed out | Read and write a user's document (2 attacks) | ✅ Refused |
| Owner | Write a top-level collection, and the `users/{uid}` document itself (2 attacks) | ✅ Refused |

The owner could read and write their own document (control). 200 kB of text and an unknown field in their own area were
accepted, as before.

## Not tested

> [!WARNING]
> Not tested means unknown, not safe.

- **All app checks**, because no Android emulator was run (the computer was short of memory): data on screen after sign-out,
  a second user's view, files left on the phone, reminders after sign-out, sign-in messages, exported parts and the device log
- Calendar sync on a device: which calendar it picks, and what sign-out removes
- The 26 hand-made backend attacks of [2026-12-31](2026-12-31-pen-test-report.md). The rules are unchanged since then
- The real Firebase project's settings and Google sign-in

## Run it again

```bash
firebase emulators:start --only auth,firestore --project demo-one   # in a second terminal
scripts/pen-test.sh
```
