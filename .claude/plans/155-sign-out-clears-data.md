# #155 Clear a user's data from the phone on sign-out

Branch `feature/cmarques/155-sign-out-clears-data`, from `develop` at d57b9f7. Findings 1 to 3 of `docs/security/2026-12-29-security-report.md`.

## Decided by the user (2026-12-29)

- **Changes made offline that haven't been saved yet:** warn before signing out.
- **Settings:** theme, week start and units stay on the phone. Everything else goes back to its default, including cycle tracking.

## What that means

- Settings only live on the phone, so meal slots and targets, cycle length, rest timer, saved tips and guides are also gone when the
  **same** user signs back in. Period logs, goals and everything else in Firestore come back.

## Approach

1. **Before signing out:** `firestore.waitForPendingWrites()` with a short timeout. Done in time: go on. Not done: show the warning, with
   "Sign out anyway" and "Stay signed in".
2. **Sign-out order (as built):** Firebase `signOut()` first; the clean-up then follows the change of user, so it runs however the session ends:
   reminders -> their leftover names in WorkManager's log file -> Do Not Disturb -> settings -> Credential Manager -> Firestore's offline copy.
   One step failing or hanging (5 s) doesn't stop the ones after it. Then the activity restarts, so no ViewModel or saved state is left.
3. **`FirebaseModule.firestore`** is a `by lazy` val, and an instance can't be used after `terminate()`. It has to give a new instance
   after a clear, with the E2E emulator settings applied again.
4. **On app start with nobody signed in:** run the same clean-up before Firestore is used. Covers the app being killed half way, and phones where someone signed
   out on 0.1.0.
5. **Reminders:** `cancelAllWorkByTag(HabitReminderWorker::class.java.name)`. WorkManager tags all work with its class name, so this also
   catches reminders from 0.1.0. After a sign-in, read the goals once and schedule them again with `applyReminderScheduling`.
6. **Settings:** one `clearPersonal()` in `SettingsRepository` that removes every key except theme, week start and units. A list of what
   to keep, so a setting added later is cleared by default.
7. **Backups:** leave out databases (Firestore's offline copy) and shared preferences (Firebase's sign-in). Settings stay in the backup.
   Both `data_extraction_rules.xml` and `backup_rules.xml`, for cloud and device transfer.

The clean-up is its own class in `backend/auth/` behind small interfaces, so its order and failures can be unit-tested with fakes.

## Check while building

- Sign in must wait until the clean-up is done, or the new user could start on the old offline copy.
- Signing in as someone else **without closing the app** must not flash the first user's data from memory. The pen test only checked it after a restart.
- A running workout when signing out.

All three checked on the emulator, plus: reminders come back after signing in again, the offline warning, and updating a phone that was signed out on the old build.

## Checklist

- [x] `FirebaseModule`: pending writes, clear, new instance
- [x] Clean-up class + unit tests (order, a failing step, nothing pending / pending)
- [x] `clearPersonal()` + test that only theme, week start and units survive
- [x] Reminders: cancel all, schedule again on sign-in
- [x] Credential Manager: `clearCredentialState`
- [x] Clean-up on start when signed out
- [x] Backup rules
- [x] Warning: the standard dialog, text approved by the user
- [x] `security.md`, security docs and README limitations updated
- [x] `./gradlew test lint assembleDebug assembleRelease`, smoke test, storage search after sign-out as in the pen test: nothing found
- [ ] QA pass, PR `Closes #155`

## Next

Commit, ask to push and open the PR, then the user's Manual steps on #155.
