# #101 - training reminders + Google Calendar

Handover: `OneApp-designs/Calendar/design_handoff_training_planner` (4a, Behaviour).

## Decisions
- Reminders first, then Google Calendar, on `feature/cmarques/101-training-reminders`.
- Reminders are one-time WorkManager jobs for the next 28 days, all replaced whenever the plan changes while the
  app is open (`WorkoutReminderSync` in `OneNavHost`). Not opened for 4 weeks = they stop.
- Not exact alarms: Android can deliver a few minutes late, no extra permission.
- The nudge checks `workoutStartedDate` (DataStore, cleared at sign-out); opening a workout or course sets it.
- Notification permission is asked on Save plan. Existing plans already default to 1 hour + nudge.
- Sign-out cancels the jobs (`AuthViewModel.removeUserData`) and removes the coming calendar events.
- Sync writes the next 28 days to the primary `com.google` calendar; which events are the app's is kept on the
  phone (`syncedCalendarEvents`). So a reinstall, or a second phone, adds them again.
- Button: calendar app for a Google sign-in, `.ics` otherwise ("Calendar file saved").

- Security review 2027-01-01: sync prefers the signed-in email's calendar and names it under the switch (fixed);
  events left behind when calendar access was taken away is accepted and said under the switch.

## Checklist
- [x] Reminder rules, scheduler, worker, Reminders card, tests
- [x] Smoke; on the emulator the 30-min reminder arrived on time and sign-out removed the jobs (nudge: unit logic only)
- [x] Google Calendar: one-off button (intent / `.ics`)
- [x] Google Calendar: sync switch (`CalendarContract`, READ/WRITE_CALENDAR)
- [x] Flowcharts, screenshots
- [x] Smoke again; on the emulator: `.ics` file and access prompt. Not run: calendar app intent and real sync
      (a Google account is on the emulator, so that writes to a real calendar - user's Manual steps)
- [x] QA: steps 1-4 and 6 pass (nudge arrived on time, skipping a day dropped its 2 jobs); 5 and 7-10 are the user's
- [x] `/security-review`: 2 Low, handled; `test lint assembleDebug` green after
- [ ] User: Manual steps 4, 5, 7-10; CI
