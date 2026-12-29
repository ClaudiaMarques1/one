package app.theone.android.workout.backend

import app.theone.android.workout.cardio.backend.CardioSession
import app.theone.android.workout.sessions.backend.StrengthSession

/** One row of Workout -> Recent: a strength workout or a saved cardio course (#85). */
sealed interface RecentEntry {
    val date: String
    val createdAt: Long

    data class Strength(val session: StrengthSession) : RecentEntry {
        override val date: String get() = session.date
        override val createdAt: Long get() = session.createdAt
    }

    data class Cardio(val session: CardioSession) : RecentEntry {
        override val date: String get() = session.date
        override val createdAt: Long get() = session.createdAt
    }
}

/** The newest [count] of both kinds, newest date first, then newest saved. */
fun recentEntries(strength: List<StrengthSession>, cardio: List<CardioSession>, count: Int = 3): List<RecentEntry> =
    (strength.map { RecentEntry.Strength(it) } + cardio.map { RecentEntry.Cardio(it) })
        .sortedWith(compareByDescending<RecentEntry> { it.date }.thenByDescending { it.createdAt })
        .take(count)
