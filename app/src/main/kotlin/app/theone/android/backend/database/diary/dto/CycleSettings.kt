package app.theone.android.backend.database.diary.dto

/** Settings > Diary, kept on the device. Off by default. */
data class CycleSettings(
    val enabled: Boolean = false,
    val cycleLength: Int = DEFAULT_CYCLE_LENGTH,
    // Not shown yet; a new period lasts this many days until "Period ended this day" shortens it.
    val periodLength: Int = DEFAULT_PERIOD_LENGTH
)

// No upper limit (user, 2026-12-12: "we cannot predict each person") - the handover's 21-40 range is dropped.
// A cycle is at least one day.
const val MIN_CYCLE_LENGTH = 1
const val DEFAULT_CYCLE_LENGTH = 28
const val DEFAULT_PERIOD_LENGTH = 5

/** The journal's Period choice (4b). Stored on the entry by [name]; "" = not logged. */
enum class PeriodFlow(val label: String, val drops: Int) {
    NONE("None", 0),
    SPOTTING("Spotting", 1),
    LIGHT("Light", 1),
    MEDIUM("Medium", 2),
    HEAVY("Heavy", 3);

    val isBleeding: Boolean get() = this != NONE

    companion object {
        fun fromStored(value: String?): PeriodFlow? = entries.firstOrNull { it.name == value }
    }
}
