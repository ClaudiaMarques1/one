package app.theone.android.backend.diary.goals

import app.theone.android.backend.database.diary.FakeGoalRepository
import app.theone.android.backend.database.diary.FakeHabitCheckRepository
import app.theone.android.backend.database.diary.dto.Goal
import app.theone.android.backend.database.diary.dto.Habit
import app.theone.android.backend.database.diary.dto.HabitReminder
import app.theone.android.testing.MainDispatcherRule
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

/** Ticking today's habits and tasks (#137). */
class GoalChecksTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val goal = Goal(
        id = "g",
        name = "Feel better",
        habits = listOf(
            Habit(
                id = "water",
                name = "Drink water",
                reminders = listOf(HabitReminder(id = "pm", hour = 13), HabitReminder(id = "am", hour = 7, enabled = false))
            ),
            Habit(id = "stretch", name = "Stretch"),
            Habit(id = "blank", name = " "),
            Habit(id = "shoes", name = "Buy running shoes", task = true)
        )
    )
    private val goals = FakeGoalRepository(listOf(goal))
    private val checks = FakeHabitCheckRepository()
    private var today = LocalDate.of(2026, 12, 30)
    private val viewModel by lazy { GoalViewModel(goals, checks) { today } }

    private fun TestScope.collect() = backgroundScope.launch(mainDispatcherRule.testDispatcher) { viewModel.todayGoals.collect {} }

    private fun item(key: String): CheckItem = viewModel.todayGoals.value.single().items.single { it.key == key }

    @Test
    fun `every time has its own tick, also with its reminder off, and blank names have none`() {
        val result = goalToday(goal, checks = setOf("water:pm"), day = "2026-12-30")

        assertEquals(listOf("water:am", "water:pm", "stretch", "shoes"), result.items.map { it.key })
        assertEquals(listOf(false, true, false, false), result.items.map { it.done })
        assertEquals(1, result.done)
        assertEquals(4, result.total)
    }

    @Test
    fun `a task counts on the day it was done and not after`() {
        val done = goal.copy(habits = listOf(goal.habits.last().copy(doneOn = "2026-12-30")))

        assertEquals(1, goalToday(done, emptySet(), "2026-12-30").total)
        val later = goalToday(done, emptySet(), "2026-12-31")
        assertEquals(0, later.total)
        assertTrue(later.items.single().done)
    }

    @Test
    fun `a habit is ticked for its time only, and can be unticked`() = runTest {
        collect()
        viewModel.setDone(item("water:am"), true)
        assertTrue(item("water:am").done)
        assertFalse(item("water:pm").done)
        assertEquals(setOf("water:am"), checks.stored.value["2026-12-30"])

        viewModel.setDone(item("water:am"), false)
        assertFalse(item("water:am").done)
    }

    @Test
    fun `a new day starts habits unticked and keeps tasks done`() = runTest {
        collect()
        viewModel.setDone(item("stretch"), true)
        viewModel.setDone(item("shoes"), true)
        assertEquals("2026-12-30", goals.stored.single().habits.last().doneOn)

        today = today.plusDays(1)
        viewModel.refreshDay()

        assertFalse(item("stretch").done)
        assertTrue(item("shoes").done)
        assertEquals(setOf("stretch"), checks.stored.value["2026-12-30"])
    }

    @Test
    fun `a task can be opened again`() = runTest {
        collect()
        viewModel.setDone(item("shoes"), true)
        viewModel.setDone(item("shoes"), false)
        assertEquals("", goals.stored.single().habits.last().doneOn)
    }

    @Test
    fun `editing a goal keeps its task done`() = runTest {
        collect()
        viewModel.setDone(item("shoes"), true)
        viewModel.startEditingGoal(goals.stored.single())
        viewModel.renameDraftHabit("shoes", "Buy trail shoes")
        viewModel.saveDraftGoal()

        val task = goals.stored.single().habits.last()
        assertEquals("Buy trail shoes", task.name)
        assertEquals("2026-12-30", task.doneOn)
    }

    @Test
    fun `a goal can be made of a task alone`() {
        viewModel.updateDraftName("Run a 5K")
        val id = viewModel.addDraftTask()
        viewModel.renameDraftHabit(id, "Sign up")
        viewModel.saveDraftGoal()

        assertTrue(goals.stored.last().habits.single().task)
    }

    @Test
    fun `a failed tick shows the error and stays unticked`() = runTest {
        collect()
        checks.failNext = IllegalStateException("offline")
        viewModel.setDone(item("stretch"), true)

        assertEquals("offline", viewModel.goalError.value)
        assertFalse(item("stretch").done)
    }

    @Test
    fun `goals still show when the ticks can't be read`() = runTest {
        checks.failReads = IllegalStateException("denied")
        collect()

        assertEquals("denied", viewModel.goalError.value)
        assertEquals(4, viewModel.todayGoals.value.single().total)
    }
}
