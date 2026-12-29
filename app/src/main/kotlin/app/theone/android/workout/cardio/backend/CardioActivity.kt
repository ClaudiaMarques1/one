package app.theone.android.workout.cardio.backend

import app.theone.android.settings.backend.DistanceUnit

/**
 * A cardio activity and its placeholder targets (handover "Targets per activity"). [targets] is the
 * text shown on steps, [metricLabel]/[metricUnit]/[metricValues] the first column of the 5e metric
 * bar, [speedKmh] the estimated speed used for distance - for an activity without distance
 * ([hasDistance] false: Jumping) it's the target rate in [metricUnit] instead. [courseIds] limits the
 * courses on offer (null = all seven); [met] drives the kcal estimate. All of it should later come
 * from the user's profile or recent sessions.
 */
enum class CardioActivity(
    val label: String,
    val targets: Map<Intensity, String>,
    val metricLabel: String,
    val metricUnit: String,
    val metricValues: Map<Intensity, String>,
    val speedKmh: Map<Intensity, Double>,
    val hasDistance: Boolean = true,
    // Offers the step courses (#108) - walking and running movements.
    val hasSteps: Boolean = false,
    val courseIds: Set<String>? = null,
    val met: Map<Intensity, Double> = DEFAULT_MET
) {
    RUNNING(
        label = "Running",
        targets = byIntensity("Brisk walk", "Easy · 7:00 /km", "Steady · 6:00 /km", "Fast · 4:45 /km"),
        metricLabel = "Pace",
        metricUnit = "/km",
        metricValues = byIntensity("9:30", "7:00", "6:00", "4:45"),
        speedKmh = byIntensity(paceKmh(570, 1000), paceKmh(420, 1000), paceKmh(360, 1000), paceKmh(285, 1000)),
        hasSteps = true
    ),

    // Added by the user (2026-12-11), not in the handover: outdoor walking, all seven courses.
    WALKING(
        label = "Walking",
        targets = byIntensity("Easy stroll · 13:20 /km", "Steady · 12:00 /km", "Brisk · 10:00 /km", "Power walk · 8:35 /km"),
        metricLabel = "Pace",
        metricUnit = "/km",
        metricValues = byIntensity("13:20", "12:00", "10:00", "8:35"),
        speedKmh = byIntensity(paceKmh(800, 1000), paceKmh(720, 1000), paceKmh(600, 1000), paceKmh(515, 1000)),
        hasSteps = true,
        met = byIntensity(2.8, 3.5, 4.3, 5.0)
    ),
    TREADMILL(
        label = "Treadmill",
        targets = byIntensity("5.5 km/h · 1%", "8.0 km/h · 1%", "9.5 km/h · 1%", "13.0 km/h · 1%"),
        metricLabel = "Speed",
        metricUnit = "km/h",
        metricValues = byIntensity("5.5", "8.0", "9.5", "13.0"),
        speedKmh = byIntensity(5.5, 8.0, 9.5, 13.0),
        hasSteps = true
    ),
    CYCLING(
        label = "Cycling",
        targets = byIntensity("Level 4 · 80 rpm", "Level 6 · 85 rpm", "Level 9 · 90 rpm", "Level 14 · 95 rpm"),
        metricLabel = "Cadence",
        metricUnit = "rpm",
        metricValues = byIntensity("80", "85", "90", "95"),
        speedKmh = byIntensity(18.0, 22.0, 26.0, 32.0)
    ),
    CROSS_TRAINER(
        label = "Cross trainer",
        targets = byIntensity("Level 3", "Level 5", "Level 8", "Level 12"),
        metricLabel = "Level",
        metricUnit = "",
        metricValues = byIntensity("3", "5", "8", "12"),
        speedKmh = byIntensity(6.0, 8.0, 10.0, 12.0),
        hasSteps = true
    ),
    ROWING(
        label = "Rowing",
        targets = byIntensity("2:45 /500m · 20 spm", "2:25 /500m · 22 spm", "2:10 /500m · 24 spm", "1:55 /500m · 28 spm"),
        metricLabel = "Split",
        metricUnit = "/500m",
        metricValues = byIntensity("2:45", "2:25", "2:10", "1:55"),
        speedKmh = byIntensity(paceKmh(165, 500), paceKmh(145, 500), paceKmh(130, 500), paceKmh(115, 500))
    ),

    // Added by the user (2026-12-11): skipping rope. No distance, intervals only (user's choice).
    JUMPING(
        label = "Jumping",
        targets = byIntensity("Easy bounce · 80 /min", "Steady · 100 /min", "Brisk · 120 /min", "Fast · 140 /min"),
        metricLabel = "Jumps",
        metricUnit = "/min",
        metricValues = byIntensity("80", "100", "120", "140"),
        speedKmh = byIntensity(80.0, 100.0, 120.0, 140.0),
        hasDistance = false,
        courseIds = setOf("i11", "i12", "i14"),
        met = byIntensity(4.0, 8.8, 11.0, 12.3)
    );

    /** The step's target; pace and speed in [distance]'s unit (#83). Rowing's /500m split is the same everywhere. */
    fun target(intensity: Intensity, distance: DistanceUnit = DistanceUnit.KM): String {
        val text = targets.getValue(intensity)
        if (distance == DistanceUnit.KM) return text
        return when {
            text.endsWith("/km") -> "${text.substringBefore(" · ")} · ${paceOrSpeed(speed(intensity), distance)} ${distance.paceLabel}"
            "km/h" in text -> "${paceOrSpeed(speed(intensity), distance)} ${distance.speedLabel} · ${text.substringAfter(" · ")}"
            else -> text
        }
    }

    /** [metricUnit] in [distance]'s unit. */
    fun metricUnit(distance: DistanceUnit): String = when (metricUnit) {
        "/km" -> distance.paceLabel
        "km/h" -> distance.speedLabel
        else -> metricUnit
    }

    fun speed(intensity: Intensity): Double = speedKmh.getValue(intensity)

    fun met(intensity: Intensity): Double = met.getValue(intensity)

    /** The courses this activity offers, in list order. */
    val courses: List<CardioCourse> get() = CARDIO_COURSES.filter { courseIds == null || it.id in courseIds } +
        if (hasSteps) listOf(STEPS_COURSE) else emptyList()
}

/** No body weight in the app yet - placeholder until a profile has one. */
const val DEFAULT_BODY_WEIGHT_KG = 70.0

private fun <T> byIntensity(warm: T, easy: T, moderate: T, hard: T): Map<Intensity, T> = mapOf(
    Intensity.WARM to warm,
    Intensity.EASY to easy,
    Intensity.MODERATE to moderate,
    Intensity.HARD to hard
)

/** MET per intensity for the kcal estimate (kcal = MET x kg x hours) - running-type effort. */
private val DEFAULT_MET: Map<Intensity, Double> = byIntensity(3.5, 6.0, 8.5, 11.0)

/** km/h for [seconds] per [metres] - keeps pace-based targets exact (4:45 /km, 2:10 /500m). */
private fun paceKmh(seconds: Int, metres: Int): Double = metres * 3.6 / seconds
