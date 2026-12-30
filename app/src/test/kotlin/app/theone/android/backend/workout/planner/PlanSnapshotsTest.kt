package app.theone.android.backend.workout.planner

import app.theone.android.backend.database.workout.dto.CardioActivity
import app.theone.android.backend.database.workout.dto.WorkoutTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

class PlanSnapshotsTest {
    private val templates = listOf(WorkoutTemplate(id = "push", name = "Push day"), WorkoutTemplate(id = "pull", name = "Pull day"))

    // October 2026: Sun 11, Mon 12, Tue 13 (today), Wed 14, Thu 15, Fri 16, Sat 17.
    private fun d(day: Int): LocalDate = LocalDate.of(2026, 10, day)

    private val today = d(13)

    private fun session(day: Int, id: String = "push", time: LocalTime = LocalTime.of(18, 0), skipped: Boolean = false) =
        PlannedSession(d(day), d(day), id, time, skipped = skipped)

    private fun build(sessions: List<PlannedSession>, logged: Set<LocalDate> = emptySet(), start: DayOfWeek = DayOfWeek.SUNDAY) =
        PlanSnapshots.build(sessions, logged, templates, today, start, target = 4)

    @Test
    fun `week strip has seven days from the week start with Calendar's states`() {
        val snapshot = build(
            listOf(session(12), session(13), session(15, "pull"), session(16, skipped = true)),
            logged = setOf(d(12))
        )
        assertEquals((11..17).map { d(it) }, snapshot.days.map { it.date })
        assertEquals(
            listOf(DayState.REST, DayState.DONE, DayState.PLANNED, DayState.REST, DayState.PLANNED, DayState.SKIPPED, DayState.REST),
            snapshot.days.map { it.state }
        )
    }

    @Test
    fun `week strip follows a Monday week start`() {
        assertEquals((12..18).map { d(it) }, build(emptyList(), start = DayOfWeek.MONDAY).days.map { it.date })
    }

    @Test
    fun `counts match the Calendar card`() {
        val snapshot = build(listOf(session(12), session(13), session(15)), logged = setOf(d(12)))
        assertEquals(TrainingWeek(done = 1, planned = 2, target = 4), snapshot.week)
    }

    @Test
    fun `next is today's session while it isn't logged`() {
        val snapshot = build(listOf(session(13), session(15, "pull")))
        assertEquals(d(13), snapshot.next?.date)
        assertEquals("Push day", snapshot.nextTemplate?.name)
        assertTrue(snapshot.plannedToday)
    }

    @Test
    fun `once today is logged, next is the following session`() {
        val snapshot = build(listOf(session(13), session(15, "pull")), logged = setOf(d(13)))
        assertEquals(d(15), snapshot.next?.date)
        assertEquals("Pull day", snapshot.nextTemplate?.name)
        assertTrue(snapshot.plannedToday)
    }

    @Test
    fun `skipped and past sessions are never next`() {
        val snapshot = build(listOf(session(12), session(13, skipped = true), session(20, "pull")))
        assertEquals(d(20), snapshot.next?.date)
        assertFalse(snapshot.plannedToday)
    }

    @Test
    fun `nothing ahead gives no next and no template`() {
        val snapshot = build(listOf(session(12)))
        assertNull(snapshot.next)
        assertNull(snapshot.nextTemplate)
    }

    @Test
    fun `a planned cardio session gives its activity instead of a template`() {
        val snapshot = build(listOf(session(13, "cardio:ROWING")))
        assertEquals(CardioActivity.ROWING, snapshot.nextActivity)
        assertNull(snapshot.nextTemplate)
        assertNull(PlanOptions.activityOf("cardio:SOMETHING_ELSE"))
        assertNull(PlanOptions.activityOf("push"))
    }

    @Test
    fun `a session whose template is gone has no template`() {
        assertNull(build(listOf(session(14, "deleted"))).nextTemplate)
    }
}
