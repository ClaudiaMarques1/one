package app.theone.android.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import app.theone.android.backend.database.settings.dao.DataStoreSettingsRepository
import kotlinx.coroutines.flow.first
import java.time.LocalDate

class WorkoutReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val title = inputData.getString(KEY_TITLE) ?: return Result.success()
        val date = inputData.getString(KEY_DATE).orEmpty()
        if (inputData.getBoolean(KEY_NUDGE, false)) {
            // No nudge once a workout was started, or if Android ran the job after the day had passed.
            val started = DataStoreSettingsRepository(applicationContext).observeWorkoutStartedDate().first()
            if (date != LocalDate.now().toString() || started == date) return Result.success()
        }
        NotificationHelper.showWorkoutReminder(
            applicationContext,
            inputData.getInt(KEY_NOTIFICATION_ID, title.hashCode()),
            title,
            inputData.getString(KEY_TEXT).orEmpty()
        )
        return Result.success()
    }

    companion object {
        const val KEY_TITLE = "title"
        const val KEY_TEXT = "text"
        const val KEY_DATE = "date"
        const val KEY_NUDGE = "nudge"
        const val KEY_NOTIFICATION_ID = "notification_id"
    }
}
