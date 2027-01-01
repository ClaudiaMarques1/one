package app.theone.android.notifications

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.await
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/** A notification to set for a planned workout (#101). */
data class WorkoutNotification(
    val id: String,
    val at: LocalDateTime,
    val date: String,
    val title: String,
    val text: String,
    val nudge: Boolean
)

/** Planned-workout notifications on WorkManager: one job each, all replaced whenever the plan changes. */
object WorkoutReminderScheduler {
    // WorkManager tags all work with its worker's class name.
    private val workTag: String = WorkoutReminderWorker::class.java.name

    suspend fun replaceAll(context: Context, notifications: List<WorkoutNotification>, now: ZonedDateTime = ZonedDateTime.now()) {
        val workManager = WorkManager.getInstance(context)
        workManager.cancelAllWorkByTag(workTag).await()
        notifications.forEach { notification ->
            val delay = delayMillis(notification.at, now)
            if (delay <= 0) return@forEach
            val data = Data.Builder()
                .putString(WorkoutReminderWorker.KEY_TITLE, notification.title)
                .putString(WorkoutReminderWorker.KEY_TEXT, notification.text)
                .putString(WorkoutReminderWorker.KEY_DATE, notification.date)
                .putBoolean(WorkoutReminderWorker.KEY_NUDGE, notification.nudge)
                .putInt(WorkoutReminderWorker.KEY_NOTIFICATION_ID, notification.id.hashCode())
                .build()
            val request = OneTimeWorkRequestBuilder<WorkoutReminderWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setInputData(data)
                .build()
            workManager.enqueueUniqueWork("workout_reminder_${notification.id}", ExistingWorkPolicy.REPLACE, request)
        }
    }

    /** Sign-out: cancels them all, deletes the workout names they hold and removes the ones showing. */
    suspend fun removeAll(context: Context) {
        val workManager = WorkManager.getInstance(context)
        workManager.cancelAllWorkByTag(workTag).await()
        workManager.pruneWork().await()
        NotificationManagerCompat.from(context).cancelAll()
    }

    /** Zero or less when [at] has passed. [at] is read in the zone of [now]. */
    internal fun delayMillis(at: LocalDateTime, now: ZonedDateTime): Long = Duration.between(now, at.atZone(now.zone)).toMillis()
}
