package app.theone.android.frontend.workout.cardio

import app.theone.android.backend.database.settings.dto.DistanceUnit
import app.theone.android.backend.database.workout.dto.CardioActivity
import app.theone.android.backend.database.workout.dto.Intensity
import app.theone.android.backend.workout.cardio.CourseRun
import app.theone.android.backend.workout.cardio.formatClock
import app.theone.android.backend.workout.cardio.formatSteps
import app.theone.android.backend.workout.cardio.metricValue
import java.util.Locale
import kotlin.math.roundToInt

// Display text for the course in progress (5e) and its End dialog.

internal fun twoDecimals(value: Double): String = String.format(Locale.US, "%.2f", value)

/** `20:40 left`, `3.21 km left` while a 5K / 10K main part is being covered, or `4,210 steps left` on a step course. */
internal fun leftLabel(run: CourseRun, distance: DistanceUnit = DistanceUnit.KM): String =
    run.kmLeft?.let { "${twoDecimals(distance.fromKm(it))} ${distance.label} left" }
        ?: run.stepsLeft?.let { "${formatSteps(it)} steps left" }
        ?: "${formatClock(run.secondsLeft)} left"

/** Short target for the Next line: `8.0 km/h`, `7:00 /km`, `85 rpm`, `Level 5`. */
internal fun CardioActivity.shortTarget(intensity: Intensity, kmh: Double, distance: DistanceUnit = DistanceUnit.KM): String {
    val value = metricValue(intensity, kmh, distance)
    return if (metricUnit.isEmpty()) "$metricLabel $value" else "$value ${metricUnit(distance)}"
}

/** `Next · Easy 1:00 · 8.0 km/h`, or `Last step`. */
internal fun nextLabel(run: CourseRun, distance: DistanceUnit = DistanceUnit.KM): String {
    val next = run.nextStep ?: return "Last step"
    val name = if (run.stepIndex + 1 == run.segments.lastIndex) "Cool-down" else next.intensity.label
    val target = run.activity.shortTarget(next.intensity, run.speed(next.intensity), distance)
    return "Next · $name ${formatClock(next.seconds)} · $target"
}

/** End dialog summary: `Interval 1-1 · Treadmill · 12:34 · 1.82 km` (no km for Jumping; steps on a step course). */
internal fun endSummary(run: CourseRun, distance: DistanceUnit = DistanceUnit.KM): String =
    listOfNotNull(
        run.course.name,
        run.activity.label,
        formatClock(run.elapsedSeconds),
        "${twoDecimals(distance.fromKm(run.distanceKm))} ${distance.label}".takeIf { run.activity.hasDistance },
        "${formatSteps(run.steps.roundToInt())} steps".takeIf { run.course.steps != null }
    ).joinToString(" · ")
