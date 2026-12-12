package app.theone.android.workout.cardio.backend

/** Effort of one course step; [level] drives the profile bar height and colour (1, 2, 3, 5). */
enum class Intensity(val level: Int, val label: String) {
    WARM(1, "Warm-up"),
    EASY(2, "Easy"),
    MODERATE(3, "Moderate"),
    HARD(5, "Hard")
}

/** One timed block of a course. */
data class Segment(val seconds: Int, val intensity: Intensity)

/**
 * A bundled cardio course (#85). [cycle] repeats to fill the main part; null = one steady block at
 * [steady]. [distanceKm] makes it a distance course (5K / 10K) that ignores the chosen length.
 */
data class CardioCourse(
    val id: String,
    val name: String,
    val description: String,
    val cycle: List<Segment>? = null,
    val steady: Intensity = Intensity.MODERATE,
    val distanceKm: Int? = null
) {
    val isDistance: Boolean get() = distanceKm != null

    /** Fat Burner is mostly easy with short lifts - not counted as intervals. */
    val countsIntervals: Boolean get() = cycle?.any { it.intensity == Intensity.HARD } == true
}

const val WARM_UP_SECONDS = 300
const val COOL_DOWN_SECONDS = 300
const val MIN_LENGTH_MINUTES = 20
const val MAX_LENGTH_MINUTES = 60
const val LENGTH_STEP_MINUTES = 5
const val DEFAULT_LENGTH_MINUTES = 30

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

fun cardioCourse(id: String): CardioCourse? = CARDIO_COURSES.firstOrNull { it.id == id }
