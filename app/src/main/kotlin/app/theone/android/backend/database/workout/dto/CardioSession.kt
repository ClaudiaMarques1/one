package app.theone.android.backend.database.workout.dto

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
