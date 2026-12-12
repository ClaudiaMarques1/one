# #93 Default rest timer

Branch `feature/cmarques/93-default-rest-timer` (from `develop` at a3e16eb, 2026-12-12). Issue #93 (no body).

## Scope (mine - the issue had none; part of the user's list for 2026-12-12)

- Settings -> Workout gets a **Default rest timer** card: Off, 0:30, 1:00, 1:30, 2:00, 3:00 (the rest sheet's
  options, two rows of three). Default 1:30 = today's `DEFAULT_REST_SECONDS`. Stored in DataStore.
- It applies to exercises **added** from the picker - to a template being built, or to a running workout - and
  to Repeat for exercises the template doesn't have. Exercises already in a template keep their own rest.
- Not changed: "Save as template" from a session keeps 90 s for exercises without a source template.
- No handover: the Settings card / segmented style.

## Checklist

- [x] Settings repo / VM + DataStore key `defaultRestSeconds`; picker + Repeat pass it; tests
- [x] Settings card; emulator check; screenshot
- [ ] PR, /verify

## Next

User ticks the Manual steps on #93; then CI and "merge".
