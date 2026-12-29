package app.theone.android.backend.database.diary.dto

// The shape of a habit's reminders in Firestore: sorted, tagged, and older ones brought up to date.

/** Minutes past midnight, the sort key for a habit's reminder rows. */
val HabitReminder.minuteOfDay: Int get() = hour * 60 + minute

fun List<HabitReminder>.sortedByTime(): List<HabitReminder> = sortedBy { it.minuteOfDay }

/**
 * Habits saved before per-time reminders had one reminder per part of the day (keyed by
 * `timeOfDay`, minute 0) and no ids. Those become one reminder per `timesOfDay` entry - the saved
 * one if present, else that part's start hour with the reminder off - with a stable
 * `legacy-<PART>` id. Current data passes through, sorted by time.
 */
fun Habit.withMigratedReminders(): Habit {
    if (reminders.isNotEmpty() && reminders.all { it.id.isNotEmpty() }) {
        return copy(reminders = reminders.sortedByTime())
    }
    val migrated = timesOfDay.mapNotNull { tod ->
        val part = TimeOfDay.entries.find { it.name == tod } ?: return@mapNotNull null
        val saved = reminders.find { it.timeOfDay == tod }
        (saved ?: HabitReminder(hour = part.startHour, minute = 0, enabled = false))
            .copy(id = "legacy-$tod", timeOfDay = tod)
    }
    return copy(reminders = migrated.sortedByTime())
}

/** The shape written to Firestore: reminders sorted, each tagged with its part of the day, and `timesOfDay` derived. */
fun Habit.forSave(): Habit {
    val tagged = reminders.sortedByTime().map { it.copy(timeOfDay = partOf(it.hour).name) }
    return copy(reminders = tagged, timesOfDay = tagged.map { it.timeOfDay }.distinct())
}
