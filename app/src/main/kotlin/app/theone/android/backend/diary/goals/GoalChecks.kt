package app.theone.android.backend.diary.goals

import app.theone.android.backend.database.diary.dto.Goal
import app.theone.android.backend.database.diary.dto.Habit
import app.theone.android.backend.database.diary.dto.HabitReminder
import app.theone.android.backend.database.diary.dto.sortedByTime

// What can be marked done in a goal on a day (#137): every time of a habit, a habit without times once, and a task once ever.

data class CheckItem(
    val goalId: String,
    val habitId: String,
    /** What a day's done items are stored under: the habit's id, plus the time's id when it has times. */
    val key: String,
    val name: String,
    /** The habit's time this one is for; null for a habit without times and for a task. */
    val time: HabitReminder? = null,
    val task: Boolean = false,
    val done: Boolean = false,
    /** Whether it counts for the day: not a task that was done on an earlier day. */
    val today: Boolean = true
)

data class GoalToday(val goal: Goal, val items: List<CheckItem>) {
    val total: Int get() = items.count { it.today }
    val done: Int get() = items.count { it.today && it.done }
}

/** [goal] with its habits and tasks for [day] ("yyyy-MM-dd"), where [checks] are the keys done that day. */
fun goalToday(goal: Goal, checks: Set<String>, day: String): GoalToday =
    GoalToday(goal, goal.habits.filter { it.name.isNotBlank() }.flatMap { checkItems(goal.id, it, checks, day) })

private fun checkItems(goalId: String, habit: Habit, checks: Set<String>, day: String): List<CheckItem> {
    val item = CheckItem(goalId = goalId, habitId = habit.id, key = habit.id, name = habit.name.trim())
    return when {
        habit.task -> listOf(
            item.copy(task = true, done = habit.doneOn.isNotEmpty(), today = habit.doneOn.isEmpty() || habit.doneOn == day)
        )
        habit.reminders.isEmpty() -> listOf(item.copy(done = item.key in checks))
        else -> habit.reminders.sortedByTime().map { time ->
            val key = "${habit.id}:${time.id}"
            item.copy(key = key, time = time, done = key in checks)
        }
    }
}
