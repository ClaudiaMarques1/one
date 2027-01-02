package app.theone.android.backend.database.workout

import app.theone.android.backend.database.workout.dto.CalendarEvent
import app.theone.android.backend.database.workout.dto.GoogleCalendar

/** In-memory [DeviceCalendarRepository]: [events] by id, as a calendar would hold them. */
class FakeDeviceCalendarRepository(var permission: Boolean = true, var calendarId: Long? = 1) : DeviceCalendarRepository {
    val events = mutableMapOf<Long, CalendarEvent>()
    private var nextId = 0L

    override fun hasPermission() = permission

    override suspend fun googleCalendar() = calendarId?.let { GoogleCalendar(it, "me@one.test") }

    override suspend fun insert(calendarId: Long, event: CalendarEvent): Long {
        events[++nextId] = event
        return nextId
    }

    override suspend fun update(eventId: Long, event: CalendarEvent) {
        events[eventId] = event
    }

    override suspend fun delete(eventId: Long) {
        events.remove(eventId)
    }

    override suspend fun saveFile(uri: String, text: String) = Unit
}
