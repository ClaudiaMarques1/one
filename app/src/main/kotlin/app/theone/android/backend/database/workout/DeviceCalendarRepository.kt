package app.theone.android.backend.database.workout

import app.theone.android.backend.database.workout.dto.CalendarEvent

/** The phone's calendars (#101). The app uses [AndroidCalendarRepository]; tests use an in-memory fake. */
interface DeviceCalendarRepository {
    /** Whether calendar access has been given. The calls below need it, except [saveFile]. */
    fun hasPermission(): Boolean

    /** The Google calendar events go into, or null when the phone has none. */
    suspend fun googleCalendarId(): Long?

    /** Returns the new event's id. */
    suspend fun insert(calendarId: Long, event: CalendarEvent): Long

    suspend fun update(eventId: Long, event: CalendarEvent)

    suspend fun delete(eventId: Long)

    /** Writes [text] to the document the user picked, for the `.ics` file. */
    suspend fun saveFile(uri: String, text: String)
}
