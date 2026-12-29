package app.theone.android.backend.diary.goals

import android.content.Context
import app.theone.android.backend.database.diary.GoalRepository
import app.theone.android.backend.database.diary.dao.FirestoreGoalRepository
import app.theone.android.backend.database.diary.dto.Goal
import app.theone.android.backend.database.diary.dto.Habit
import app.theone.android.backend.database.diary.dto.partOf
import app.theone.android.backend.database.diary.dto.withMigratedReminders
import app.theone.android.notifications.HabitReminderScheduler
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withTimeoutOrNull

// Keeps WorkManager habit reminders in step with a goal's habits when it is saved or deleted.
// One job per reminder time; jobs left over from per-part-of-day reminders are cancelled too.

internal fun applyReminderScheduling(
    context: Context,
    goalName: String,
    oldHabits: List<Habit>,
    newHabits: List<Habit>
) {
    val newById = newHabits.associateBy { it.id }
    oldHabits.forEach { old ->
        val new = newById[old.id]
        if (new == null) HabitReminderScheduler.cancelLegacy(context, old.id)
        old.reminders
            .filter { reminder -> new?.reminders?.none { it.id == reminder.id } ?: true }
            .forEach { HabitReminderScheduler.cancel(context, old.id, it.id) }
    }

    newHabits.forEach { habit ->
        HabitReminderScheduler.cancelLegacy(context, habit.id)
        habit.reminders.forEach { reminder ->
            if (reminder.enabled) {
                HabitReminderScheduler.schedule(
                    context = context,
                    habitId = habit.id,
                    reminderId = reminder.id,
                    habitName = habit.name,
                    goalName = goalName,
                    timeOfDayLabel = partOf(reminder.hour).label,
                    hour = reminder.hour,
                    minute = reminder.minute
                )
            } else {
                HabitReminderScheduler.cancel(context, habit.id, reminder.id)
            }
        }
    }
}

/**
 * Schedules the signed-in user's reminders again when the phone has none: after signing back in (#155) or on a new phone.
 * Goals can take a moment to arrive after a sign-in, so it waits for them, up to [timeoutMillis].
 */
suspend fun restoreReminders(
    context: Context,
    repository: GoalRepository = FirestoreGoalRepository(),
    timeoutMillis: Long = 30_000
) {
    if (HabitReminderScheduler.anyScheduled(context)) return
    savedGoals(repository, timeoutMillis).forEach { goal ->
        applyReminderScheduling(context, goal.name, emptyList(), goal.habits.map { it.withMigratedReminders() })
    }
}

/** The user's goals once there are any; empty when there are none in time or they can't be read. */
internal suspend fun savedGoals(repository: GoalRepository, timeoutMillis: Long): List<Goal> =
    withTimeoutOrNull(timeoutMillis) {
        repository.observeGoals().catch { emit(emptyList()) }.firstOrNull { it.isNotEmpty() }
    }.orEmpty()

internal fun cancelAllReminders(context: Context, habits: List<Habit>) {
    habits.forEach { habit ->
        HabitReminderScheduler.cancelLegacy(context, habit.id)
        habit.reminders.forEach { HabitReminderScheduler.cancel(context, habit.id, it.id) }
    }
}
