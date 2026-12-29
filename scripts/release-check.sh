#!/usr/bin/env bash
# Release gate used by CI (docs/releases/README.md); lists every problem and exits 1 if there are any.
# Needs origin/master and the tags in the clone (actions/checkout with fetch-depth: 0).
#
# Usage: HEAD_REF=release/X.Y.Z PR_TITLE="chore(release): X.Y.Z" scripts/release-check.sh --pr
#        scripts/release-check.sh --tag X.Y.Z
set -euo pipefail

cd "$(dirname "$0")/.."
. scripts/lib/release.sh

mode="${1:-}"
if [ "$mode" != --pr ] && { [ "$mode" != --tag ] || [ -z "${2:-}" ]; }; then
  echo "Usage: scripts/release-check.sh --pr | --tag X.Y.Z" >&2
  exit 1
fi

problems=()
version="$(version_name <"$GRADLE_FILE")"
code="$(version_code <"$GRADLE_FILE")"
if ! is_version "$version"; then
  echo "No valid versionName in $GRADLE_FILE." >&2
  exit 1
fi

# The notes become the public release page, so they must exist, be listed and be finished.
notes="$RELEASES_DIR/$version.md"
if [ ! -f "$notes" ]; then
  problems+=("$notes is missing.")
elif grep -q TODO "$notes"; then
  problems+=("$notes still has a TODO.")
fi
row="$(index_row "$RELEASES_INDEX" "$version")"
if [ -z "$row" ]; then
  problems+=("$RELEASES_INDEX has no row for $version.")
elif [[ "$row" == *TODO* ]]; then
  problems+=("The $version row in $RELEASES_INDEX still has a TODO.")
fi

if [ "$mode" = --pr ]; then
  head="${HEAD_REF:-}"
  title="${PR_TITLE:-}"
  kind="$(branch_kind "$head")"
  if [ -z "$kind" ]; then
    problems+=("Only release/X.Y.Z or hotfix/X.Y.Z branches merge into master (got '$head').")
  else
    if [ "$(branch_version "$head")" != "$version" ]; then
      problems+=("$head doesn't match versionName $version.")
    fi
    last="$(git tag --list | latest_version)"
    while IFS= read -r problem; do
      if [ -n "$problem" ]; then problems+=("$problem"); fi
    done <<<"$(bump_problems "$version" "$kind" "$last" "$version")"
  fi
  expected=$(($(git show "origin/master:$GRADLE_FILE" | version_code) + 1))
  if [ "$code" != "$expected" ]; then
    problems+=("versionCode must be $expected, one above master (got $code).")
  fi
  if [ "$title" != "$(release_title "$version")" ]; then
    problems+=("PR title must be '$(release_title "$version")' (got '$title').")
  fi
elif [ "$2" != "$version" ]; then
  problems+=("Tag $2 doesn't match versionName $version.")
fi

if [ "${#problems[@]}" -gt 0 ]; then
  printf 'x %s\n' "${problems[@]}" >&2
  exit 1
fi
echo "$version ($code) is ready: version, notes and index line up."
