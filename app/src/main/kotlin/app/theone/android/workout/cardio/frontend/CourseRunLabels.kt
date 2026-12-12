package app.theone.android.workout.cardio.frontend

import app.theone.android.workout.cardio.backend.CardioActivity
import app.theone.android.workout.cardio.backend.CourseRun
import app.theone.android.workout.cardio.backend.Intensity
import app.theone.android.workout.cardio.backend.formatClock
import app.theone.android.workout.cardio.backend.formatSteps
import app.theone.android.workout.cardio.backend.metricValue
import java.util.Locale
import kotlin.math.roundToInt

// Display text for the course in progress (5e) and its End dialog.

internal fun twoDecimals(value: Double): String = String.format(Locale.US, "%.2f", value)

/** `20:40 left`, `3.21 km left` while a 5K / 10K main part is being covered, or `4,210 steps left` on a step course. */
internal fun leftLabel(run: CourseRun): String =
    run.kmLeft?.let { "${twoDecimals(it)} km left" }
        ?: run.stepsLeft?.let { "${formatSteps(it)} steps left" }
        ?: "${formatClock(run.secondsLeft)} left"

/** Short target for the Next line: `8.0 km/h`, `7:00 /km`, `85 rpm`, `Level 5`. */
internal fun CardioActivity.shortTarget(intensity: Intensity, kmh: Double): String {
    val value = metricValue(intensity, kmh)
    return if (metricUnit.isEmpty()) "$metricLabel $value" else "$value $metricUnit"
}

/** `Next · Easy 1:00 · 8.0 km/h`, or `Last step`. */
internal fun nextLabel(run: CourseRun): String {
    val next = run.nextStep ?: return "Last step"
    val name = if (run.stepIndex + 1 == run.segments.lastIndex) "Cool-down" else next.intensity.label
    return "Next · $name ${formatClock(next.seconds)} · ${run.activity.shortTarget(next.intensity, run.speed(next.intensity))}"
}

/** End dialog summary: `Interval 1-1 · Treadmill · 12:34 · 1.82 km` (no km for Jumping; steps on a step course). */
internal fun endSummary(run: CourseRun): String =
    listOfNotNull(
        run.course.name,
        run.activity.label,
        formatClock(run.elapsedSeconds),
        "${twoDecimals(run.distanceKm)} km".takeIf { run.activity.hasDistance },
        "${formatSteps(run.steps.roundToInt())} steps".takeIf { run.course.steps != null }
    ).joinToString(" · ")
