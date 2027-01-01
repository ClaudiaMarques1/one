package app.theone.android.backend.workout.planner

import app.theone.android.backend.database.workout.dto.ReminderOffset
import app.theone.android.backend.database.workout.dto.TrainingRoutine
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** One notification for a planned session (#101). [date] is the session's day: a nudge checks it. */
data class WorkoutReminder(
    val id: String,
    val at: LocalDateTime,
    val date: LocalDate,
    val title: String,
    val text: String,
    val nudge: Boolean
)

/** Which notifications the planned sessions ask for. Pure: the scheduler drops the ones already in the past. */
object WorkoutReminders {
    private const val NUDGE_MINUTES = 15L
    private val TIME = DateTimeFormatter.ofPattern("HH:mm")

    /** [routineOn] gives the routine version whose reminder settings apply to a day. Skipped and done days get none. */
    fun build(
        sessions: List<PlannedSession>,
        routineOn: (LocalDate) -> TrainingRoutine?,
        loggedDates: Set<LocalDate>,
        names: Map<String, String>
    ): List<WorkoutReminder> = sessions.filter { !it.skipped && it.date !in loggedDates }.flatMap { session ->
        val routine = routineOn(session.date) ?: TrainingRoutine()
        val name = names[session.templateId] ?: "Workout"
        val start = session.date.atTime(session.time)
        val time = session.time.format(TIME)
        val id = "${session.sourceDate}:${session.date}"
        listOfNotNull(
            lead(routine.reminder)?.let { (minutes, label) ->
                WorkoutReminder("$id:remind", start.minusMinutes(minutes), session.date, "$name at $time", "Starts in $label.", false)
            },
            if (routine.nudgeIfNotStarted) {
                WorkoutReminder(
                    "$id:nudge",
                    start.plusMinutes(NUDGE_MINUTES),
                    session.date,
                    "$name was planned for $time",
                    "No workout started yet.",
                    true
                )
            } else {
                null
            }
        )
    }

    private fun lead(offset: ReminderOffset): Pair<Long, String>? = when (offset) {
        ReminderOffset.OFF -> null
        ReminderOffset.MIN_30 -> 30L to "30 minutes"
        ReminderOffset.HOUR_1 -> 60L to "1 hour"
        ReminderOffset.HOUR_2 -> 120L to "2 hours"
    }
}
