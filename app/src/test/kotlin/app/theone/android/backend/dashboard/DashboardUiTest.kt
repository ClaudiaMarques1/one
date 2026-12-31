package app.theone.android.backend.dashboard

import app.theone.android.backend.database.meals.dto.MealSettings
import app.theone.android.backend.database.workout.dto.StrengthExercise
import app.theone.android.backend.database.workout.dto.StrengthSession
import app.theone.android.backend.database.workout.dto.StrengthSet
import app.theone.android.backend.database.workout.dto.TemplateExercise
import app.theone.android.backend.database.workout.dto.WorkoutTemplate
import app.theone.android.backend.meals.MealsDay
import app.theone.android.backend.workout.planner.PlanSnapshot
import app.theone.android.backend.workout.planner.PlanSnapshots
import app.theone.android.backend.workout.planner.PlannedSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class DashboardUiTest {
    // October 2026: Sun 11 .. Sat 17, today Tue 13 at 09:00.
    private fun d(day: Int): LocalDate = LocalDate.of(2026, 10, day)

    private val now = LocalDateTime.of(d(13), LocalTime.of(9, 0))

    private val push = WorkoutTemplate(id = "push", name = "Push day", exercises = List(5) { TemplateExercise("Ex $it") })

    private fun plan(
        vararg days: Int,
        logged: Set<LocalDate> = emptySet(),
        templates: List<WorkoutTemplate> = listOf(push),
        id: String = "push"
    ) =
        PlanSnapshots.build(
            sessions = days.map { PlannedSession(d(it), d(it), id, LocalTime.of(18, 0)) },
            loggedDates = logged,
            templates = templates,
            today = d(13),
            firstDayOfWeek = DayOfWeek.SUNDAY,
            target = 4
        )

    private fun build(plan: PlanSnapshot?, sessions: List<StrengthSession> = emptyList()) = DashboardUi.build(
        now = now,
        displayName = "Alex",
        mealsDay = MealsDay(date = d(13).toString()),
        mealSettings = MealSettings(),
        plan = plan,
        sessions = sessions,
        diaryEntries = emptyList(),
        goals = emptyList()
    )

    @Test
    fun `today's session gets Start with the template id`() {
        val upNext = build(plan(13, 15)).upNext
        assertEquals("Push day", upNext?.name)
        assertEquals("Up next · 18:00", upNext?.label)
        assertEquals("push", upNext?.startTemplateId)
    }

    @Test
    fun `a later session has no Start`() {
        val upNext = build(plan(15)).upNext
        assertEquals("Push day", upNext?.name)
        assertNull(upNext?.startTemplateId)
    }

    @Test
    fun `planned cardio is up next by its activity, with Start today`() {
        val upNext = build(plan(13, templates = emptyList(), id = "cardio:RUNNING")).upNext
        assertEquals("Running", upNext?.name)
        assertEquals("Cardio", upNext?.detail)
        assertEquals("cardio:RUNNING", upNext?.startTemplateId)
        assertNull(build(plan(15, id = "cardio:RUNNING")).upNext?.startTemplateId)
    }

    @Test
    fun `no Up next card when the next session's template is gone`() {
        assertNull(build(plan(13, templates = emptyList())).upNext)
    }

    @Test
    fun `Up next detail adds the last duration of that template`() {
        val last = StrengthSession(
            id = "s1",
            date = d(9).toString(),
            templateName = "Push day",
            exercises = listOf(StrengthExercise("Bench press", listOf(StrengthSet(5, 60.0)))),
            startedAt = 0L,
            createdAt = 55 * 60_000L
        )
        assertEquals("5 exercises · about 55 min", build(plan(13), listOf(last)).upNext?.detail)
    }

    @Test
    fun `week range and strip come from the plan's days`() {
        val week = build(plan(12, 13, logged = setOf(d(12)))).week
        assertEquals(DashboardText.weekRange(d(11)), week.range)
        assertEquals(7, week.cells.size)
        assertEquals("1 / 2", week.workouts)
    }

    @Test
    fun `no plan gives no Up next, an empty strip and 0 of 0`() {
        val ui = build(plan = null)
        assertNull(ui.upNext)
        assertTrue(ui.week.cells.isEmpty())
        assertEquals("0 / 0", ui.week.workouts)
        assertEquals(DashboardText.weekRange(d(13)), ui.week.range)
    }
}
