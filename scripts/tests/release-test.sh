#!/usr/bin/env bash
# Tests for the release rules in scripts/lib/release.sh. No device, network or Gradle needed.
#
# Usage: scripts/tests/release-test.sh
set -euo pipefail

cd "$(dirname "$0")/../.."
. scripts/lib/release.sh

passed=0
failed=0

# check <name> <expected> <actual>
check() {
  if [ "$2" = "$3" ]; then
    passed=$((passed + 1))
  else
    failed=$((failed + 1))
    printf 'FAIL %s\n  expected: %s\n  actual:   %s\n' "$1" "$2" "$3"
  fi
}
valid() { if is_version "$1"; then echo yes; else echo no; fi; }

check "plain version" yes "$(valid 0.1.0)"
check "v prefix" no "$(valid v0.1.0)"
check "leading zero" no "$(valid 0.01.0)"
check "suffix" no "$(valid 0.1.0-rc1)"
check "two parts" no "$(valid 0.1)"

check "compares numerically" 1 "$(compare_versions 0.10.0 0.9.0)"
check "compares lower" -1 "$(compare_versions 0.9.9 1.0.0)"
check "compares equal" 0 "$(compare_versions 1.2.3 1.2.3)"
check "latest ignores other tags" 0.10.0 "$(printf '%s\n' v9.0.0 0.2.0 0.10.0 beta 0.9.1 | latest_version)"
check "latest with no release" "" "$(printf 'v0.1.0\n' | latest_version)"

check "release branch version" 0.1.0 "$(branch_version release/0.1.0)"
check "hotfix branch kind" hotfix "$(branch_kind hotfix/0.1.1)"
check "other branch" "" "$(branch_kind feature/x/1-y)"
check "release branch with v" "" "$(branch_version release/v0.1.0)"

check "first release may keep versionName" "" "$(bump_problems 0.1.0 release "" 0.1.0)"
check "first release can't go lower" "0.1.0 is lower than the current versionName 0.2.0." \
  "$(bump_problems 0.1.0 release "" 0.2.0)"
check "minor release" "" "$(bump_problems 0.2.0 release 0.1.3 0.1.3)"
check "already released" "0.1.0 must be higher than 0.1.0." "$(bump_problems 0.1.0 release 0.1.0 0.1.0)"
check "release with a patch" "A release bumps major or minor, so it ends in .0 (got 0.1.1)." \
  "$(bump_problems 0.1.1 release 0.1.0 0.1.0)"
check "hotfix" "" "$(bump_problems 0.1.1 hotfix 0.1.0 0.1.0)"
check "hotfix on another minor" "A hotfix only bumps the patch of 0.1.0." \
  "$(bump_problems 0.2.1 hotfix 0.1.0 0.1.0)"
check "hotfix before any release" "There is no release to hotfix yet." \
  "$(bump_problems 0.1.1 hotfix "" 0.1.0)"

gradle=$'        versionCode = 12\r\n        versionName = "0.3.0"\r\n'
check "reads versionName (CRLF)" 0.3.0 "$(printf '%s' "$gradle" | version_name)"
check "reads versionCode (CRLF)" 12 "$(printf '%s' "$gradle" | version_code)"

merge="Merge pull request #129 from ClaudiaMarques1/feature/x"
check "PR title from the merge body" "Features|meals: search recipes (#87) - PR #129" \
  "$(note_line "$merge" "feat(meals): search recipes (#87)")"
check "title without scope" "Chores and docs|add a licence - PR #129" "$(note_line "$merge" "docs: add a licence")"
check "perf is a fix" "Fixes|data: bound queries - PR #129" "$(note_line "$merge" "perf(data): bound queries")"
check "title that isn't conventional" "Other|Add calendar - PR #129" "$(note_line "$merge" "Add calendar")"
check "conventional merge subject" "Chores and docs|docs: Restructure README" \
  "$(note_line "chore(docs): Restructure README" "")"
check "squashed PR" "Features|meals: search recipes (#12)" "$(note_line "feat(meals): search recipes (#12)" "")"
check "back-merge left out" "" "$(note_line "$merge" "chore(release): merge 0.1.0 back into develop")"
check "branch sync left out" "" "$(note_line "Merge branch 'develop' into x" "")"

notes="$(printf '%s\n' "Fixes|b" "Features|a & c/d" | build_notes 0.2.0 2026-12-29)"
check "notes sections in order" "## Summary,## Features,## Fixes,## Firestore rules and data,## Manual steps," \
  "$(grep '^## ' <<<"$notes" | tr '\n' ',')"
check "notes bullet" 1 "$(grep -cxF -- "- a & c/d" <<<"$notes")"
check "notes title" "# 0.2.0" "$(head -1 <<<"$notes")"

index="$(mktemp)"
trap 'rm -f "$index"' EXIT
printf '%s\n' "# Releases" "" "_No releases yet._" "" "| Release | Date | Notes |" "|---|---|---|" "" "End" >"$index"
first="$(add_index_row "$index" 0.1.0 2026-12-29)"
check "placeholder removed" 0 "$(grep -c "No releases" <<<"$first" || true)"
printf '%s\n' "$first" >"$index"
add_index_row "$index" 0.2.0 2027-01-10 >"$index.new" && mv "$index.new" "$index"
check "newest row first" "| [0.2.0](0.2.0.md) | 2027-01-10 | TODO: one-line summary |" \
  "$(grep '^| \[' "$index" | head -1)"
check "older row kept" "| [0.1.0](0.1.0.md) | 2026-12-29 | TODO: one-line summary |" "$(index_row "$index" 0.1.0)"
check "missing row" "" "$(index_row "$index" 0.3.0)"

echo "$passed passed, $failed failed"
[ "$failed" -eq 0 ]
