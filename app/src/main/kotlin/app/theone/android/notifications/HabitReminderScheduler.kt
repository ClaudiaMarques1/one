package app.theone.android.notifications

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.core.app.NotificationManagerCompat
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.await
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/**
 * Schedules/cancels daily habit reminder notifications via WorkManager. Each (habitId, reminderId)
 * pair maps to one unique periodic work request, so re-scheduling with new data simply replaces it.
 */
object HabitReminderScheduler {
    private fun workName(habitId: String, reminderId: String) = "habit_reminder_$habitId:$reminderId"

    // Before per-time reminders, work was keyed by part of the day.
    private val legacyParts = listOf("MORNING", "AFTERNOON", "EVENING", "NIGHT")

    private fun legacyWorkName(habitId: String, part: String) = "habit_reminder_${habitId}_$part"

    fun schedule(
        context: Context,
        habitId: String,
        reminderId: String,
        habitName: String,
        goalName: String,
        timeOfDayLabel: String,
        hour: Int,
        minute: Int
    ) {
        val data = Data.Builder()
            .putString(HabitReminderWorker.KEY_HABIT_NAME, habitName)
            .putString(HabitReminderWorker.KEY_GOAL_NAME, goalName)
            .putString(HabitReminderWorker.KEY_TIME_OF_DAY_LABEL, timeOfDayLabel)
            .putInt(HabitReminderWorker.KEY_NOTIFICATION_ID, workName(habitId, reminderId).hashCode())
            .build()

        val request = PeriodicWorkRequestBuilder<HabitReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(computeInitialDelayMillis(hour, minute), TimeUnit.MILLISECONDS)
            .setInputData(data)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            workName(habitId, reminderId),
            ExistingPeriodicWorkPolicy.REPLACE,
            request
        )
    }

    fun cancel(context: Context, habitId: String, reminderId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(workName(habitId, reminderId))
    }

    /** Cancels any reminder scheduled for [habitId] under the old per-part-of-day work names. */
    fun cancelLegacy(context: Context, habitId: String) {
        val workManager = WorkManager.getInstance(context)
        legacyParts.forEach { workManager.cancelUniqueWork(legacyWorkName(habitId, it)) }
    }

    // WorkManager tags all work with its worker's class name, so this also finds reminders set by older versions.
    private val workTag: String = HabitReminderWorker::class.java.name

    /** Whether any habit reminder is waiting to fire. */
    suspend fun anyScheduled(context: Context): Boolean =
        WorkManager.getInstance(context).getWorkInfosByTagFlow(workTag).first().any { !it.state.isFinished }

    /** Sign-out (#155): cancels every reminder, deletes their habit and goal names, and removes the ones already showing. */
    suspend fun removeAll(context: Context) {
        val workManager = WorkManager.getInstance(context)
        workManager.cancelAllWorkByTag(workTag).await()
        workManager.pruneWork().await()
        NotificationManagerCompat.from(context).cancelAll()
    }

    /**
     * Empties the log file of WorkManager's database: SQLite leaves deleted rows, so habit names, in there until it is
     * overwritten (seen in #155). Call after [removeAll].
     */
    suspend fun eraseDeleted(context: Context) = withContext(Dispatchers.IO) {
        val file = File(context.noBackupFilesDir, "androidx.work.workdb")
        val flags = SQLiteDatabase.OPEN_READWRITE or SQLiteDatabase.ENABLE_WRITE_AHEAD_LOGGING
        SQLiteDatabase.openDatabase(file.path, null, flags).use { database ->
            database.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { it.moveToFirst() }
        }
        Unit
    }

    // ZonedDateTime keeps the wall-clock time across DST changes, as Calendar did.
    internal fun computeInitialDelayMillis(hour: Int, minute: Int, now: ZonedDateTime = ZonedDateTime.now()): Long {
        val todayAtTime = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
        val target = if (todayAtTime.isAfter(now)) todayAtTime else todayAtTime.plusDays(1)
        return Duration.between(now, target).toMillis()
    }
}
