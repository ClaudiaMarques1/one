package app.theone.android.workout.cardio.backend

import app.theone.android.backend.database.settings.dto.DistanceUnit
import app.theone.android.backend.database.workout.dto.CardioActivity
import app.theone.android.backend.database.workout.dto.CardioSession
import app.theone.android.backend.database.workout.dto.Intensity
import app.theone.android.backend.database.workout.dto.activityLabel
import kotlin.math.roundToInt

/** `m:ss`, e.g. 65 -> `1:05`, 2400 -> `40:00`; `h:mm:ss` from an hour (step courses, #108): 5406 -> `1:30:06`. */
fun formatClock(seconds: Int): String {
    val s = maxOf(0, seconds)
    val secs = (s % 60).toString().padStart(2, '0')
    if (s < 3600) return "${s / 60}:$secs"
    return "${s / 3600}:${(s % 3600 / 60).toString().padStart(2, '0')}:$secs"
}

/**
 * List-row meta (5a): `30 min · steady`, `30 min · mostly easy`, `30 min · 10 × 1 min hard`, `5 km · about 42 min`,
 * `5k - 25k steps`.
 */
fun CardioCourse.meta(activity: CardioActivity, lengthMinutes: Int): String {
    val plan = plan(activity, lengthMinutes)
    return when {
        distanceKm != null -> "$distanceKm km · about ${(plan.totalSeconds / 60.0).roundToInt()} min"
        // The Steps course (#108): the goal is picked on its detail screen.
        steps != null -> "5k - 25k steps"
        !countsIntervals && cycle != null -> "$lengthMinutes min · mostly easy"
        cycle != null -> "$lengthMinutes min · ${plan.reps} × 1 min hard"
        else -> "$lengthMinutes min · steady"
    }
}

/** The three detail stat tiles (5b). */
data class CourseStats(val duration: String, val intervals: String, val hardTime: String)

fun CardioCourse.stats(plan: CoursePlan): CourseStats = CourseStats(
    duration = formatClock(plan.totalSeconds),
    intervals = if (countsIntervals) plan.reps.toString() else "–",
    hardTime = if (plan.hardSeconds > 0) formatClock(plan.hardSeconds) else "–"
)

/** One row of the detail's Steps card. [parts] is the indented cycle sub-list of a `Repeat N×` row. */
data class CourseStep(
    val title: String,
    val target: String,
    val time: String,
    val intensity: Intensity,
    val parts: List<CourseStep> = emptyList()
)

fun CardioCourse.steps(activity: CardioActivity, plan: CoursePlan, distance: DistanceUnit = DistanceUnit.KM): List<CourseStep> {
    val warm = CourseStep("Warm-up", activity.target(Intensity.WARM, distance), formatClock(WARM_UP_SECONDS), Intensity.WARM)
    val cool = CourseStep("Cool-down", activity.target(Intensity.WARM, distance), formatClock(COOL_DOWN_SECONDS), Intensity.WARM)
    val cycle = cycle
    val main = if (cycle != null) {
        CourseStep(
            title = "Repeat ${plan.reps}×",
            target = "",
            time = formatClock(plan.mainSeconds),
            intensity = Intensity.HARD,
            parts = cycle.map {
                CourseStep(it.intensity.label, activity.target(it.intensity, distance), formatClock(it.seconds), it.intensity)
            }
        )
    } else {
        CourseStep(
            title = when {
                distanceKm != null -> "$distanceKm km at ${steady.label.lowercase()} effort"
                steps != null -> "${steady.label} until ${formatSteps(steps)} steps"
                else -> steady.label
            },
            target = activity.target(steady, distance),
            time = formatClock(plan.mainSeconds),
            intensity = steady
        )
    }
    return listOf(warm, main, cool)
}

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
