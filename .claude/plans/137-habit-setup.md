# 137 - Habit setup: tick boxes for habits and tasks

Ticket: https://github.com/ClaudiaMarques1/one/issues/137 - "Habit/Goals to be changed to a tick box setup, not just
reminders but also tasks to complete." Branch `feature/cmarques/137-habit-setup` from `develop` (`9c8ff24`).

## Decisions

User, 2026-12-30:

- A goal holds daily **habits** (ticks start again every day) and one-off **tasks** (ticked once, stay done).
- A habit with several times gets **one tick per time**.
- #96 (tick today's habits on Home + Goals) is part of this ticket; its optional habit icons are left out.
- Current style, no design handover.

Made while building:

- Habit ticks: `users/{uid}/habitChecks/{date}`, a list of keys (`habitId` or `habitId:reminderId`), changed with
  arrayUnion / arrayRemove. The existing Firestore rule covers it.
- A task is a `Habit` with `task = true`; `doneOn` holds the day it was done, in the goal itself.
- A time counts also when its bell is off: the bell is only about the notification.
- Home shows three boxes at a time (by time, then habits without one, then tasks) and moves on when all three are ticked,
  so a wrong tap can be undone. A task done on an earlier day leaves Home and the count, but stays in its goal.
- The day changes when Home or Diary comes back into view, not at midnight while looking at it.

Not in this ticket: Google Tasks, due dates or reminders for tasks, history or streaks, muting a ticked habit's reminder.

## Checklist

- [x] Data, ViewModel, Home rows, unit tests
- [x] Goals tab, goal builder, Home card, guide texts, screen tests, README
- [x] test (681), lint, assembleDebug
- [x] Smoke, QA pass on the local Firebase emulators with a test account, screenshots
- [ ] Ticket `## Checks`, commit, push, PR (closes #137 and #96)
- [ ] User's Manual steps + CI, PR ready

## Next step

User's Manual steps + CI, then PR ready.
