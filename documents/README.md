# Security reports

`/security-review` (or `/pen-test`) writes its reports here as `YYYY-MM-DD-security-report.md`, and they are committed with the
rest of the repo. No secrets or personal data in them. Once the app is live, a report with an unfixed High or Critical finding
waits until it is fixed. How it works: [`security-review`](../.claude/skills/security-review/SKILL.md).

| Report | Result |
| ------ | ------ |
| [2026-12-29](2026-12-29-security-report.md) | 1 Medium, 3 Low. Backend attacks all refused; app checks not run |
