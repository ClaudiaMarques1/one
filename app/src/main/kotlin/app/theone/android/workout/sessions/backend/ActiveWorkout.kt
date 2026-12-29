package app.theone.android.workout.sessions.backend

import app.theone.android.backend.database.settings.dto.WeightUnit
import app.theone.android.backend.database.workout.dto.DEFAULT_REST_SECONDS
import app.theone.android.backend.database.workout.dto.StrengthExercise
import app.theone.android.backend.database.workout.dto.StrengthSession
import app.theone.android.backend.database.workout.dto.StrengthSet
import app.theone.android.backend.database.workout.dto.TemplateExercise
import app.theone.android.backend.database.workout.dto.TemplateSet
import app.theone.android.backend.database.workout.dto.WorkoutTemplate
import java.io.Serializable
import java.util.UUID
import kotlin.math.ceil

// The in-progress workout. Kept apart from the Firestore models (StrengthSession/StrengthExercise/
// StrengthSet) because it needs state those don't store: what was typed (an empty field isn't 0 kg),
// whether a set is done, each exercise's rest time, and the template's previous sets. Serializable so
// it lives in StrengthViewModel's SavedStateHandle and survives process death.

/** Rest options offered in the rest sheet, in seconds; 0 = Off. */
val restOptionsSeconds: List<Int> = listOf(0, 30, 60, 90, 120, 180)

data class ActiveSet(
    val repsText: String = "",
    val weightText: String = "",
    val done: Boolean = false,
    /** The unit [weightText] was typed in, so switching units mid-workout can't change what was lifted (#83). */
    val weightUnit: WeightUnit = WeightUnit.KG
) : Serializable {
    /** The typed weight, or null when empty; text that still shows [previousKg] keeps its exact value. */
    fun weightKg(previousKg: Double?): Double? =
        previousKg?.takeIf { weightText == weightUnit.format(it) } ?: parseWeight(weightText)?.let(weightUnit::toKg)

    /** The field's text in [unit]: as typed when that is the unit it was typed in. */
    fun weightTextIn(unit: WeightUnit, previousKg: Double?): String =
        if (unit == weightUnit) weightText else weightKg(previousKg)?.let(unit::format) ?: weightText
}

data class ActiveExercise(
    val name: String = "",
    val sets: List<ActiveSet> = emptyList(),
    /** The template's sets from last time, by set index - the Previous column and field placeholders. */
    val previousSets: List<StrengthSet> = emptyList(),
    val restSeconds: Int = DEFAULT_REST_SECONDS,
    /**
     * Set once a set is ticked and that rest is over: 1 for the first exercise started, 2 for the next... -
     * orders the started ones at the top of the screen ([inDisplayOrder]). Kept up to date by [withDoneOrder].
     */
    val doneOrder: Int? = null,
    /** Stable per instance, so rest times and list keys survive removing or duplicating exercises. */
    val instanceId: String = UUID.randomUUID().toString()
) : Serializable {
    fun previous(setIndex: Int): StrengthSet? = previousSets.getOrNull(setIndex)

    /** At least one set ticked. */
    val hasDoneSet: Boolean get() = sets.any { it.done }
}

data class RestState(
    val exerciseName: String,
    val totalSeconds: Int,
    val endsAtMillis: Long,
    /** The resting exercise's [ActiveExercise.instanceId] - it moves up only once this rest is over (#64). */
    val instanceId: String = ""
) : Serializable

/** Which sets [setsToSave] keeps: Finish logs done sets only; Edit sets on a logged session keeps all. */
enum class FinishMode { DONE_SETS_ONLY, ALL_SETS }

/**
 * What Finish writes back to the template when some sets aren't ticked (#48) - the session log itself
 * always keeps only the ticked sets. [TRIM_TO_DONE] makes the template what was done, e.g. after
 * swapping one exercise for another mid-workout.
 */
enum class TemplateUpdate { KEEP_FULL, TRIM_TO_DONE }

fun parseReps(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it >= 0 }

/** Accepts a comma as the decimal separator, like "62,5". */
fun parseWeight(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it >= 0.0 }

/** Text for a weight field: "60" for whole numbers, "62.5" otherwise. */
fun formatWeightInput(weightKg: Double, unit: WeightUnit = WeightUnit.KG): String = unit.format(weightKg)

/** One set row per template set, empty and not done - the previous values show as placeholders. */
fun WorkoutTemplate.toActiveExercises(newId: () -> String = { UUID.randomUUID().toString() }): List<ActiveExercise> =
    exercises.map { exercise ->
        val previous = exercise.sets.map { StrengthSet(reps = it.reps, weightKg = it.weightKg) }
        ActiveExercise(
            name = exercise.name,
            sets = List(previous.size) { ActiveSet() },
            previousSets = previous,
            restSeconds = exercise.restSeconds,
            instanceId = newId()
        )
    }

/**
 * Repeat from session detail (#48): one empty set row per logged set, with the logged sets as Previous.
 * Rest times come from [template]'s exercise of the same name, else the default.
 */
fun StrengthSession.toActiveExercises(
    template: WorkoutTemplate?,
    defaultRestSeconds: Int = DEFAULT_REST_SECONDS,
    newId: () -> String = { UUID.randomUUID().toString() }
): List<ActiveExercise> = exercises.map { exercise ->
    ActiveExercise(
        name = exercise.name,
        sets = List(exercise.sets.size) { ActiveSet() },
        previousSets = exercise.sets,
        restSeconds = template?.exercises?.firstOrNull { it.name == exercise.name }?.restSeconds ?: defaultRestSeconds,
        instanceId = newId()
    )
}

