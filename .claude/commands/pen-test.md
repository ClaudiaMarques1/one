---
description: Security review and pen test together, with reports in docs/security/.
---

Follow the `security-review` skill (`.claude/skills/security-review/SKILL.md`), always both parts:

1. **Review:** the branch's changes (or the whole app on `develop`) against `.claude/rules/security.md` plus a general pass.
2. **Pen test:** `scripts/pen-test.sh` and the app checks - local emulators only, never the real Firebase project.
3. Write `docs/security/YYYY-MM-DD-security-report.md` and `-pen-test-report.md`. Anything that did not run is "not tested", never a pass.
4. Give the findings and **stop**; fix only on approval.
