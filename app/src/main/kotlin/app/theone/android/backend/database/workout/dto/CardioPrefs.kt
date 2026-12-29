package app.theone.android.backend.database.workout.dto

/** Road photo behind a course in progress (5e). */
enum class Scene(val label: String) { COAST("Coast"), FOREST("Forest"), DESERT("Desert") }

/** The Cardio tab's last choices, kept on the device (handover "Persistence"). */
data class CardioPrefs(
    val activity: CardioActivity = CardioActivity.TREADMILL,
    val lengthMinutes: Int = DEFAULT_LENGTH_MINUTES,
    val scene: Scene = Scene.COAST,
    /** The Steps course's goal (#108), 5,000 - 25,000. */
    val stepGoal: Int = DEFAULT_STEP_GOAL
)

const val DEFAULT_LENGTH_MINUTES = 30
const val MIN_STEP_GOAL = 5_000
const val MAX_STEP_GOAL = 25_000
const val DEFAULT_STEP_GOAL = 10_000

fun isValidStepGoal(steps: Int): Boolean = steps in MIN_STEP_GOAL..MAX_STEP_GOAL
