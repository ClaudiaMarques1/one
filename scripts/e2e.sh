#!/usr/bin/env bash
# E2E (#80): runs the Maestro flows in e2e/flows against the Firebase emulators (Auth + Firestore).
# Installs the debug build and runs the flows. If no emulators are running it starts empty ones and stops
# them afterwards; if they're already up (e.g. `--studio` for Maestro Studio) it reuses them - every run
# signs up its own new user, so runs never share data. The app only talks to the emulators when Maestro
# launches it with e2e=true.
#
# Needs: a booted device/emulator, the Firebase CLI (npm install -g firebase-tools) and the Maestro CLI
# (zip from github.com/mobile-dev-inc/maestro/releases, found on PATH or ~/maestro/bin).
#
# Usage: scripts/e2e.sh --smoke                  the quick check, once per ticket: sign up and two real saves
#        scripts/e2e.sh --changed                smoke + the sections this branch changed (scripts/lib/e2e-sections.sh)
#        scripts/e2e.sh --changed --plan         only print what --changed would run (no device needed)
#        scripts/e2e.sh --section meals,diary    those sections: auth, dashboard, calendar, workout, meals, diary
#        scripts/e2e.sh                          all flows, in e2e/flows/config.yaml order
#        scripts/e2e.sh --include-tags unhappy   only flows with that tag (any `maestro test` option works)
#        scripts/e2e.sh --restore --smoke        sign back in with the device's Google account afterwards
#        E2E_DEVICE=emulator-5556 scripts/e2e.sh which device, when more than one is attached
#        Each run writes build/e2e/report.html (pass/fail per flow).
#        scripts/e2e.sh --studio                 install + start the emulators and keep them running
#                                                until Ctrl+C - the backend for Maestro Studio
set -euo pipefail

cd "$(dirname "$0")/.."
. scripts/lib/e2e-sections.sh

STUDIO=""
RESTORE=""
args=()
for arg in "$@"; do
  if [ "$arg" = "--restore" ]; then RESTORE=1; else args+=("$arg"); fi
done
set -- ${args[@]+"${args[@]}"}

case "${1:-}" in
  --studio)
    STUDIO=1
    shift
    ;;
  --smoke)
    shift
    set -- --include-tags smoke "$@"
    ;;
  --section)
    [ -n "${2:-}" ] || { echo "Which section? One or more of: $E2E_SECTIONS" >&2; exit 1; }
    for section in ${2//,/ }; do
      case " $E2E_SECTIONS " in
        *" $section "*) ;;
        *) echo "Unknown section '$section' - use: $E2E_SECTIONS" >&2; exit 1 ;;
      esac
    done
    tags="$2"
    shift 2
    set -- --include-tags "$tags" "$@"
    ;;
  --changed)
    shift
    tags="$(printf 'smoke\n%s' "$(changed_sections)" | paste -sd, -)"
    echo "Changed on this branch -> ${tags%,}"
    if [ "${1:-}" = "--plan" ]; then exit 0; fi
    set -- --include-tags "${tags%,}" "$@"
    ;;
esac

. scripts/lib/android-sdk.sh

# Java for the Firebase emulators and Maestro: Android Studio's bundled JDK when none is set.
if [ -z "${JAVA_HOME:-}" ] && [ -d "/c/Program Files/Android/Android Studio/jbr" ]; then
  export JAVA_HOME="/c/Program Files/Android/Android Studio/jbr"
fi
[ -n "${JAVA_HOME:-}" ] && export PATH="$JAVA_HOME/bin:$PATH"
# Maestro calls adb itself; npm's global folder holds the Firebase CLI on Windows.
export PATH="$(dirname "$adb"):$PATH:$HOME/maestro/bin:${APPDATA:-$HOME/AppData/Roaming}/npm"

command -v firebase >/dev/null || { echo "Firebase CLI not found - npm install -g firebase-tools" >&2; exit 1; }
[ -n "$STUDIO" ] || command -v maestro >/dev/null || { echo "Maestro CLI not found - unzip maestro.zip to ~/maestro" >&2; exit 1; }

# One device: adb, Gradle (installDebug) and Maestro all go to E2E_DEVICE, or the only one attached.
devices="$("$adb" devices | awk 'NR > 1 && $2 == "device" {print $1}')"
[ -n "$devices" ] || { echo "No device attached - run scripts/emulator.sh first" >&2; exit 1; }
if [ -n "${E2E_DEVICE:-}" ]; then
  echo "$devices" | grep -qx "$E2E_DEVICE" || { echo "E2E_DEVICE=$E2E_DEVICE isn't attached:"$'\n'"$devices" >&2; exit 1; }
