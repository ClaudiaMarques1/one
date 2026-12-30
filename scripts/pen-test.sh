#!/usr/bin/env bash
# Pen test of the backend (#149): attacks firestore.rules and sign-in on the LOCAL Firebase emulators, as two made-up
# users and as nobody. The addresses are fixed on purpose, so it can't reach the real project. Removes what it creates.
#
# Usage: firebase emulators:start --only auth,firestore --project demo-one   (in another terminal)
#        scripts/pen-test.sh
# Exit code: 0 = every attack was refused, 1 = at least one got through, 2 = could not test.
set -euo pipefail

[ $# -eq 0 ] || { echo "No options: it only ever tests the local emulators." >&2; exit 2; }

AUTH="http://127.0.0.1:9099/identitytoolkit.googleapis.com/v1"
DB="http://127.0.0.1:8080/v1/projects/demo-one/databases/(default)/documents"
RUN="pen-$(date +%s)-$$"
PASSWORD="pen-test-123"
fails=0

stop() { echo "$1" >&2; exit 2; }

# Only the emulator answers its root page like this.
curl -s -m 5 http://127.0.0.1:9099/ | grep -q authEmulator && curl -s -m 5 -o /dev/null http://127.0.0.1:8080/ ||
  stop "The Firebase emulators aren't running. Nothing was tested. Start them with:
  firebase emulators:start --only auth,firestore --project demo-one"

# http METHOD TOKEN URL [JSON] -> the status code. TOKEN "" = signed out, "owner" = the emulator's admin.
http() {
  local args=(-s -m 20 -o /dev/null -w '%{http_code}' -X "$1" -H 'Content-Type: application/json')
  [ -z "$2" ] || args+=(-H "Authorization: Bearer $2")
  if [ $# -gt 3 ]; then printf '%s' "$4" | curl "${args[@]}" --data-binary @- "$3"; else curl "${args[@]}" "$3"; fi
}

auth_call() { curl -s -m 20 -H 'Content-Type: application/json' -d "$2" "$AUTH/accounts:$1?key=local"; }
json_field() { sed -n "s/.*\"$1\": *\"\([^\"]*\)\".*/\1/p" | head -1; }

A_TOKEN="" A_UID="" B_TOKEN=""
cleanup() {
  [ -z "$A_UID" ] || for path in "users/$A_UID/goals/$RUN" "users/$A_UID/goals/$RUN-b" "users/$A_UID/goals/$RUN-none" \
    "users/$A_UID/goals/$RUN-big" "users/$A_UID" "$RUN/doc"; do
    http DELETE owner "$DB/$path" >/dev/null || true
  done
  for token in $A_TOKEN $B_TOKEN; do auth_call delete "{\"idToken\":\"$token\"}" >/dev/null || true; done
}
trap cleanup EXIT

sign_up() { auth_call signUp "{\"email\":\"$RUN-$1@one.test\",\"password\":\"$PASSWORD\",\"returnSecureToken\":true}"; }
a="$(sign_up a)"
A_TOKEN="$(json_field idToken <<<"$a")"
A_UID="$(json_field localId <<<"$a")"
B_TOKEN="$(sign_up b | json_field idToken)"
[ -n "$A_TOKEN" ] && [ -n "$A_UID" ] && [ -n "$B_TOKEN" ] || stop "Could not create the two test users on the Auth emulator."

DOC='{"fields":{"name":{"stringValue":"private"}}}'
MINE="$DB/users/$A_UID/goals"

# expect NAME WANTED ACTUAL
expect() {
  if [ "$3" = "$2" ]; then
    if [ "$2" = 403 ]; then echo "refused  $1"; else echo "ok       $1"; fi
  else
    echo "FAIL     $1 (expected $2, got $3)"
    fails=$((fails + 1))
  fi
}

echo "Control: the owner can use their own data"
expect "owner writes own document" 200 "$(http PATCH "$A_TOKEN" "$MINE/$RUN" "$DOC")"
expect "owner reads own document" 200 "$(http GET "$A_TOKEN" "$MINE/$RUN")"
# Without these, a "refused" below could just mean nothing works.
[ "$fails" -eq 0 ] || stop "The control failed, so the attacks would prove nothing."

echo "Another signed-in user"
expect "reads the owner's document" 403 "$(http GET "$B_TOKEN" "$MINE/$RUN")"
expect "lists the owner's collection" 403 "$(http GET "$B_TOKEN" "$MINE")"
expect "overwrites the owner's document" 403 "$(http PATCH "$B_TOKEN" "$MINE/$RUN" "$DOC")"
expect "creates a document for the owner" 403 "$(http PATCH "$B_TOKEN" "$MINE/$RUN-b" "$DOC")"
expect "deletes the owner's document" 403 "$(http DELETE "$B_TOKEN" "$MINE/$RUN")"
expect "searches every user's goals" 403 "$(http POST "$B_TOKEN" "$DB:runQuery" \
  '{"structuredQuery":{"from":[{"collectionId":"goals","allDescendants":true}]}}')"

echo "Signed out"
expect "reads a user's document" 403 "$(http GET "" "$MINE/$RUN")"
expect "writes a user's document" 403 "$(http PATCH "" "$MINE/$RUN-none" "$DOC")"

echo "Outside users/{uid}/<collection>"
expect "writes a top-level collection" 403 "$(http PATCH "$A_TOKEN" "$DB/$RUN/doc" "$DOC")"
expect "writes the users/{uid} document itself" 403 "$(http PATCH "$A_TOKEN" "$DB/users/$A_UID" "$DOC")"

echo "For information, not a failure"
big="$(head -c 200000 /dev/zero | tr '\0' x)"
code="$(http PATCH "$A_TOKEN" "$MINE/$RUN-big" "{\"fields\":{\"name\":{\"stringValue\":\"$big\"},\"unknown\":{\"integerValue\":\"-1\"}}}")"
echo "info     owner writes 200 kB of text and an unknown field to own data: $code (200 = the rules don't check contents)"

echo
if [ "$fails" -eq 0 ]; then echo "Every attack was refused."; else echo "$fails attack(s) got through."; exit 1; fi
