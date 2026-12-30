# Shorter E2E runs

Branch `chore/shorter-e2e`, stacked on #156 (its sign-in message is in `auth-unhappy`): merge #156 first. Asked for by the user on
2026-12-30: E2E took too long.

## Decisions

- [x] Smoke once per ticket, not after every change
- [x] Smoke is sign-up, water, a meal, water still there (was one action in every section: 2m 12s on 2026-12-29, now 1m 10s)
- [x] `auth-unhappy` keeps the wrong password; other messages are in `SignInErrorTest` and `SignInScreenTest`
- [x] Animations off during a run, put back afterwards
- [x] Google sign-in only with `--restore`
- [x] No one-off emulator checks for what a unit test, screen test or Manual step covers

## Next

Push and open the PR once the user agrees, after #156 is merged.
