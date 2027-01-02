package app.theone.android.backend.workout.planner

import app.theone.android.backend.database.workout.dto.ReminderOffset
import app.theone.android.backend.database.workout.dto.TrainingRoutine
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class WorkoutRemindersTest {
    private val day = LocalDate.of(2026, 10, 13)
    private val session = PlannedSession(day, day, "pull", LocalTime.of(18, 0))
    private val names = mapOf("pull" to "Pull day")

    private fun build(
        routine: TrainingRoutine = TrainingRoutine(),
        sessions: List<PlannedSession> = listOf(session),
        logged: Set<LocalDate> = emptySet()
    ) = WorkoutReminders.build(sessions, { routine }, logged, names)

    @Test
    fun `a session gets a reminder before it and a nudge after it`() {
        val (remind, nudge) = build()

        assertEquals(LocalDateTime.of(2026, 10, 13, 17, 0), remind.at)
        assertEquals("Pull day at 18:00", remind.title)
        assertEquals("Starts in 1 hour.", remind.text)
        assertEquals(LocalDateTime.of(2026, 10, 13, 18, 15), nudge.at)
        assertEquals(true, nudge.nudge)
    }

    @Test
    fun `each can be turned off on its own`() {
        assertEquals(listOf(true), build(TrainingRoutine(reminder = ReminderOffset.OFF)).map { it.nudge })
        assertEquals(listOf(false), build(TrainingRoutine(nudgeIfNotStarted = false)).map { it.nudge })
    }

    @Test
    fun `skipped and done days get nothing`() {
        assertEquals(emptyList<WorkoutReminder>(), build(sessions = listOf(session.copy(skipped = true))))
        assertEquals(emptyList<WorkoutReminder>(), build(logged = setOf(day)))
    }

    @Test
    fun `two hours before an early session falls on the day before`() {
        val early = session.copy(time = LocalTime.of(1, 0))

        val remind = build(TrainingRoutine(reminder = ReminderOffset.HOUR_2), listOf(early)).first()

        assertEquals(LocalDateTime.of(2026, 10, 12, 23, 0), remind.at)
        assertEquals(day, remind.date)
    }
}
