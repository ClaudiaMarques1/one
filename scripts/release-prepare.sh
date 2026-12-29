#!/usr/bin/env bash
# Prepares the release or hotfix branch you are on (docs/releases/README.md): bumps versionName and
# versionCode, drafts docs/releases/X.Y.Z.md from the PRs merged since the last release and lists it in
# the index, as two local commits. The version comes from the branch name. Never pushes.
#
# Usage: git switch develop && git pull && git switch -c release/X.Y.Z && scripts/release-prepare.sh
#        git fetch origin && git switch --no-track -c hotfix/X.Y.Z origin/master && scripts/release-prepare.sh
set -euo pipefail

cd "$(dirname "$0")/.."
. scripts/lib/release.sh

fail() {
  echo "release-prepare: $*" >&2
  exit 1
}

# Everything is checked before the first change.
branch="$(git branch --show-current)"
version="$(branch_version "$branch")"
kind="$(branch_kind "$branch")"
if [ -z "$version" ]; then
  fail "you are on '$branch'. Cut the branch first: git switch develop && git pull && git switch -c release/X.Y.Z"
fi
if [ "$kind" = hotfix ]; then base=master; else base=develop; fi
if [ -n "$(git status --porcelain)" ]; then fail "the working tree has uncommitted changes."; fi

# Tags are read from origin, not the local clone, where a deleted tag can linger.
git fetch --quiet origin develop master
if [ "$(git rev-parse HEAD)" != "$(git rev-parse "origin/$base")" ]; then
  fail "$branch is not level with origin/$base. Cut it again from an up-to-date $base."
fi
tags="$(git ls-remote --tags --refs origin | sed 's|.*refs/tags/||')"
for tag in "$version" "v$version"; do
  if grep -qxF "$tag" <<<"$tags"; then fail "tag $tag already exists on origin."; fi
done

last="$(latest_version <<<"$tags")"
current="$(version_name <"$GRADLE_FILE")"
master_code="$(git show "origin/master:$GRADLE_FILE" | version_code)"
is_version "$current" || fail "no valid versionName in $GRADLE_FILE."
[ -n "$master_code" ] || fail "no versionCode in $GRADLE_FILE on origin/master."
problems="$(bump_problems "$version" "$kind" "$last" "$current")"
if [ -n "$problems" ]; then fail "$problems"; fi
notes="$RELEASES_DIR/$version.md"
if [ -e "$notes" ]; then fail "$notes already exists."; fi

range=HEAD
if [ -n "$last" ]; then
  git fetch --quiet origin "refs/tags/$last:refs/tags/$last"
  range="refs/tags/$last..HEAD"
fi

# Draft notes, one line per change on the base branch, newest first: merged PRs, and squashed ones as the single
# commit they became. Built before anything is written, so a failure here leaves the branch as it was.
today="$(date +%Y-%m-%d)"
entries="$(
  git log -z --first-parent --format='%s%n%b' "$range" |
    while IFS= read -r -d '' message || [ -n "$message" ]; do
      { IFS= read -r subject; IFS= read -r body || true; } <<<"$message"
      note_line "$subject" "$body"
    done
)"
draft="$(build_notes "$version" "$today" <<<"$entries")"
index="$(add_index_row "$RELEASES_INDEX" "$version" "$today")" || fail "$RELEASES_INDEX has no release table."

# 1. Version bump.
code=$((master_code + 1))
sed -i -e "s/versionName = \"[^\"]*\"/versionName = \"$version\"/" \
  -e "s/versionCode = [0-9][0-9]*/versionCode = $code/" "$GRADLE_FILE"
git add "$GRADLE_FILE"
git commit --quiet -m "chore(release): bump version to $version"

# 2. Notes and index.
printf '%s\n' "$draft" >"$notes"
printf '%s\n' "$index" >"$RELEASES_INDEX"
git add "$notes" "$RELEASES_INDEX"
git commit --quiet -m "docs(release): $version release notes"

echo "Prepared $branch: versionName $version, versionCode $code, $(grep -c . <<<"$entries" || true) changes in $notes.

Next:
  1. Replace every TODO in $notes and $RELEASES_INDEX, then commit as
     docs(release): $version summary
  2. git push -u origin $branch
  3. gh pr create --base master --title \"$(release_title "$version")\" --body-file $notes
  4. After the merge (merge commit), tag master:
     git fetch origin && git tag -a $version -m \"$version\" origin/master && git push origin $version"
