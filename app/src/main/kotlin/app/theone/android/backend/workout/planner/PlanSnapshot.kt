package app.theone.android.backend.workout.planner

import app.theone.android.backend.database.workout.dto.CardioActivity
import app.theone.android.backend.database.workout.dto.WorkoutTemplate
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** One day of this week's strip (Home 3a): its date and Calendar's state for it. */
data class PlanDay(val date: LocalDate, val state: DayState)

/**
 * The plan as Home shows it (#82): this week's days, the counts the Calendar card uses, and the session
 * that's up next. Built from the same sessions Calendar uses, so both always agree.
 */
data class PlanSnapshot(
    val days: List<PlanDay> = emptyList(),
    val week: TrainingWeek = TrainingWeek(),
    /** A workout is planned today (skipped ones don't count) - Home's ` · Training day`. */
    val plannedToday: Boolean = false,
    /** First not-skipped session from today on that isn't logged yet; null with nothing ahead. */
    val next: PlannedSession? = null,
    val nextTemplate: WorkoutTemplate? = null,
    /** Set instead of [nextTemplate] when [next] is cardio (#114). */
    val nextActivity: CardioActivity? = null
)

object PlanSnapshots {
    /**
     * [sessions] must cover this week and the days ahead that [next] may come from; [templates] resolve
     * [PlanSnapshot.nextTemplate]. Pure - callers pass today and the week start.
     */
    fun build(
        sessions: List<PlannedSession>,
        loggedDates: Set<LocalDate>,
        templates: List<WorkoutTemplate>,
        today: LocalDate,
        firstDayOfWeek: DayOfWeek,
        target: Int
    ): PlanSnapshot {
        val start = today.with(TemporalAdjusters.previousOrSame(firstDayOfWeek))
        val days = (0L..6L).map { start.plusDays(it) }.map { day ->
            PlanDay(day, TrainingSchedule.dayState(day, today, sessions.filter { it.date == day }, day in loggedDates))
        }
        val next = sessions
            .filter { it.date >= today && !it.skipped && it.date !in loggedDates }
            .minWithOrNull(compareBy<PlannedSession> { it.date }.thenBy { it.time })
        return PlanSnapshot(
            days = days,
            week = TrainingPlanText.week(sessions, loggedDates, today, firstDayOfWeek, target),
            plannedToday = sessions.any { it.date == today && !it.skipped },
            next = next,
            nextTemplate = next?.let { session -> templates.firstOrNull { it.id == session.templateId } },
            nextActivity = next?.let { PlanOptions.activityOf(it.templateId) }
        )
    }
}
