package app.theone.android.frontend.workout.planner

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import app.theone.android.backend.workout.planner.TrainingPlanViewModel
import app.theone.android.notifications.WorkoutNotification
import app.theone.android.notifications.WorkoutReminderScheduler

/** Draws nothing: sets the plan's notifications and calendar events again whenever they change (#101). */
@Composable
fun WorkoutReminderSync(viewModel: TrainingPlanViewModel) {
    val context = LocalContext.current.applicationContext
    val reminders by viewModel.reminders.collectAsState()
    val events by viewModel.calendarEvents.collectAsState()
    LaunchedEffect(events) { events?.let(viewModel::syncCalendar) }
    LaunchedEffect(reminders) {
        val list = reminders ?: return@LaunchedEffect
        WorkoutReminderScheduler.replaceAll(
            context,
            list.map { WorkoutNotification(it.id, it.at, it.date.toString(), it.title, it.text, it.nudge) }
        )
    }
}
