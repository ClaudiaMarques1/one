# #149 Security review and pen test

Branch `feature/dsantana/149-security-skills` from `develop` (eee1124).

## Decisions

- User (Diogo), 2026-12-29: the review and the pen test always run together, and write one report to `documents/`.
- User (Claudia), 2026-12-29: reports moved to `docs/security/`, split into a security report and a pen test report.
- One skill, `security-review`, started by `/security-review` or `/pen-test`. A project skill with that name replaces Claude Code's
  built-in one, so it also does the general pass. This replaces the decision in #27.
- Reports are committed (user, 2026-12-29: the app isn't live). Once it is, ask first when a High or Critical finding is unfixed.
- `scripts/pen-test.sh` has fixed local addresses and no options, so it can't reach the real project. Bash and curl only.

## Checklist

- [x] Skill, both commands, `skills.md`, `security.md`, `CLAUDE.md` (always-loaded docs still 219 lines)
- [x] `scripts/pen-test.sh`: refused with the emulators off; passes on the real rules; caught two weakened copies of the rules
- [x] First run of both parts, report written
- [ ] App checks on an Android emulator (not possible on Diogo's machine)
- [ ] PR reviewed and merged

## Next

Decide with Claudia which findings of the first report to fix; each gets its own ticket.
