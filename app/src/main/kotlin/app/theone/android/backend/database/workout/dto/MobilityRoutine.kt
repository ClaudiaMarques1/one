package app.theone.android.backend.database.workout.dto

// A Mobility routine (#111, handover design_handoff_workout_mobility). Bundled with the app in assets/mobility.json,
// never stored per user. The content is sample content, to be reviewed by a qualified instructor before release.

enum class MobilityCategory(val label: String) { YOGA("Yoga"), PILATES("Pilates"), STRETCHING("Stretching") }

/** Stretching only. */
enum class StretchGroup(val label: String) {
    AFTER_CARDIO("AFTER CARDIO"),
    AFTER_STRENGTH("AFTER STRENGTH"),
    ANYTIME("ANYTIME")
}

data class MobilityRoutine(
    val id: String = "",
    val category: MobilityCategory = MobilityCategory.YOGA,
    val group: StretchGroup? = null,
    val name: String = "",
    val minutes: Int = 0,
    val level: String = "",
    val description: String = "",
    val moves: List<MobilityMove> = emptyList()
)

/** [hold] is text to show, such as "30 s each side"; seconds come with the in-progress screen. */
data class MobilityMove(val name: String = "", val hold: String = "", val cue: String = "")
