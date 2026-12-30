---
name: release
description: Prepares a release from the release/X.Y.Z or hotfix/X.Y.Z branch the developer has cut - bumps versionName/versionCode, writes the release notes from the merged PRs and, once approved, pushes and opens the release PR into master. Use when the user asks to release, prepare a release, or bump the version, e.g. "/release".
---

# Release

Process, versioning rules and the steps after this skill: `docs/releases/README.md`.

1. **Branch.** The developer cuts it, not you. If the current branch isn't `release/X.Y.Z` or
   `hotfix/X.Y.Z`, stop and give them the command:
   - release: `git switch develop && git pull && git switch -c release/X.Y.Z`
   - hotfix: `git fetch origin && git switch --no-track -c hotfix/X.Y.Z origin/master`
2. **Prepare.** Run `scripts/release-prepare.sh`. It makes two local commits: the version bump, and draft
   notes with their index row. If it refuses, report its message and stop - don't bump or draft by hand.
   If `docs/releases/X.Y.Z.md` already exists on the branch, it has run before: carry on from step 3.
3. **Finish the notes** in `docs/releases/X.Y.Z.md`:
   - Summary: two or three lines on what the release brings to someone using the app.
   - Features / Fixes: reword PR titles into plain descriptions, merge phases of the same feature into one
     line, keep the PR numbers.
   - Firestore rules and data: `git diff --stat <last tag>..HEAD -- firestore.rules` (first release: compare
     with `origin/master`). If it changed, say the rules must be deployed; otherwise "None."
   - Manual steps: anything to do by hand, otherwise "None."
   - The one-line summary in the `docs/releases/README.md` table.

   Hotfix: commit the `fix(...)` on this branch too, and describe it under Fixes.
4. **Stop for approval.** Show the version, versionCode and the finished notes. Nothing has been pushed.
5. **Once approved:** commit `docs(release): X.Y.Z summary`, `git push -u origin <branch>`, then
   - create the release ticket: `gh issue create --title "chore(release): X.Y.Z"`, listing the remaining steps of
     `docs/releases/README.md` as checkboxes (example: #139), and add it to the board;
   - `gh pr create --base master --title "chore(release): X.Y.Z"` with the notes as its body and
     `Release ticket: #<n>` on top.
6. **Hand over.** Give the PR link and the remaining steps, and stop: merge with a merge commit, tag
   `master`, merge the back-merge PR, close the ticket.

## What NOT to do

- Don't cut the branch, merge a PR, or create or push a tag - pushing the tag publishes the release.
- Don't edit `versionName` / `versionCode` by hand, or prefix versions with `v`.
- Don't add attribution lines to the commits, the notes or the PR.
