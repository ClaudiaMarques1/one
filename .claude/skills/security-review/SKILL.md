---
name: security-review
description: Security review and pen test of this app in one go - reads the code for security problems, attacks the backend on the local Firebase emulators, and writes two reports to docs/security/. Use when the user asks for a security review, a security check or a pen test, e.g. "/security-review" or "/pen-test".
---

# Security review and pen test

Always both parts, with a report for each. Replaces Claude Code's built-in `/security-review` in this repo (#149), so part 1 covers the
general checks too. Changes nothing in the app: findings first, fixes only once approved.

## Limits

- Only this app, and only the **local Firebase emulators** (project `demo-one`). Never the real Firebase project, a real
  account or anyone's real data. Emulators not available? Report part 2 as "not tested" - don't use the real project instead.
- No load or denial-of-service testing. Nothing against third parties (Google sign-in, Open Food Facts, TheMealDB, jsDelivr).
- Never read or echo `app/google-services.json`.
- Reports are committed, and the repo is public, so keep secrets and personal data out of them. Once the app is live, ask the
  user before committing a report with an unfixed High or Critical finding.

## Part 1 - Security review (reads the code)

1. Scope: `git diff origin/develop...HEAD` plus uncommitted changes. No changes (on `develop`), or asked for everything:
   review the whole app.
2. Go through `.claude/rules/security.md`, row by row, and check its baseline is still true.
3. General pass: missing access checks, injection (file paths, URLs, intents), data sent or stored unencrypted, unsafe parsing
   of network or barcode data, secrets in code, and workflow inputs used in a shell command.
4. Trace each suspicion to a way it could really be abused. If you can't, leave it out or list it under "Worth knowing".

## Part 2 - Pen test (attacks the running backend and app)

1. **Backend.** `scripts/pen-test.sh`. It needs the emulators; if they are off and the Firebase CLI is installed, start
   `firebase emulators:start --only auth,firestore --project demo-one` in the background and stop it afterwards (only if you
   started it). Exit 0 = all refused, 1 = something got through, 2 = not tested.
2. **App**, on an Android emulator with the debug build and the Firebase emulators from `scripts/e2e.sh --studio` (keeps running;
   start it in the background). Drive it with `scripts/ui.sh`:
   - Open the app **only with `scripts/ui.sh launch-e2e`**, every time. Plain `launch` uses the real Firebase project.
   - Someone signed in already? Sign them out before anything else, and never open or note their data.
   - Sign up made-up `@one.test` users. After the first, check it exists on the local Auth emulator; if not, stop the app checks.
   - Run `adb logcat -c` first, so only this run is in the log. Afterwards, tell the user to sign in to their own account again.

   | Check | Expect |
   |---|---|
   | Sign in as a test user, save a diary entry, sign out, open the app again | Nothing of that user on screen |
   | Sign in as a second test user | None of the first user's data, also offline |
   | Wrong password, then an unknown email | Neither message tells whether the account exists |
   | `adb logcat` while signing in and saving | No email, uid, token or diary text |
   | `adb shell run-as app.theone.android ls -R` after signing out | List what is left on the device; judge it with `allowBackup` |
   | `adb shell dumpsys package app.theone.android` | Only the launcher activity and known library parts are exported |

   No emulator or `adb`: report these as "not tested", with the reason.

A check that did not run is never a pass.

## Report

Write two files in `docs/security/`, linked to each other: `YYYY-MM-DD-security-report.md` (findings) and
`YYYY-MM-DD-pen-test-report.md` (attacks and results). Add `-2`, `-3` if they exist; never overwrite one. No tokens, passwords,
real emails or real user data, also not in screenshots (`docs/security/images/`).

Copy the layout of the 2026-12-29 pair:

- **Security report:** result in a note, count per severity, scope and commit, a summary table, then per finding: what happens,
  how it could be abused, the fix, the `file:line` (linked at a fixed commit), and whether it was confirmed by running it. End
  with "Worth knowing" (accepted risks, the "Known" section of security.md) and what was checked and fine.
- **Pen test report:** passed / failed counts, where it ran, a row per attack and app check, and a "Not tested" list with reasons.

Then update `docs/security/README.md`: the latest result, a row under Reports, and the open findings with their tickets.

Then give the user the paths, the result and the findings, worst first, and **stop**. On approval, fix them on a branch,
re-run the part that found them, and add the outcome to the reports.

## What NOT to do

- Don't change `firestore.rules` or app code to make a check pass before the user approves the fix.
- Don't point `scripts/pen-test.sh` anywhere else; its addresses are fixed on purpose.
- Don't call something safe because it wasn't tested.
