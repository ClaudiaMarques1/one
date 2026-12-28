package app.theone.android.workout.cardio.backend

import app.theone.android.settings.backend.DistanceUnit

/**
 * A finished cardio course saved with "Save to Calendar" (#85). [activity] is a [CardioActivity]
 * name; distance and kcal are estimates (see [CourseRun]); [avgHeartRate] stays null until a sensor
 * is connected.
 */
data class CardioSession(
    val id: String = "",
    /** ISO `yyyy-MM-dd`, like every other dated entry. */
    val date: String = "",
    val courseId: String = "",
    val courseName: String = "",
    val activity: String = "",
    val startedAt: Long = 0,
    val durationSeconds: Int = 0,
    val distanceKm: Double = 0.0,
    /** Estimated steps, saved for step courses (#108); 0 otherwise. */
    val steps: Int = 0,
    val kcal: Int = 0,
    val avgHeartRate: Int? = null,
    val createdAt: Long = System.currentTimeMillis()
)

/** The saved activity's label (`Treadmill`), or the raw name if it's unknown. */
val CardioSession.activityLabel: String
    get() = CardioActivity.entries.firstOrNull { it.name == activity }?.label ?: activity

/**
 * `Treadmill · 32 min · 4.21 km` (`Jumping · 25 min`: no distance; `· 10,050 steps` added for a step course)
 * - Calendar and Workout -> Recent.
 */
fun CardioSession.summary(distance: DistanceUnit = DistanceUnit.KM): String {
    val minutes = (durationSeconds + 30) / 60
    val km = String.format(java.util.Locale.US, "%.2f", distance.fromKm(distanceKm))
    val hasDistance = CardioActivity.entries.firstOrNull { it.name == activity }?.hasDistance ?: true
    val base = if (hasDistance) "$activityLabel · $minutes min · $km ${distance.label}" else "$activityLabel · $minutes min"
    return if (steps > 0) "$base · ${formatSteps(steps)} steps" else base
}
