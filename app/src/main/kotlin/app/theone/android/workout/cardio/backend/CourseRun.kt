package app.theone.android.workout.cardio.backend

import app.theone.android.backend.database.workout.dto.CardioActivity
import app.theone.android.backend.database.workout.dto.DEFAULT_BODY_WEIGHT_KG
import app.theone.android.backend.database.workout.dto.Intensity
import kotlin.math.ceil

const val MAX_EXTRA_MINUTES = 30
const val EXTRA_STEP_MINUTES = 5
const val MAX_COOL_DOWN_EXTRA_MINUTES = 10
const val COOL_DOWN_EXTRA_STEP_MINUTES = 2

/**
 * A course in progress (5e), as a pure value: the ViewModel calls [tick] once a second and the
 * buttons call [skip], [coolDownNow], [addFiveMinutes], [addCoolDownMinutes], [togglePause].
 *
 * [elapsedSeconds] is the position on the course profile (Skip jumps it). Distance and kcal are
 * estimates: speed per step (the user's [speedOverrides] win over the activity's targets) x time, and
 * MET x [bodyWeightKg] x time. A 5K / 10K main part lasts until its km are covered, so a faster speed
 * finishes it sooner; [coolDownAt] then freezes where it ended.
 */
data class CourseRun(
    val course: CardioCourse,
    val activity: CardioActivity,
    val lengthMinutes: Int,
    val elapsedSeconds: Int = 0,
    val paused: Boolean = false,
    val finished: Boolean = false,
    val extraMinutes: Int = 0,
    /** Where the main part was cut (Cool down now, Skip on a distance course, or its km covered). */
    val coolDownAt: Int? = null,
    val coolDownExtraMinutes: Int = 0,
    val distanceKm: Double = 0.0,
    val mainKm: Double = 0.0,
    val kcal: Double = 0.0,
    /** Estimated steps so far (#108) - counted on every activity with distance, used by step courses. */
    val steps: Double = 0.0,
    val speedOverrides: Map<Intensity, Double> = emptyMap(),
    val bodyWeightKg: Double = DEFAULT_BODY_WEIGHT_KG
) {
    val segments: List<Segment>
        get() {
            var segments = when {
                course.distanceKm != null -> distanceSegments(course.distanceKm)
                course.steps != null -> stepSegments(course.steps)
                else -> course.plan(activity, lengthMinutes, extraMinutes).segments
            }
            coolDownAt?.let { at -> segments = cutAt(segments, at) }
            val cool = segments.last()
            return segments.dropLast(1) + cool.copy(seconds = cool.seconds + coolDownExtraMinutes * 60)
        }

    val totalSeconds: Int get() = segments.sumOf { it.seconds }
    val secondsLeft: Int get() = totalSeconds - elapsedSeconds
    val progress: Float get() = if (totalSeconds == 0) 0f else elapsedSeconds.toFloat() / totalSeconds

    val stepIndex: Int get() = indexAt(segments, elapsedSeconds)
    val step: Segment get() = segments[stepIndex]
    val nextStep: Segment? get() = segments.getOrNull(stepIndex + 1)
    val isWarmUp: Boolean get() = stepIndex == 0 && segments.size > 1
    val isCoolDown: Boolean get() = stepIndex == segments.lastIndex

    /** `Warm-up`, `Cool-down`, or the step's intensity. */
    val stepName: String
        get() = when {
            isCoolDown -> "Cool-down"
            isWarmUp -> "Warm-up"
            else -> step.intensity.label
        }
    val stepSecondsLeft: Int get() = startOf(segments, stepIndex) + step.seconds - elapsedSeconds
    val stepProgress: Float get() = 1f - stepSecondsLeft.toFloat() / step.seconds

    /** `Interval 4 of 10` numbers while on a hard step, else null. */
    val interval: Pair<Int, Int>?
        get() {
            if (step.intensity != Intensity.HARD) return null
            val segments = segments
            return segments.take(stepIndex + 1).count { it.intensity == Intensity.HARD } to
                segments.count { it.intensity == Intensity.HARD }
        }

    /** km still to cover on a distance course's main part, else null (then show time left). */
    val kmLeft: Double?
        get() = course.distanceKm?.takeIf { coolDownAt == null }?.let { maxOf(0.0, it - mainKm) }

    /** Steps still to take on a step course before its cool-down starts (the goal minus steps so far), else null. */
    val stepsLeft: Int?
        get() = course.steps?.takeIf { coolDownAt == null }?.let { maxOf(0, ceil(it - steps - 1e-6).toInt()) }

    val canAddFiveMinutes: Boolean
        get() = !course.hasGoal && coolDownAt == null && !isCoolDown && extraMinutes < MAX_EXTRA_MINUTES
    val canCoolDownNow: Boolean get() = coolDownAt == null && !isCoolDown
    val canAddCoolDownMinutes: Boolean
        get() = isCoolDown && coolDownExtraMinutes < MAX_COOL_DOWN_EXTRA_MINUTES

    /** `+5 min added · +2 min cool-down`, or null when nothing was added. */
    val addedLabel: String?
        get() = listOfNotNull(
            extraMinutes.takeIf { it > 0 }?.let { "+$it min added" },
            coolDownExtraMinutes.takeIf { it > 0 }?.let { "+$it min cool-down" }
        ).joinToString(" · ").ifEmpty { null }

    fun speed(intensity: Intensity): Double = speedOverrides[intensity] ?: activity.speed(intensity)

    /** One second of the session. No-op while paused or finished. */
    fun tick(): CourseRun {
        if (paused || finished) return this
        val segments = segments
        val index = indexAt(segments, elapsedSeconds)
        val intensity = segments[index].intensity
        val km = if (activity.hasDistance) speed(intensity) / 3600 else 0.0
        val inMain = index in 1 until segments.lastIndex
        var next = copy(
            elapsedSeconds = elapsedSeconds + 1,
            distanceKm = distanceKm + km,
            mainKm = if (inMain) mainKm + km else mainKm,
            steps = if (activity.hasDistance) steps + stepsPerSecond(speed(intensity)) else steps,
            kcal = kcal + activity.met(intensity) * bodyWeightKg / 3600
        )
        val target = course.distanceKm
        if (target != null && inMain && next.coolDownAt == null && next.mainKm >= target) {
            next = next.copy(coolDownAt = next.elapsedSeconds)
        }
        val stepGoal = course.steps
        if (stepGoal != null && inMain && next.coolDownAt == null && next.steps + next.coolDownSteps() >= stepGoal) {
            next = next.copy(coolDownAt = next.elapsedSeconds)
        }
        return next.finishIfDone()
    }

    fun togglePause(): CourseRun = if (finished) this else copy(paused = !paused)

    /** Jumps to the next step; on a distance course's main part that means Cool down now. */
    fun skip(): CourseRun {
        if (finished) return this
        val segments = segments
        val index = indexAt(segments, elapsedSeconds)
        return when {
            index == segments.lastIndex -> copy(elapsedSeconds = totalSeconds, finished = true)
            course.hasGoal && index > 0 && coolDownAt == null -> copy(coolDownAt = elapsedSeconds)
            else -> copy(elapsedSeconds = startOf(segments, index + 1))
        }
    }

    fun coolDownNow(): CourseRun = if (canCoolDownNow) copy(coolDownAt = elapsedSeconds) else this

    fun addFiveMinutes(): CourseRun =
        if (canAddFiveMinutes) copy(extraMinutes = extraMinutes + EXTRA_STEP_MINUTES) else this

    fun addCoolDownMinutes(): CourseRun =
        if (canAddCoolDownMinutes) copy(coolDownExtraMinutes = coolDownExtraMinutes + COOL_DOWN_EXTRA_STEP_MINUTES) else this

    fun withSpeed(intensity: Intensity, kmh: Double): CourseRun =
        copy(speedOverrides = speedOverrides + (intensity to kmh))

    private fun finishIfDone(): CourseRun =
        if (elapsedSeconds >= totalSeconds) copy(elapsedSeconds = totalSeconds, finished = true) else this

    /** Steps the 5:00 cool-down takes at the warm-up speed. */
    private fun coolDownSteps(): Double = COOL_DOWN_SECONDS * stepsPerSecond(speed(Intensity.WARM))

    /**
     * Warm-up + one steady block sized to the steps still needed at the current speed + cool-down: the goal
     * minus steps so far, the rest of the warm-up and the cool-down.
     */
    private fun stepSegments(goal: Int): List<Segment> {
        val warmLeft = maxOf(0, WARM_UP_SECONDS - elapsedSeconds) * stepsPerSecond(speed(Intensity.WARM))
        val needed = maxOf(0.0, goal - steps - warmLeft - coolDownSteps())
        val main = maxOf(0, elapsedSeconds - WARM_UP_SECONDS) + stepsMainSeconds(needed, speed(course.steady))
        return listOf(
            Segment(WARM_UP_SECONDS, Intensity.WARM),
            Segment(main, course.steady),
            Segment(COOL_DOWN_SECONDS, Intensity.WARM)
        )
    }

    /** Warm-up + one steady block sized to the km left at the current speed + cool-down. */
    private fun distanceSegments(km: Int): List<Segment> {
        val remaining = maxOf(0.0, km - mainKm)
        val secondsLeft = ceil(remaining / speed(course.steady) * 3600 - 1e-6).toInt()
        val main = maxOf(0, elapsedSeconds - WARM_UP_SECONDS) + maxOf(1, secondsLeft)
        return listOf(
            Segment(WARM_UP_SECONDS, Intensity.WARM),
            Segment(main, course.steady),
            Segment(COOL_DOWN_SECONDS, Intensity.WARM)
        )
    }
}

/** Keeps everything before [at] (minus the old cool-down), then a fresh 5:00 cool-down. */
internal fun cutAt(segments: List<Segment>, at: Int): List<Segment> {
    val kept = mutableListOf<Segment>()
    var start = 0
    for (segment in segments.dropLast(1)) {
        if (start >= at) break
        kept += segment.copy(seconds = minOf(segment.seconds, at - start))
        start += segment.seconds
    }
    return kept.filter { it.seconds > 0 } + Segment(COOL_DOWN_SECONDS, Intensity.WARM)
}

internal fun indexAt(segments: List<Segment>, elapsed: Int): Int {
    var start = 0
    segments.forEachIndexed { index, segment ->
        if (elapsed < start + segment.seconds) return index
        start += segment.seconds
    }
    return segments.lastIndex
}

internal fun startOf(segments: List<Segment>, index: Int): Int = segments.take(index).sumOf { it.seconds }