/** Ticking a set: toggles done; when marking done, empty fields are filled from the previous set. */
fun ActiveExercise.toggleSetDone(setIndex: Int): ActiveExercise {
    val set = sets.getOrNull(setIndex) ?: return this
    val toggled = if (set.done) {
        set.copy(done = false)
    } else {
        val previous = previous(setIndex)
        set.copy(
            done = true,
            repsText = set.repsText.ifBlank { previous?.reps?.toString().orEmpty() },
            weightText = set.weightText.ifBlank { previous?.weightKg?.let { formatWeightInput(it) }.orEmpty() },
            weightUnit = if (set.weightText.isBlank()) WeightUnit.KG else set.weightUnit
        )
    }
    return copy(sets = sets.toMutableList().also { it[setIndex] = toggled })
}

/** "Add set": copies the last set's kg and reps, not done. */
fun ActiveExercise.withAddedSet(): ActiveExercise {
    val last = sets.lastOrNull()
    return copy(sets = sets + (last?.copy(done = false) ?: ActiveSet()))
}

/**
 * Numbers newly started exercises (a set ticked) after the ones already started - except the one whose
 * rest is running ([restingId]), which waits until the rest ends or is skipped. Clears it from any with
 * no ticked set any more. The list itself keeps the template's order (#64).
 */
fun List<ActiveExercise>.withDoneOrder(restingId: String? = null): List<ActiveExercise> {
    var next = mapNotNull { exercise -> exercise.doneOrder?.takeIf { exercise.hasDoneSet } }.maxOrNull() ?: 0
    return map { exercise ->
        when {
            !exercise.hasDoneSet -> if (exercise.doneOrder == null) exercise else exercise.copy(doneOrder = null)
            exercise.doneOrder != null || exercise.instanceId == restingId -> exercise
            else -> exercise.copy(doneOrder = ++next)
        }
    }
}

/** The screen's order: started exercises first, in the order they moved up, then the rest in list order (#64). */
fun List<ActiveExercise>.inDisplayOrder(): List<ActiveExercise> =
    filter { it.doneOrder != null }.sortedBy { it.doneOrder } + filter { it.doneOrder == null }

fun List<ActiveExercise>.doneSetCount(): Int = sumOf { exercise -> exercise.sets.count { it.done } }

fun List<ActiveExercise>.totalSetCount(): Int = sumOf { it.sets.size }

fun List<ActiveExercise>.hasUnfinishedSets(): Boolean = any { exercise -> exercise.sets.any { !it.done } }

/** The sets Finish keeps for one exercise, as saved values (an empty field falls back to the previous set, then 0). */
fun ActiveExercise.setsToSave(mode: FinishMode): List<StrengthSet> =
    sets.mapIndexedNotNull { index, set ->
        if (mode == FinishMode.DONE_SETS_ONLY && !set.done) null else savedSet(index, set)
    }

private fun ActiveExercise.savedSet(index: Int, set: ActiveSet): StrengthSet {
    val previous = previous(index)
    return StrengthSet(
        reps = parseReps(set.repsText) ?: previous?.reps ?: 0,
        weightKg = set.weightKg(previous?.weightKg) ?: previous?.weightKg ?: 0.0
    )
}

/** The saved session's exercises: exercises left with no sets are dropped. */
fun List<ActiveExercise>.toSessionExercises(mode: FinishMode): List<StrengthExercise> =
    mapNotNull { exercise ->
        exercise.setsToSave(mode).takeIf { it.isNotEmpty() }?.let { StrengthExercise(name = exercise.name, sets = it) }
    }

/**
 * What finishing writes back to the template, in list order with rest times (#48):
 * - [TemplateUpdate.KEEP_FULL]: every exercise and set row; ticked sets take today's values, unticked
 *   ones keep their previous values (an exercise with no rows left keeps its previous sets).
 * - [TemplateUpdate.TRIM_TO_DONE]: only the ticked sets, and only exercises with one ticked.
 */
fun List<ActiveExercise>.toTemplateExercises(update: TemplateUpdate): List<TemplateExercise> =
    mapNotNull { exercise ->
        val sets = when (update) {
            TemplateUpdate.TRIM_TO_DONE -> exercise.setsToSave(FinishMode.DONE_SETS_ONLY).ifEmpty { return@mapNotNull null }
            TemplateUpdate.KEEP_FULL -> exercise.sets.mapIndexed { index, set ->
                exercise.previous(index)?.takeUnless { set.done } ?: exercise.savedSet(index, set)
            }.ifEmpty { exercise.previousSets }
        }
        TemplateExercise(
            name = exercise.name,
            sets = sets.map { TemplateSet(it.reps, it.weightKg) },
            restSeconds = exercise.restSeconds
        )
    }

/** Whole seconds left, rounded up so the bar shows 0:01 rather than 0:00 in the last second. */
fun RestState.remainingSeconds(nowMillis: Long): Int =
    ceil((endsAtMillis - nowMillis).coerceAtLeast(0) / 1000.0).toInt()

/** Share of the rest already elapsed, 0..1, for the progress line. */
fun RestState.elapsedFraction(nowMillis: Long): Float =
    if (totalSeconds <= 0) 1f else ((totalSeconds * 1000L - (endsAtMillis - nowMillis)) / (totalSeconds * 1000f)).coerceIn(0f, 1f)

/**
 * The rest bar's -30 / +30. -30 with 30s or less left ends the rest (null). +30 extends the time
 * left and raises the total if the time left would exceed it.
 */
fun RestState.adjusted(deltaSeconds: Int, nowMillis: Long): RestState? {
    val left = remainingSeconds(nowMillis)
    if (deltaSeconds < 0 && left <= -deltaSeconds) return null
    val newLeft = left + deltaSeconds
    return copy(totalSeconds = maxOf(totalSeconds, newLeft), endsAtMillis = nowMillis + newLeft * 1000L)
}
