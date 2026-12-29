# #131 Release flow

Branch `feature/dsantana/131-release-skill-claude` (from `develop` at 04dc059). Issue #131 has the full plan.
Process: `docs/releases/README.md`.

## Decisions (user, 2026-12-29)

- First real release is `0.1.0`. The old `v0.1.0` tag had no PR, notes or GitHub release, and was deleted.
- Tags are numeric, no `v`. The tag is pushed by hand and triggers CI.
- The developer cuts the release branch; the script reads the version from its name.
- Bash scripts, no new toolchain.

## Decisions (Claude's, approved with the plan)

- `/bump-version` renamed to `/release`.
- The back-merge PR uses the built-in token instead of a personal one: no secret in a public repo.
- The notes drafter reads PR titles from the merge body, as GitHub's merge subjects only name the branch.

## Checklist

- [x] Issue updated with the plan and `## Checks`
- [x] Scripts + tests, workflows, skill, docs
- [x] Rehearsal on throwaway copies (all but the merge to master, the GitHub release and the back-merge PR)
- [ ] `/verify`, commit, PR to `develop`
- [ ] Owner's one-time setup (`docs/releases/README.md`)
- [ ] Demo: release 0.1.0 - first real run of `release.yml` (GitHub release + back-merge PR)
