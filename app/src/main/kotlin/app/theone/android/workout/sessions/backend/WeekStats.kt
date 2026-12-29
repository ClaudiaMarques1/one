package app.theone.android.workout.sessions.backend

import app.theone.android.backend.database.workout.dto.StrengthSession
import java.time.LocalDate

// Home dashboard (#82): PRs over a week and how long a template's last session took. Built on Session
// detail's PR rule (buildSessionDetail), so Home and Session detail always count the same PRs.

/** One PR set: [exercise] at [weightKg] × [reps] on [date]. */
data class PersonalBest(val exercise: String, val weightKg: Double, val reps: Int, val date: LocalDate)

/** PR sets in the week and the most recent one (Home's "New best" banner); null latest with none. */
data class WeekPrs(val count: Int = 0, val latest: PersonalBest? = null)

/** PR sets in sessions dated [from]..[to] (inclusive), each judged against everything before it. */
fun weekPrs(sessions: List<StrengthSession>, from: LocalDate, to: LocalDate): WeekPrs {
    val inWeek = sessions
        .filter { session -> session.localDate()?.let { it in from..to } == true }
        .sortedWith(compareBy({ it.date }, { it.createdAt }))
    val prs = inWeek.flatMap { session ->
        val detail = buildSessionDetail(session.id, sessions, emptySet()) ?: return@flatMap emptyList()
        val date = detail.date ?: return@flatMap emptyList()
        detail.exercises.flatMap { exercise ->
            exercise.sets.filter { it.isPr }.map { PersonalBest(exercise.name, it.weightKg, it.reps, date) }
        }
    }
    return WeekPrs(count = prs.size, latest = prs.lastOrNull())
}

/**
 * Minutes the most recent session of [templateName] took (Home's "about … min"); null if it was never done
 * or its start wasn't recorded. Sessions keep the template's name, not its id.
 */
fun lastDurationMinutes(sessions: List<StrengthSession>, templateName: String): Long? =
    sessions
        .filter { it.templateName == templateName }
        .maxWithOrNull(compareBy({ it.date }, { it.createdAt }))
        ?.durationMinutes()
