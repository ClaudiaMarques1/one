package app.theone.android.backend.workout.cardio

import app.theone.android.backend.database.workout.dto.CardioActivity
import app.theone.android.backend.database.workout.dto.DEFAULT_STEP_GOAL
import app.theone.android.backend.database.workout.dto.Intensity
import app.theone.android.backend.database.workout.dto.MAX_STEP_GOAL
import app.theone.android.backend.database.workout.dto.MIN_STEP_GOAL

/** One timed block of a course. */
data class Segment(val seconds: Int, val intensity: Intensity)

/**
 * A bundled cardio course (#85). [cycle] repeats to fill the main part; null = one steady block at
 * [steady]. [distanceKm] makes it a distance course (5K / 10K) and [steps] a step course (#108); both
 * ignore the chosen length and run their main part until the goal is reached.
 */
data class CardioCourse(
    val id: String,
    val name: String,
    val description: String,
    val cycle: List<Segment>? = null,
    val steady: Intensity = Intensity.MODERATE,
    val distanceKm: Int? = null,
    val steps: Int? = null
) {
    /** A goal course (5K / 10K or a step count): no `+5 min`, and Skip in its main part cools down. */
    val hasGoal: Boolean get() = distanceKm != null || steps != null

    /** Fat Burner is mostly easy with short lifts - not counted as intervals. */
    val countsIntervals: Boolean get() = cycle?.any { it.intensity == Intensity.HARD } == true
}

const val WARM_UP_SECONDS = 300
const val COOL_DOWN_SECONDS = 300
const val MIN_LENGTH_MINUTES = 20
const val MAX_LENGTH_MINUTES = 60
const val LENGTH_STEP_MINUTES = 5

/** The same seven courses for every activity (handover 5a). */
val CARDIO_COURSES: List<CardioCourse> = listOf(
    CardioCourse(
        id = "fit",
        name = "Stay Fit",
        description = "Steady, moderate effort the whole way. Good for building a base."
    ),
    CardioCourse(
        id = "burn",
        name = "Fat Burner",
        description = "Long, easy effort with short lifts. You should be able to talk throughout.",
        cycle = listOf(Segment(180, Intensity.EASY), Segment(60, Intensity.MODERATE))
    ),
    CardioCourse(
        id = "i11",
        name = "Interval 1-1",
        description = "1 min hard, 1 min easy. Equal work and recovery.",
        cycle = listOf(Segment(60, Intensity.HARD), Segment(60, Intensity.EASY))
    ),
    CardioCourse(
        id = "i12",
        name = "Interval 1-2",
        description = "1 min hard, 2 min easy. More recovery between efforts.",
        cycle = listOf(Segment(60, Intensity.HARD), Segment(120, Intensity.EASY))
    ),
    CardioCourse(
        id = "i14",
        name = "Interval 1-4",
        description = "1 min hard, 4 min easy. Full recovery so every effort can be near all-out.",
        cycle = listOf(Segment(60, Intensity.HARD), Segment(240, Intensity.EASY))
    ),
    CardioCourse(
        id = "k5",
        name = "5K",
        description = "Cover 5 km at a steady, moderate effort, with a warm-up and cool-down either side.",
        distanceKm = 5
    ),
    CardioCourse(
        id = "k10",
        name = "10K",
        description = "Cover 10 km at a steady, moderate effort, with a warm-up and cool-down either side.",
        distanceKm = 10
    )
)

const val STEP_GOAL_STEP = 1_000

/**
 * The Steps course (#108), after 10K for the activities with steps ([CardioActivity.hasSteps]). The user picks
 * the goal (5,000 - 25,000) on its detail screen; [forGoal] fills it in. Like 5K / 10K: warm-up, moderate
 * until the steps are reached (warm-up and cool-down steps count), cool-down.
 */
val STEPS_COURSE = CardioCourse(
    id = "steps",
    name = "Steps",
    description = "Pick a goal between 5,000 and 25,000 steps and reach it at a steady, moderate effort. " +
        "Warm-up and cool-down steps count too.",
    steps = DEFAULT_STEP_GOAL
)

/** The goal +/- 1,000 for the − / + buttons, kept within 5,000 - 25,000. */
fun nextStepGoal(steps: Int): Int = (steps + STEP_GOAL_STEP).coerceIn(MIN_STEP_GOAL, MAX_STEP_GOAL)

fun previousStepGoal(steps: Int): Int = (steps - STEP_GOAL_STEP).coerceIn(MIN_STEP_GOAL, MAX_STEP_GOAL)

/** The Steps course with [goal] filled in (`10,000 steps`, as it's saved); any other course as it is. */
fun CardioCourse.forGoal(goal: Int): CardioCourse =
    if (steps == null) this else copy(steps = goal, name = "${formatSteps(goal)} steps")

fun cardioCourse(id: String): CardioCourse? = (CARDIO_COURSES + STEPS_COURSE).firstOrNull { it.id == id }

/** The courses this activity offers, in list order. */
val CardioActivity.courses: List<CardioCourse>
    get() = CARDIO_COURSES.filter { courseIds == null || it.id in courseIds } +
        if (hasSteps) listOf(STEPS_COURSE) else emptyList()
