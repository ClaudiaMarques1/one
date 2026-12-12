package app.theone.android.workout.cardio.backend

import kotlin.math.roundToInt

/** `m:ss`, e.g. 65 -> `1:05`, 2400 -> `40:00`. */
fun formatClock(seconds: Int): String {
    val s = maxOf(0, seconds)
    return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}

/** List-row meta (5a): `30 min · steady`, `30 min · mostly easy`, `30 min · 10 × 1 min hard`, `5 km · about 42 min`. */
fun CardioCourse.meta(activity: CardioActivity, lengthMinutes: Int): String {
    val plan = plan(activity, lengthMinutes)
    return when {
        distanceKm != null -> "$distanceKm km · about ${(plan.totalSeconds / 60.0).roundToInt()} min"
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

fun CardioCourse.steps(activity: CardioActivity, plan: CoursePlan): List<CourseStep> {
    val warm = CourseStep("Warm-up", activity.target(Intensity.WARM), formatClock(WARM_UP_SECONDS), Intensity.WARM)
    val cool = CourseStep("Cool-down", activity.target(Intensity.WARM), formatClock(COOL_DOWN_SECONDS), Intensity.WARM)
    val cycle = cycle
    val main = if (cycle != null) {
        CourseStep(
            title = "Repeat ${plan.reps}×",
            target = "",
            time = formatClock(plan.mainSeconds),
            intensity = Intensity.HARD,
            parts = cycle.map {
                CourseStep(it.intensity.label, activity.target(it.intensity), formatClock(it.seconds), it.intensity)
            }
        )
    } else {
        CourseStep(
            title = distanceKm?.let { "$it km at ${steady.label.lowercase()} effort" } ?: steady.label,
            target = activity.target(steady),
            time = formatClock(plan.mainSeconds),
            intensity = steady
        )
    }
    return listOf(warm, main, cool)
}
