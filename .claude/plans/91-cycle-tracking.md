# #91 Journal: optional cycle tracking

## Merged 2026-12-12

PR #109 merged into `develop` on the user's go-ahead (CI green, every #91 item ticked); #91 closed, card Done.

Branch `feature/cmarques/91-cycle-tracking` (from `develop` at 94919f3, 2026-12-12). Issue #91.
Handover: `OneApp-designs/Diary/design_handoff_cycle_tracking/` (README + `Home Redesign.dc.html` 1e/1f,
`Diary Journal Redesign.dc.html` 4b, `Calendar Redesign.dc.html` 6a / 6a dark), 2026-12-12.

## Scope (user, 2026-12-12)

Only the three parts in the handover: **Settings** (1e Diary row + 1f Settings > Diary), **Journal**
(4b Cycle block), **Calendar** (6a summary card, period / predicted dots, legend, day-sheet Cycle card).
- "Factor into workouts": **not in #91** - no Workout changes. (Possible follow-up, design first.)
- Gender / inclusive option: **switch only** - anyone can turn tracking on; no gender field.
- Period logs: **Firestore** `users/{uid}/periods` (owner-only rule covers it). Flow + symptoms on the
  journal entry. Switch + cycle length (+ hidden period length) in DataStore settings.

## Facts from the handover

- Off by default; when off, no cycle UI anywhere.
- Colours: accent `#AD1457` / dark `#F48FB1`, on-accent `#FFFFFF` / `#3B0A1E`, tint `#FCE4EC` / `#2E1620`,
  disabled `#EDE7E3`+`#8A837C` / `#2A2725`+`#6F6B67`.
- 1f: switch `Track menstrual cycle`; when on: `Typical cycle length` stepper, default 28 - **no upper limit, minimum 1 day** (user, 2026-12-12: "we cannot predict each person"; the handover said 21-40),
  `Last period started` (read-only, latest logged start, e.g. `8 October`). Settings row summary
  `Cycle tracking: Off/On`.
- 4b: block between Sleep and Anything sore?; header `Cycle` + `Day 3 of 28` (latest start on/before the
  entry date; hidden if none); Period None/Spotting/Light/Medium/Heavy (single, tap again clears);
  Symptoms chips (8, multi). Saving with flow != None and no flow the day before = new period start.
- 6a: summary card (between month stats and Training this week), dots (filled logged, ring predicted),
  legend Period / Predicted before Today; day sheet Cycle card first, with Period started / Remove this
  period / Period ended this day / disabled future + note. A start replaces any start in the next 4 days.
- Predictions: logged days = start .. start+length-1 (default 5); next 3 starts at lastStart + cycle x n,
  5 days each, only after today. Not a medical feature - no fertility wording.

## Existing code it touches

- `settings/frontend/SettingsSections.kt` (Diary row already exists, `No settings yet`) + `SettingsScreen.kt`
  (`SettingsSectionContent`) + `SettingsRepository` / `DataStoreSettingsRepository` / `FakeSettingsRepository`.
- `diary/journal/backend/DiaryEntry.kt` (+ `flow`, `cycleSymptoms`), `DiaryViewModel`, `frontend/DiaryEntryComposer.kt`.
- `calendar/backend/CalendarViewModel.kt` (already reads Diary + Strength + Cardio repos), `frontend/CalendarScreen.kt`.

## Decisions (mine)

- Package `diary/cycle/backend/`: `PeriodLog` (Firestore model: `start` ISO key, `lengthDays`), `CycleRepository`
  + `FirestoreCycleRepository` + `FakeCycleRepository`, pure `CycleMath` (cycle day, period day, logged /
  predicted days, start replacement) with unit tests. UI stays in the three screens' own packages.
- The enum is `PeriodFlow` (not `Flow` - clashes with kotlinx `Flow`); stored on `DiaryEntry` as a String
  (`flow: String = ""`, "" = not logged), like `mood`.
- Journal start rule also skips a date already inside a logged period (so a period started in Calendar
  isn't started twice).
- Colours in `ui/theme/CycleColors.kt`.
- The entry field is `periodFlow` (not `flow` as the handover sketched - reads as kotlinx `Flow`), with a
  `DiaryEntry.flow` extension. Periods are `PeriodLog` docs with the start date as the id (one start per day).
- One `CycleViewModel` (`diary/cycle/backend`) serves Settings, the journal and the Calendar; the journal's
  start rule lives in `DiaryViewModel` (it has the entries). Logic in `Cycle.kt`, copy in `CycleText.kt`.
- Security (2026-12-12): new collection is under `users/{uid}/periods` - owner-only rule covers it; no logging;
  no manifest change; DataStore holds only the switch and lengths (not health data).

## Checklist

- [x] Handover read; scope settled with the user (2026-12-12)
- [x] Outward start batch: `enhancement` label + `## Checks` (with Manual steps) on #91, card -> In Progress
- [x] Backend: PeriodLog, CycleRepository (+ Firestore, Fake), CycleMath + tests; settings keys + tests
- [x] Settings: Diary row summary, 1f screen
- [x] Journal: DiaryEntry fields, 4b block, period-start rule + tests
- [x] Calendar: summary card, dots, legend, day-sheet Cycle card + VM tests
- [x] Security checklist (new collection, health data, no logging); test lint assembleDebug; emulator
- [x] /verify, screenshots `docs/screenshots/91-cycle-tracking/`, PR

## Draft Manual steps

1. Settings - expect Diary row `Cycle tracking: Off`; open it - expect `Track menstrual cycle` off
2. Turn it on - expect `Typical cycle length 28 days` and `Last period started` rows; row summary `On`
3. Stepper - expect one day per tap, down to 1 day (`1 day`), no upper limit
4. Journal -> new entry - expect a Cycle block between Sleep and Anything sore?
5. Pick Medium, then tap again - expect it clears; pick symptoms - expect chips with a check
6. Save with a flow - expect `Last period started` = that date; Calendar shows period dots for 5 days
7. Calendar - expect the cycle summary card, Period / Predicted legend, predicted rings after today
8. Day sheet on a past day - `Period started this day` - expect dots from that day; first day shows
   `Remove this period`, a later day `Period ended this day` shortens it
9. Future day - expect the start button disabled with the note
10. Turn tracking off - expect no Cycle block, no dots, card or legend
11. Dark theme - expect the dark cycle colours

## Next

2026-12-12: committed, pushed, PR opened; /verify ticked Automated, the user ticked every Manual step; screenshots
and QA report on #91; card In Review. Waiting for CI and the user's review - merge only on their "merge".
Follow-ups to suggest: cycle info in Workout (design first); a gender / inclusive option if still wanted.
