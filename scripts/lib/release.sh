# Sourced by scripts/release-prepare.sh, scripts/release-check.sh and scripts/tests/release-test.sh:
# the release rules (docs/releases/README.md). No git and no network here - callers pass in versions,
# tags, PR titles and file paths. "Version" always means a plain X.Y.Z, which is also the tag name.

GRADLE_FILE="app/build.gradle.kts"
RELEASES_DIR="docs/releases"
RELEASES_INDEX="$RELEASES_DIR/README.md"

# is_version <text> - true for X.Y.Z without leading zeros, "v" or suffix.
is_version() {
  [[ "$1" =~ ^(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)$ ]]
}

# compare_versions <a> <b> - prints -1, 0 or 1.
compare_versions() {
  local -a a b
  local i
  IFS=. read -r -a a <<<"$1"
  IFS=. read -r -a b <<<"$2"
  for i in 0 1 2; do
    if ((a[i] < b[i])); then echo -1; return; fi
    if ((a[i] > b[i])); then echo 1; return; fi
  done
  echo 0
}

# latest_version - highest X.Y.Z among the lines on stdin; prints nothing when there is none.
latest_version() {
  local line best=""
  while IFS= read -r line || [ -n "$line" ]; do
    line="${line%$'\r'}"
    is_version "$line" || continue
    if [ -z "$best" ] || [ "$(compare_versions "$line" "$best")" = 1 ]; then best="$line"; fi
  done
  echo "$best"
}

# branch_kind <branch> / branch_version <branch> - "release" or "hotfix", and its X.Y.Z.
# Both print nothing for any other branch.
branch_version() {
  case "$1" in
    release/* | hotfix/*) if is_version "${1#*/}"; then echo "${1#*/}"; fi ;;
  esac
}
branch_kind() {
  if [ -n "$(branch_version "$1")" ]; then echo "${1%%/*}"; fi
}

# bump_problems <next> <kind> <last released, or ""> <current versionName> - one problem per line.
# Before the first release there is no tag to compare with, so the current versionName may be released.
bump_problems() {
  local next="$1" kind="$2" last="$3" current="$4"
  if [ -n "$last" ]; then
    if [ "$(compare_versions "$next" "$last")" != 1 ]; then echo "$next must be higher than $last."; fi
  elif [ "$(compare_versions "$next" "$current")" = -1 ]; then
    echo "$next is lower than the current versionName $current."
  fi
  if [ "$kind" = release ] && [ "${next##*.}" != 0 ]; then
    echo "A release bumps major or minor, so it ends in .0 (got $next)."
  fi
  if [ "$kind" = hotfix ]; then
    if [ -z "$last" ]; then
      echo "There is no release to hotfix yet."
    elif [ "${next%.*}" != "${last%.*}" ] || [ "${next##*.}" = 0 ]; then
      echo "A hotfix only bumps the patch of $last."
    fi
  fi
}

# version_name / version_code - read from build.gradle.kts content on stdin.
version_name() { tr -d '\r' | sed -n 's/^ *versionName = "\(.*\)"$/\1/p'; }
version_code() { tr -d '\r' | sed -n 's/^ *versionCode = \([0-9]*\)$/\1/p'; }

# release_title <version> - title the release PR must have.
release_title() { echo "chore(release): $1"; }

# note_line <merge subject> <first line of the merge body> - prints "<section>|<bullet>" for a merged
# change. GitHub's "Merge pull request #n from ..." keeps the PR title in the body. Prints nothing for
# release plumbing and for branch syncs ("Merge branch ...").
note_line() {
  local subject="$1" title="$1" pr="" type scope text section
  local pr_pattern='^Merge pull request #([0-9]+) from '
  local title_pattern='^([a-z]+)(\(([^)]*)\))?!?: (.+)$'
  if [[ "$subject" =~ $pr_pattern ]]; then
    pr="${BASH_REMATCH[1]}"
    title="${2:-$subject}"
  elif [[ "$subject" == "Merge "* ]]; then
    return 0
  fi
  if [[ "$title" == "chore(release)"* ]]; then return 0; fi

  if [[ "$title" =~ $title_pattern ]]; then
    type="${BASH_REMATCH[1]}" scope="${BASH_REMATCH[3]}" text="${BASH_REMATCH[4]}"
    case "$type" in
      feat) section="Features" ;;
      fix | perf) section="Fixes" ;;
      chore | docs | refactor | test | build | ci | style | revert) section="Chores and docs" ;;
      *) section="Other" ;;
    esac
    if [ -n "$scope" ]; then text="$scope: $text"; fi
  else
    section="Other" text="$title"
  fi
  if [ -n "$pr" ]; then text="$text - PR #$pr"; fi
  echo "$section|$text"
}

# build_notes <version> <date> - drafts the release document from note_line output on stdin.
build_notes() {
  local entries section items
  entries="$(cat)"
  printf '# %s\n\nReleased: %s\n\n## Summary\n\nTODO: two or three lines on what this release brings.\n' "$1" "$2"
  for section in "Features" "Fixes" "Chores and docs" "Other"; do
    items="$(sed -n "s/^$section|/- /p" <<<"$entries")"
    if [ -n "$items" ]; then printf '\n## %s\n\n%s\n' "$section" "$items"; fi
  done
  printf '\n## Firestore rules and data\n\nTODO: rules to deploy or data changes, or "None."\n'
  printf '\n## Manual steps\n\nTODO: anything to do by hand, or "None."\n'
}

# add_index_row <index file> <version> <date> - prints the index with the release on top of its table.
add_index_row() {
  tr -d '\r' <"$1" | awk -v row="| [$2]($2.md) | $3 | TODO: one-line summary |" '
    /^_No releases yet\._$/ { skip = 1; next }
    skip && /^$/ { skip = 0; next }
    { skip = 0; print }
    !done && /^\| *-+ *\|/ { print row; done = 1 }
    END { if (!done) exit 1 }'
}

# index_row <index file> <version> - the release's row; prints nothing when it isn't listed.
index_row() { tr -d '\r' <"$1" | grep -F "| [$2]($2.md) |" || true; }
