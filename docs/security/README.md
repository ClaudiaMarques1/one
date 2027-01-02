# 🔐 Security

What we check, what we found, and what is still open.

> [!NOTE]
> **Latest check: 2027-01-01** (training reminders and Google Calendar; the app on a phone was not tested). No user could
> reach another user's data. Of two new Low points about calendar sync, one is fixed
> and one accepted. Three older ones are open.

## Reports

| Date | Security review | Pen test | 🔴 Critical | 🟠 High | 🟡 Medium | 🔵 Low |
| ---- | --------------- | -------- | :---------: | :-----: | :-------: | :----: |
| 2027-01-01 | [Findings](2027-01-01-security-report.md) | [Attacks and results](2027-01-01-pen-test-report.md) | 0 | 0 | 0 | 2 |
| 2026-12-31 | [Findings](2026-12-31-security-report.md) | [Attacks and results](2026-12-31-pen-test-report.md) | 0 | 0 | 0 | 3 |
| 2026-12-29 | [Findings and fixes](2026-12-29-security-report.md) | [Attacks and results](2026-12-29-pen-test-report.md) | 0 | 0 | 1 | 6 |

- **Security review:** reads the code and lists what could be abused, how bad it is and how to fix it.
- **Pen test:** attacks the running backend and app, and records what was refused and what got through.

## Open findings

| Finding | Severity | Ticket |
| ------- | :------: | ------ |
| Sign-out leaves calendar events if calendar access was taken away | 🔵 Low | Accepted ([#101](https://github.com/ClaudiaMarques1/one/issues/101)), said under the switch |
| Signing up with a used email says it is in use | 🔵 Low | Kept: without it people wouldn't know why sign-up fails |
| The Firebase client config is in the public git history | 🔵 Low | Check the API key's restrictions by hand |
| Firebase writes the email to the device log at sign-up, sign-in and reset | 🔵 Low | None: suggested to accept |

## Fixed

| Finding | Severity | Ticket |
| ------- | :------: | ------ |
| A signed-out user's data stays on the phone | 🟡 Medium | [#155](https://github.com/ClaudiaMarques1/one/issues/155) |
| Habit reminders stay scheduled after sign-out | 🔵 Low | [#155](https://github.com/ClaudiaMarques1/one/issues/155) |
| Google sign-out doesn't clear the saved account | 🔵 Low | [#155](https://github.com/ClaudiaMarques1/one/issues/155) |
| Recipe links are opened without checking them | 🔵 Low | [#156](https://github.com/ClaudiaMarques1/one/issues/156) |
| Sign-in messages reveal whether an account exists | 🔵 Low | [#156](https://github.com/ClaudiaMarques1/one/issues/156) |

## How a check runs

```mermaid
flowchart LR
    A["/security-review<br/>or /pen-test"] --> B["🔍 Read the code"]
    A --> C["⚔️ Attack the local backend"]
    A --> D["📱 Check the app"]
    B --> E["📄 Reports in docs/security/"]
    C --> E
    D --> E
    E --> F["🎫 A ticket per fix"]
```

Run it before a release, and when a change touches sign-in, the Firestore rules or anything else in
[`security.md`](../../.claude/rules/security.md). The commands are in the
[testing guide](../testing/README.md#security-review-and-pen-test).

## Severity

| Level | Meaning |
| ----- | ------- |
| 🔴 Critical | Anyone can reach or change other people's data |
| 🟠 High | Someone's data can be reached with little effort |
| 🟡 Medium | Personal data is exposed, but only with access to the phone or a backup |
| 🔵 Low | Small leak or hardening; hard to abuse on its own |

> [!IMPORTANT]
> This repo is public. No secrets or personal data in the reports. Once the app is live, a report with an unfixed High or
> Critical finding waits until it is fixed.
