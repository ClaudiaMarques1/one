package app.theone.android.backend.workout

import app.theone.android.backend.database.workout.dto.CardioSession
import app.theone.android.backend.database.workout.dto.StrengthSession
import app.theone.android.backend.database.workout.dto.WorkoutTemplate
import app.theone.android.backend.workout.sessions.localDate
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

// Numbers the Workout home screen derives from templates and session history - no schema change.

/** Sessions dated from the start of [today]'s week (on [firstDay], Settings -> Week starts on) up to and including [today]. */
fun sessionsThisWeek(sessions: List<StrengthSession>, today: LocalDate, firstDay: DayOfWeek = DayOfWeek.MONDAY): Int {
    val start = today.with(TemporalAdjusters.previousOrSame(firstDay))
    return sessions.count { session -> session.localDate()?.let { it in start..today } == true }
}

/** Strength workouts plus saved cardio courses this week (#85: cardio counts everywhere). */
fun workoutsThisWeek(
    sessions: List<StrengthSession>,
    cardio: List<CardioSession>,
    today: LocalDate,
    firstDay: DayOfWeek = DayOfWeek.MONDAY
): Int {
    val start = today.with(TemporalAdjusters.previousOrSame(firstDay))
    val cardioCount = cardio.count { session ->
        runCatching { LocalDate.parse(session.date) }.getOrNull()?.let { it in start..today } == true
    }
    return sessionsThisWeek(sessions, today, firstDay) + cardioCount
}

/** The most recent session date per template name. */
fun lastDoneByTemplate(sessions: List<StrengthSession>): Map<String, LocalDate> =
    sessions.mapNotNull { session -> session.localDate()?.let { session.templateName to it } }
        .groupBy({ it.first }, { it.second })
        .mapValues { (_, dates) -> dates.max() }

/** The latest [count] sessions, newest first (date, then creation time for the same day). */
fun recentSessions(sessions: List<StrengthSession>, count: Int = 3): List<StrengthSession> =
    sessions.sortedWith(compareByDescending<StrengthSession> { it.date }.thenByDescending { it.createdAt }).take(count)

fun StrengthSession.setCount(): Int = exercises.sumOf { it.sets.size }

fun WorkoutTemplate.setCount(): Int = exercises.sumOf { it.sets.size }
