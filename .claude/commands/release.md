---
description: Prepare the release or hotfix branch you are on - version, notes, then the PR into master.
---

Follow the `release` skill (`.claude/skills/release/SKILL.md`):

1. Stop unless on `release/X.Y.Z` or `hotfix/X.Y.Z` - the developer cuts the branch.
2. Run `scripts/release-prepare.sh` (version bump + draft notes, local commits).
3. Finish `docs/releases/X.Y.Z.md` and its index row.
4. Show them and wait for approval.
5. Commit, push, create the release ticket and open the PR into `master`, both titled `chore(release): X.Y.Z`.
   Never merge or tag.
