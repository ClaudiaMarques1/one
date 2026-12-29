package app.theone.android.backend.workout.cardio

import app.theone.android.backend.database.workout.dto.CardioActivity
import app.theone.android.backend.database.workout.dto.Intensity
import kotlin.math.ceil
import kotlin.math.roundToInt

/** A course laid out as warm-up, main part and cool-down. [reps] = cycle repeats (0 when steady). */
data class CoursePlan(val segments: List<Segment>, val reps: Int) {
    val totalSeconds: Int get() = segments.sumOf { it.seconds }
    val hardSeconds: Int get() = segments.filter { it.intensity == Intensity.HARD }.sumOf { it.seconds }
    val mainSeconds: Int get() = totalSeconds - segments.first().seconds - segments.last().seconds
}

/**
 * Builds the plan (handover "Building a plan"): 5:00 warm-up + main + 5:00 cool-down. Timed courses get
 * (length - 10 min + [extraMinutes]) of main, filled with whole cycles (at least one). Distance courses
 * get distance / moderate speed for [activity], ignoring [lengthMinutes]; step courses (#108) get the steps left
 * after the warm-up and cool-down, at the moderate cadence.
 */
fun CardioCourse.plan(activity: CardioActivity, lengthMinutes: Int, extraMinutes: Int = 0): CoursePlan {
    val main = when {
        distanceKm != null -> distanceSeconds(distanceKm.toDouble(), activity.speed(steady))
        steps != null -> stepsMainSeconds(steps - warmAndCoolSteps(activity::speed), activity.speed(steady))
        else -> (lengthMinutes + extraMinutes) * 60 - WARM_UP_SECONDS - COOL_DOWN_SECONDS
    }
    val cycle = cycle
    val (mainSegments, reps) = if (cycle != null) {
        val reps = maxOf(1, main / cycle.sumOf { it.seconds })
        List(reps) { cycle }.flatten() to reps
    } else {
        listOf(Segment(main, steady)) to 0
    }
    val segments = listOf(Segment(WARM_UP_SECONDS, Intensity.WARM)) + mainSegments +
        Segment(COOL_DOWN_SECONDS, Intensity.WARM)
    return CoursePlan(segments, reps)
}

/** Seconds to cover [km] at [kmh], rounded to the nearest second. */
internal fun distanceSeconds(km: Double, kmh: Double): Int = (km / kmh * 3600).roundToInt()

/** Steps the 5:00 warm-up and 5:00 cool-down take at the warm-up speed. */
internal fun warmAndCoolSteps(speed: (Intensity) -> Double): Double =
    (WARM_UP_SECONDS + COOL_DOWN_SECONDS) * stepsPerSecond(speed(Intensity.WARM))

/** Seconds to take [steps] more steps at [kmh] (at least one). */
internal fun stepsMainSeconds(steps: Double, kmh: Double): Int {
    val rate = stepsPerSecond(kmh)
    return if (rate <= 0.0) 1 else maxOf(1, ceil(steps / rate - 1e-6).toInt())
}

/** Next / previous length for the 20-60 min stepper, clamped. */
fun nextLength(minutes: Int): Int = minOf(MAX_LENGTH_MINUTES, minutes + LENGTH_STEP_MINUTES)

fun previousLength(minutes: Int): Int = maxOf(MIN_LENGTH_MINUTES, minutes - LENGTH_STEP_MINUTES)
