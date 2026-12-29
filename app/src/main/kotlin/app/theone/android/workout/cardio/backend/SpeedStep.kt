package app.theone.android.workout.cardio.backend

import app.theone.android.backend.database.settings.dto.DistanceUnit
import app.theone.android.backend.database.workout.dto.CardioActivity
import app.theone.android.backend.database.workout.dto.Intensity
import java.util.Locale
import kotlin.math.roundToInt

/*
 * The − / + beside the 5e Target (user, 2026-12-11): each press moves the current step one notch in
 * the activity's own unit, and the run keeps the result as a km/h override, so distance and a 5K / 10K
 * finish follow it. Treadmill: 0.5 km/h. Running / walking: 5 s /km. Jumping: 10 jumps /min. Rowing: 5 s /500m. Cycling and cross
 * trainer: 1 level, scaled from the target level's estimated speed.
 */

private const val TREADMILL_STEP_KMH = 0.5
private const val PACE_STEP_SECONDS = 5
private const val JUMP_STEP_PER_MINUTE = 10
private const val MIN_KMH = 1.0
private const val MAX_KMH = 30.0
private const val MIN_JUMPS = 40.0
private const val MAX_JUMPS = 220.0

/** Target levels behind the Cycling / Cross trainer targets (handover table). */
private fun CardioActivity.baseLevel(intensity: Intensity): Int? = when (this) {
    CardioActivity.CYCLING -> mapOf(Intensity.WARM to 4, Intensity.EASY to 6, Intensity.MODERATE to 9, Intensity.HARD to 14)
    CardioActivity.CROSS_TRAINER -> mapOf(Intensity.WARM to 3, Intensity.EASY to 5, Intensity.MODERATE to 8, Intensity.HARD to 12)
    else -> null
}?.getValue(intensity)

/** km/h one notch faster ([faster]) or slower than [kmh] for a step at [intensity]. */
fun CardioActivity.stepSpeed(intensity: Intensity, kmh: Double, faster: Boolean, distance: DistanceUnit = DistanceUnit.KM): Double {
    val sign = if (faster) 1 else -1
    val next = when (this) {
        CardioActivity.TREADMILL -> kmh + sign * distance.toKm(TREADMILL_STEP_KMH)
        CardioActivity.RUNNING, CardioActivity.WALKING ->
            distance.toKm(3600.0 / (secondsPer(distance.fromKm(kmh), 1000) - sign * PACE_STEP_SECONDS))
        CardioActivity.JUMPING -> kmh + sign * JUMP_STEP_PER_MINUTE
        CardioActivity.ROWING -> 1800.0 / (secondsPer(kmh, 500) - sign * PACE_STEP_SECONDS)
        CardioActivity.CYCLING, CardioActivity.CROSS_TRAINER -> {
            val base = baseLevel(intensity)!!
            speed(intensity) * maxOf(1, level(intensity, kmh) + sign) / base
        }
    }
    return if (this == CardioActivity.JUMPING) next.coerceIn(MIN_JUMPS, MAX_JUMPS) else next.coerceIn(MIN_KMH, MAX_KMH)
}

/** Target text for a step at [kmh] - the handover's own text when it's the target speed. */
fun CardioActivity.targetText(intensity: Intensity, kmh: Double, distance: DistanceUnit = DistanceUnit.KM): String {
    if (isTarget(intensity, kmh)) return target(intensity, distance)
    return when (this) {
        CardioActivity.TREADMILL -> "${paceOrSpeed(kmh, distance)} ${distance.speedLabel} · 1%"
        CardioActivity.RUNNING, CardioActivity.WALKING -> "${paceOrSpeed(kmh, distance)} ${distance.paceLabel}"
        CardioActivity.JUMPING -> "${kmh.roundToInt()} /min"
        CardioActivity.ROWING -> "${formatClock(secondsPer(kmh, 500))} /500m"
        CardioActivity.CYCLING, CardioActivity.CROSS_TRAINER -> "Level ${level(intensity, kmh)}"
    }
}

/** The first 5e metric column's value at [kmh] (cycling's column is cadence, which speed doesn't move). */
fun CardioActivity.metricValue(intensity: Intensity, kmh: Double, distance: DistanceUnit = DistanceUnit.KM): String {
    if (isTarget(intensity, kmh) && distance == DistanceUnit.KM) return metricValues.getValue(intensity)
    return when (this) {
        CardioActivity.TREADMILL, CardioActivity.RUNNING, CardioActivity.WALKING -> paceOrSpeed(kmh, distance)
        CardioActivity.JUMPING -> kmh.roundToInt().toString()
        CardioActivity.ROWING -> formatClock(secondsPer(kmh, 500))
        CardioActivity.CYCLING -> metricValues.getValue(intensity)
        CardioActivity.CROSS_TRAINER -> level(intensity, kmh).toString()
    }
}

/** [kmh] as the treadmill's speed (`8.0`) or, for running and walking, a pace (`6:00`), per km or mile. */
internal fun CardioActivity.paceOrSpeed(kmh: Double, distance: DistanceUnit): String {
    val perHour = distance.fromKm(kmh)
    return if (this == CardioActivity.TREADMILL) oneDecimal(perHour) else formatClock(secondsPer(perHour, 1000))
}

private fun secondsPer(kmh: Double, metres: Int): Int = (metres * 3.6 / kmh).roundToInt()

private fun CardioActivity.level(intensity: Intensity, kmh: Double): Int =
    (baseLevel(intensity)!! * kmh / speed(intensity)).roundToInt()

private fun oneDecimal(value: Double): String = String.format(Locale.US, "%.1f", value)

private fun CardioActivity.isTarget(intensity: Intensity, kmh: Double): Boolean =
    kotlin.math.abs(kmh - speed(intensity)) < 1e-6

/** The step's target; pace and speed in [distance]'s unit (#83). Rowing's /500m split is the same everywhere. */
fun CardioActivity.target(intensity: Intensity, distance: DistanceUnit = DistanceUnit.KM): String {
    val text = targets.getValue(intensity)
    if (distance == DistanceUnit.KM) return text
    return when {
        text.endsWith("/km") -> "${text.substringBefore(" · ")} · ${paceOrSpeed(speed(intensity), distance)} ${distance.paceLabel}"
        "km/h" in text -> "${paceOrSpeed(speed(intensity), distance)} ${distance.speedLabel} · ${text.substringAfter(" · ")}"
        else -> text
    }
}
