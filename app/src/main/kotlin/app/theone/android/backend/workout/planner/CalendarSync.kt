package app.theone.android.backend.workout.planner

import app.theone.android.backend.database.settings.SettingsRepository
import app.theone.android.backend.database.workout.DeviceCalendarRepository
import app.theone.android.backend.database.workout.dto.CalendarEvent
import app.theone.android.backend.database.workout.dto.SyncedEvent
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

// One sync at a time, whoever asks: two at once would add the same session twice.
private val syncing = Mutex()

/** Keeps the phone's Google calendar in step with the plan (#101). */
class CalendarSync(val calendar: DeviceCalendarRepository, private val settings: SettingsRepository) {
    /**
     * Makes the calendar hold [events], the coming sessions: adds the new, rewrites the changed and removes the app's
     * others from [today] on. Days before [today] stay as they are. An empty list removes the coming ones.
     */
    suspend fun sync(events: List<CalendarEvent>, today: LocalDate) = syncing.withLock {
        val synced = settings.observeSyncedEvents().first().toMutableMap()
        if (events.isEmpty() && synced.isEmpty()) return@withLock
        if (!calendar.hasPermission()) return@withLock
        val wanted = events.associateBy { it.key }
        synced.keys.filter { it !in wanted }.forEach { key ->
            val event = synced.getValue(key)
            if (event.date >= today.toString()) calendar.delete(event.eventId)
            synced.remove(key)
            settings.setSyncedEvents(synced.toMap())
        }
        if (wanted.isEmpty()) return@withLock
        val calendarId = checkNotNull(calendar.googleCalendar()) { NO_CALENDAR }.id
        wanted.forEach { (key, event) ->
            val existing = synced[key]
            val content = event.hashCode()
            if (existing?.content == content) return@forEach
            val id = if (existing == null) {
                calendar.insert(calendarId, event)
            } else {
                calendar.update(existing.eventId, event)
                existing.eventId
            }
            synced[key] = SyncedEvent(id, event.start.toLocalDate().toString(), content)
            // Saved as it goes, so a sync that fails halfway doesn't add the same sessions again.
            settings.setSyncedEvents(synced.toMap())
        }
    }

    companion object {
        const val NO_CALENDAR = "No Google calendar found on this phone."
    }
}