elif [ "$(echo "$devices" | wc -l)" -gt 1 ]; then
  echo "More than one device attached - pick one, e.g. E2E_DEVICE=$(echo "$devices" | tail -1) scripts/e2e.sh:"$'\n'"$devices" >&2
  exit 1
else
  E2E_DEVICE="$devices"
fi
export ANDROID_SERIAL="$E2E_DEVICE"

PROJECT=demo-one # "demo-" project ids never reach a real Firebase project
LOG="$(mktemp)"
EMU_PID=""

# Stops the emulators this script started (node + java); taskkill /T on Windows, a process group elsewhere.
stop_emulators() {
  [ -n "$EMU_PID" ] || return 0
  if [ -r "/proc/$EMU_PID/winpid" ]; then
    taskkill //F //T //PID "$(cat "/proc/$EMU_PID/winpid")" >/dev/null 2>&1 || true
  else
    kill -- "-$EMU_PID" 2>/dev/null || kill "$EMU_PID" 2>/dev/null || true
  fi
}

# Maestro waits for the screen to settle after every step, so animations are off while the flows run.
ANIMATIONS="window_animation_scale transition_animation_scale animator_duration_scale"
animation_values=()
animations_off() {
  local key
  for key in $ANIMATIONS; do
    animation_values+=("$("$adb" shell settings get global "$key" | tr -d '\r')")
  done
  for key in $ANIMATIONS; do "$adb" shell settings put global "$key" 0; done
}
animations_back() {
  local key i=0
  [ ${#animation_values[@]} -gt 0 ] || return 0
  for key in $ANIMATIONS; do
    if [ "${animation_values[$i]}" = "null" ]; then
      "$adb" shell settings delete global "$key" >/dev/null || true
    else
      "$adb" shell settings put global "$key" "${animation_values[$i]}" || true
    fi
    i=$((i + 1))
  done
}
clean_up() {
  animations_back
  stop_emulators
}
trap clean_up EXIT

echo "Installing the debug build on $E2E_DEVICE..."
./gradlew installDebug -q

if (exec 3<>/dev/tcp/127.0.0.1/8080) 2>/dev/null; then
  [ -z "$STUDIO" ] || { echo "Firebase emulators are already running (port 8080) - nothing to start." >&2; exit 0; }
  echo "Reusing the Firebase emulators already running on 127.0.0.1:8080 / :9099."
else
  echo "Starting the Firebase emulators (empty)..."
  set -m
  firebase emulators:start --only auth,firestore --project "$PROJECT" >"$LOG" 2>&1 &
  EMU_PID=$!
  set +m
  for _ in $(seq 1 60); do
    grep -q "All emulators ready" "$LOG" && break
    kill -0 "$EMU_PID" 2>/dev/null || { cat "$LOG" >&2; echo "The emulators failed to start." >&2; exit 1; }
    sleep 2
  done
  grep -q "All emulators ready" "$LOG" || { cat "$LOG" >&2; echo "The emulators didn't get ready in 2 minutes." >&2; exit 1; }
fi

if [ -n "$STUDIO" ]; then
  echo "Emulators ready on 127.0.0.1:9099 (Auth) and :8080 (Firestore). Open Maestro Studio on e2e/flows."
  echo "Press Ctrl+C to stop them."
  wait "$EMU_PID" || true
  exit 0
fi

animations_off
echo "Running the flows on $E2E_DEVICE..."
# A pass/fail page per run (build/ is gitignored). Failure screenshots stay in ~/.maestro/tests/<run>/.
REPORT=build/e2e/report.html
mkdir -p build/e2e
report=(--format HTML --output "$REPORT")
status=0
if [ $# -gt 0 ] && [ "${1#-}" = "$1" ]; then
  maestro --device "$E2E_DEVICE" test "${report[@]}" "$@" || status=$?
else
  maestro --device "$E2E_DEVICE" test "${report[@]}" "$@" e2e/flows || status=$?
fi
echo "Report: $REPORT"

# CI (#92): a throwaway emulator, no Google account to go back to.
if [ -n "${CI:-}" ]; then exit "$status"; fi

# The flows end signed in as an emulator-only @one.test user, which can't save anything once the app is back
# on the real project. --restore signs back in with the device's Google account.
if [ -z "$RESTORE" ]; then
  echo "The app is still in test mode, signed in as a test user. Before testing by hand: swipe it away from recent apps and open it from its icon, then sign out and Continue with Google (or run with --restore)."
  exit "$status"
fi
echo "Signing back in with the device's Google account (real Firebase)..."
if ! maestro --device "$E2E_DEVICE" test e2e/restore-real-account.yaml >/dev/null 2>&1; then
  echo "Couldn't sign back in automatically - open the app and use Continue with Google." >&2
fi
exit "$status"
