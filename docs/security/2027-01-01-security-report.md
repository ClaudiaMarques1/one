# 🔍 Security report - 2027-01-01

[← Security](README.md) · [Pen test report →](2027-01-01-pen-test-report.md)

> [!NOTE]
> **No way for one user to reach another user's data. Two new Low points, both about calendar sync: one fixed, one accepted.** Checked for training
> reminders and Google Calendar ([#101](https://github.com/ClaudiaMarques1/one/issues/101)). Neither was tried on a device.

| 🔴 Critical | 🟠 High | 🟡 Medium | 🔵 Low |
| :---------: | :-----: | :-------: | :----: |
| 0 | 0 | 0 | 2 |

**Scope:** what `feature/cmarques/101-training-reminders` changes against `develop`, at `de31779`: the calendar permissions,
calendar sync, the `.ics` file, the calendar intent, workout reminders, the new settings and the sign-out clean-up. The rest of
the app was not re-reviewed; its three open points are in [2026-12-31](2026-12-31-security-report.md).

## Summary

| # | Finding | Severity | How we know | Status |
| :-: | ------- | :------: | ----------- | ------ |
| 1 | [Sync can pick another Google account's calendar](#1-sync-can-pick-another-google-accounts-calendar) | 🔵 Low | Code | Fixed after the review |
| 2 | [Sign-out leaves calendar events if access was taken away](#2-sign-out-leaves-calendar-events-if-access-was-taken-away) | 🔵 Low | Code | Accepted, said under the switch |

## Findings

### 1. Sync can pick another Google account's calendar

**🔵 Low** · [`AndroidCalendarRepository.kt:26`][pick]

- **What happens:** with several Google accounts on the phone, sync takes the first primary calendar it finds. That doesn't have
  to be the account used in the app, and the app doesn't say which one it took.
- **How it could be abused:** workout names, exercises and times can end up in a work or shared account, where others may see them.
- **Fix:** prefer the calendar of the signed-in email, or let the user choose, and show the account under the switch.
- **Done:** sync prefers the signed-in email's calendar, else the first one, and names the account under the switch.

### 2. Sign-out leaves calendar events if access was taken away

**🔵 Low** · [`CalendarSync.kt:24`][sync], [`AuthViewModel.kt:160`][sign-out]

- **What happens:** if calendar access was removed in Android's settings, sign-out can't delete the coming events. The app's
  list of its events is cleared anyway, so it can't remove them later either.
- **How it could be abused:** the next person using the phone can read the planned workouts in the calendar.
- **Fix:** suggested to accept, and say so in the privacy text or under the switch. Without access the app can't delete them.
- **Done:** accepted; the note under the switch says events are removed while calendar access is allowed.

## Worth knowing

- The `.ics` text escaping leaves carriage returns as they are. The names come from the user's own workouts and single-line
  fields, so only the user's own file could be affected.
- "Add to Google Calendar" hands the event to whichever app answers the calendar intent; the user sees it before saving.
- Workout reminders show the workout name in the notification, as habit reminders show the habit name.
- Past events stay in the calendar after sign-out, on purpose.

<details>
<summary><b>Checked and fine</b></summary>

- `firestore.rules` and the workflows are unchanged since the last review, and no new collection or web address was added.
- The manifest adds only `READ_CALENDAR` and `WRITE_CALENDAR`, asked when sync is turned on. No new activity, service or receiver.
- The calendar query uses parameters, and reads only calendar ids, no events.
- Sync changes and deletes only events whose ids the app stored itself.
- The file is written only to the document the user picked.
- Sign-out cancels the workout reminders and removes the new settings.
- The app code logs nothing. `app/google-services.json` was not read and is not tracked.

</details>

[pick]: https://github.com/ClaudiaMarques1/one/blob/de31779/app/src/main/kotlin/app/theone/android/backend/database/workout/dao/AndroidCalendarRepository.kt#L26
[sync]: https://github.com/ClaudiaMarques1/one/blob/de31779/app/src/main/kotlin/app/theone/android/backend/workout/planner/CalendarSync.kt#L24
[sign-out]: https://github.com/ClaudiaMarques1/one/blob/de31779/app/src/main/kotlin/app/theone/android/backend/auth/AuthViewModel.kt#L160
