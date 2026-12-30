package app.theone.android.backend.dashboard

import app.theone.android.backend.database.diary.dto.DiaryEntry
import app.theone.android.backend.database.diary.dto.Goal
import app.theone.android.backend.database.diary.dto.Habit
import app.theone.android.backend.database.diary.dto.HabitReminder
import app.theone.android.backend.database.meals.dto.MealSlot
import app.theone.android.backend.database.meals.dto.PlannedMeal
import app.theone.android.backend.diary.goals.goalToday
import app.theone.android.backend.meals.SlotMeals
import app.theone.android.backend.workout.planner.DayState
import app.theone.android.backend.workout.planner.PlanDay
import app.theone.android.backend.workout.planner.PlannedSession
import app.theone.android.backend.workout.planner.TrainingWeek
import app.theone.android.backend.workout.sessions.PersonalBest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class DashboardTextTest {
    // Wednesday 25 November 2026.
    private val today = LocalDate.of(2026, 11, 25)

    @Test
    fun `greeting follows the time of day and the first name`() {
        assertEquals("Good morning, Claudia", DashboardText.greeting(LocalTime.of(11, 59), "Claudia Marques"))
        assertEquals("Good afternoon, Claudia", DashboardText.greeting(LocalTime.of(12, 0), "Claudia"))
        assertEquals("Good evening, Claudia", DashboardText.greeting(LocalTime.of(18, 0), "  Claudia  "))
        assertEquals("Good evening", DashboardText.greeting(LocalTime.of(23, 0), ""))
        assertEquals("Good morning", DashboardText.greeting(LocalTime.MIDNIGHT, "   "))
    }

    @Test
    fun `date line adds Training day only when one is planned`() {
        assertEquals("Wednesday 25 November · Training day", DashboardText.dateLine(today, plannedToday = true))
        assertEquals("Wednesday 25 November", DashboardText.dateLine(today, plannedToday = false))
    }

    @Test
    fun `ring shows kcal left, below zero and full past the target`() {
        assertEquals(CalorieRing(left = 1020, progress = 1480f / 2500f), DashboardText.ring(1480, 2500))
        assertEquals(CalorieRing(left = -120, progress = 1f), DashboardText.ring(2620, 2500))
        assertEquals(CalorieRing(left = 2500, progress = 0f), DashboardText.ring(0, 2500))
        assertEquals(1f, DashboardText.ring(0, 0).progress)
    }

    @Test
    fun `eaten and water lines`() {
        assertEquals("1,480 of 2,500 kcal eaten", DashboardText.eatenLine(1480, 2500))
        assertEquals("5 of 10 glasses", DashboardText.waterLine(5, 10))
    }

    @Test
    fun `training note only on a training day with a bump`() {
        assertEquals("Target +200 kcal on training days", DashboardText.trainingNote(true, 2500, 2300))
        assertNull(DashboardText.trainingNote(false, 2500, 2300))
        assertNull(DashboardText.trainingNote(true, 2300, 2300))
    }

    @Test
    fun `week range within and across months`() {
        assertEquals("22–28 Nov", DashboardText.weekRange(LocalDate.of(2026, 11, 22)))
        assertEquals("29 Nov – 5 Dec", DashboardText.weekRange(LocalDate.of(2026, 11, 29)))
    }

    @Test
    fun `week cells map Calendar states to the strip's four looks`() {
        val states = listOf(
            DayState.REST,
            DayState.DONE,
            DayState.MISSED,
            DayState.PLANNED,
            DayState.SKIPPED,
            DayState.PLANNED,
            DayState.REST
        )
        val days = states.mapIndexed { i, state -> PlanDay(LocalDate.of(2026, 11, 22).plusDays(i.toLong()), state) }
        val cells = DashboardText.weekCells(days, today)
        assertEquals(listOf("S", "M", "T", "W", "T", "F", "S"), cells.map { it.letter })
        assertEquals(
            listOf(
                WeekCellLook.REST,
                WeekCellLook.DONE,
                WeekCellLook.REST,
                WeekCellLook.TODAY_PLANNED,
                WeekCellLook.REST,
                WeekCellLook.PLANNED,
                WeekCellLook.REST
            ),
            cells.map { it.look }
        )
        assertEquals(listOf(false, false, false, true, false, false, false), cells.map { it.isToday })
    }

    @Test
    fun `workouts stat is done against done plus planned`() {
        assertEquals("2 / 4", DashboardText.workoutsStat(TrainingWeek(done = 2, planned = 2, target = 3)))
        assertEquals("0 / 0", DashboardText.workoutsStat(TrainingWeek()))
    }

    @Test
    fun `avg sleep over the week's entries, dash with none`() {
        val entries = listOf(
            DiaryEntry(date = "2026-11-23", sleepHours = 7),
            DiaryEntry(date = "2026-11-24", sleepHours = 8),
            DiaryEntry(date = "2026-11-21", sleepHours = 2)
        )
        assertEquals("7.5 h", DashboardText.avgSleep(entries, LocalDate.of(2026, 11, 22), LocalDate.of(2026, 11, 28)))
        assertEquals("–", DashboardText.avgSleep(emptyList(), LocalDate.of(2026, 11, 22), LocalDate.of(2026, 11, 28)))
    }

    @Test
    fun `new best line`() {
        assertEquals(
            "Bench press 72.5 kg × 5 on Tuesday",
            DashboardText.newBest(PersonalBest("Bench press", 72.5, 5, LocalDate.of(2026, 11, 24)))
        )
        assertEquals("Squat 100 kg × 3 on Monday", DashboardText.newBest(PersonalBest("Squat", 100.0, 3, LocalDate.of(2026, 11, 23))))
    }

    @Test
    fun `up next shows the time today and the weekday later`() {
        val todaySession = PlannedSession(today, today, "push", LocalTime.of(18, 0))
        val friday = PlannedSession(today.plusDays(2), today.plusDays(2), "push", LocalTime.of(18, 0))
        assertEquals("Up next · 18:00", DashboardText.upNextLabel(todaySession, today))
        assertEquals("Up next · 6:00 PM", DashboardText.upNextLabel(todaySession, today, is24Hour = false))
        assertEquals("Up next · Fri", DashboardText.upNextLabel(friday, today))
    }

    @Test
    fun `up next detail with and without a duration`() {
        assertEquals("5 exercises · about 55 min", DashboardText.upNextDetail(5, 55))
        assertEquals("1 exercise", DashboardText.upNextDetail(1, null))
        assertEquals("3 exercises", DashboardText.upNextDetail(3, 0))
    }

    @Test
    fun `meals line counts slots with an eaten meal and names the next`() {
        fun slot(slot: MealSlot, vararg eaten: Boolean) = SlotMeals(slot, eaten.map { PlannedMeal(eaten = it) })
        val slots = listOf(
            slot(MealSlot.BREAKFAST, true),
            slot(MealSlot.LUNCH, false),
            slot(MealSlot.SNACKS, true, false),
            slot(MealSlot.DINNER)
        )
        assertEquals("2 of 4 logged. Lunch is next.", DashboardText.mealsLine(slots))
        assertEquals("1 of 1 logged.", DashboardText.mealsLine(listOf(slot(MealSlot.BREAKFAST, true))))
    }

    @Test
    fun `diary line from the latest entry`() {
        val entries = listOf(
            DiaryEntry(date = "2026-11-20", mood = "😴", energyLevel = 3),
            DiaryEntry(date = "2026-11-24", mood = "💪", energyLevel = 7, soreness = mapOf("quads" to 1, "shoulders" to 3, "back" to 2))
        )
        assertEquals("Yesterday 💪 · Energy 7/10 · Sore shoulders, back", DashboardText.diaryLine(entries, today))
        assertEquals("Today · Energy 5/10", DashboardText.diaryLine(listOf(DiaryEntry(date = "2026-11-25")), today))
        assertEquals("Fri 20 Nov 😴 · Energy 3/10", DashboardText.diaryLine(entries.take(1), today))
        assertEquals("No entries yet", DashboardText.diaryLine(emptyList(), today))
    }

    private fun goalsToday(vararg checks: String) = listOf(
        Goal(
            id = "2",
            createdAt = 2,
            habits = listOf(Habit(id = "late", name = "Read", reminders = listOf(HabitReminder(id = "t", hour = 21))))
        ),
        Goal(
            id = "1",
            createdAt = 1,
            habits = listOf(
                Habit(id = "task", name = "Buy shoes", task = true),
                Habit(id = "old", name = "Sign up", task = true, doneOn = "2026-10-01"),
                Habit(id = "any", name = "Stretch"),
                Habit(id = "early", name = "Water", reminders = listOf(HabitReminder(id = "t", hour = 7)))
            )
        )
    ).map { goalToday(it, checks.toSet(), "2026-10-13") }

    @Test
    fun `goal rows go by time, then habits without one, then open tasks`() {
        val rows = DashboardText.goalRows(goalsToday())
        assertEquals(listOf("Water", "Read", "Stretch"), rows.items.map { it.name })
        assertEquals(0 to 4, rows.done to rows.total)
        assertEquals(GoalRows(), DashboardText.goalRows(emptyList()))
    }

    @Test
    fun `goal rows stay until all three are ticked, then show the next`() {
        val two = DashboardText.goalRows(goalsToday("early:t", "any"))
        assertEquals(listOf("Water", "Read", "Stretch"), two.items.map { it.name })
        assertEquals(2 to 4, two.done to two.total)

        val three = DashboardText.goalRows(goalsToday("early:t", "any", "late:t"))
        assertEquals(listOf("Buy shoes"), three.items.map { it.name })
    }

    @Test
    fun `no goal rows are left once everything is done`() {
        val onlyHabits = goalsToday("late:t").take(1)
        assertEquals(GoalRows(emptyList(), done = 1, total = 1), DashboardText.goalRows(onlyHabits))
    }
}
