# Which E2E sections a change needs. A section is a tag in e2e/flows/*.yaml. Sourced by scripts/e2e.sh.

E2E_SECTIONS="auth dashboard calendar workout meals diary"

# The sections for one repo-relative path, one per line; nothing = the smoke test covers it.
sections_for_path() {
  case "$1" in
    # A changed flow runs with its own section(s).
    e2e/flows/config.yaml) ;;
    e2e/flows/*.yaml)
      [ -f "$1" ] || return 0
      for section in $E2E_SECTIONS; do
        awk '/^---/ {exit} {print}' "$1" | tr -d '\r' | grep -qx "  - $section" && echo "$section"
      done
      ;;
    # Only app code counts from here: unit tests can't break a screen.
    app/src/main/kotlin/app/theone/android/*)
      case "${1#app/src/main/kotlin/app/theone/android/}" in
        auth/*) echo auth ;;
        # Units show in every section that has numbers.
        backend/database/settings/dto/Units.kt | ui/LocalUnits.kt) printf '%s\n' dashboard calendar workout meals diary ;;
        # Settings opens from Home's profile drawer.
        dashboard/* | settings/* | backend/database/dashboard/* | backend/database/settings/*) echo dashboard ;;
        # The planner's screens open from Calendar.
        calendar/* | workout/planner/* | backend/database/workout/*TrainingPlan*) echo calendar ;;
        workout/* | exercise/* | backend/database/workout/* | backend/database/exercise/*) echo workout ;;
        meals/* | backend/database/meals/*) echo meals ;;
        diary/* | backend/database/diary/*) echo diary ;;
      esac
      ;;
  esac
  return 0
}

# Every path changed on this branch: against develop, plus uncommitted and new files.
changed_paths() {
  {
    git diff --name-only origin/develop...HEAD
    git diff --name-only HEAD
    git ls-files --others --exclude-standard
  } 2>/dev/null | sort -u
}

changed_sections() {
  changed_paths | while IFS= read -r path; do sections_for_path "$path"; done | sort -u
}
