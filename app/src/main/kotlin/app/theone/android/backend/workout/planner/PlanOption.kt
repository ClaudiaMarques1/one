package app.theone.android.backend.workout.planner

import app.theone.android.backend.database.workout.dto.CardioActivity
import app.theone.android.backend.database.workout.dto.WorkoutTemplate

/** Something a training day can hold: one of the user's templates, or a cardio [activity] (#114). */
data class PlanOption(val id: String, val name: String, val activity: CardioActivity? = null)

/**
 * What the planner offers. A cardio activity is stored in the plan's `templateId` fields as `cardio:RUNNING`, so
 * plans saved before #114 stay valid; Firestore's own template ids never contain a colon.
 */
object PlanOptions {
    private const val CARDIO_PREFIX = "cardio:"

    fun cardioId(activity: CardioActivity): String = CARDIO_PREFIX + activity.name

    /** The activity behind [id], or null for a template (or an activity this version doesn't know). */
    fun activityOf(id: String): CardioActivity? =
        if (id.startsWith(CARDIO_PREFIX)) CardioActivity.entries.firstOrNull { it.name == id.removePrefix(CARDIO_PREFIX) } else null

    /** The templates in the order given, then every cardio activity. */
    fun build(templates: List<WorkoutTemplate>): List<PlanOption> =
        templates.map { PlanOption(it.id, it.name) } + CardioActivity.entries.map { PlanOption(cardioId(it), it.label, it) }
}
