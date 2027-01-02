package app.theone.android.backend.database.workout.dao

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.CalendarContract.Calendars
import android.provider.CalendarContract.Events
import androidx.core.content.ContextCompat
import app.theone.android.backend.database.FirebaseModule
import app.theone.android.backend.database.workout.DeviceCalendarRepository
import app.theone.android.backend.database.workout.dto.CalendarEvent
import app.theone.android.backend.database.workout.dto.GoogleCalendar
import app.theone.android.backend.database.workout.preferredCalendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.ZoneId

/** [DeviceCalendarRepository] on Android's calendar provider: the Google app syncs what is written here. */
class AndroidCalendarRepository(
    context: Context,
    private val signedInEmail: () -> String? = { FirebaseModule.auth.currentUser?.email }
) : DeviceCalendarRepository {
    private val context = context.applicationContext
    private val resolver get() = context.contentResolver

    override fun hasPermission(): Boolean = listOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
        .all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

    override suspend fun googleCalendar(): GoogleCalendar? = withContext(Dispatchers.IO) {
        val calendars = resolver.query(
            Calendars.CONTENT_URI,
            arrayOf(Calendars._ID, Calendars.ACCOUNT_NAME),
            "${Calendars.ACCOUNT_TYPE} = ? AND ${Calendars.CALENDAR_ACCESS_LEVEL} >= ?",
            arrayOf("com.google", Calendars.CAL_ACCESS_CONTRIBUTOR.toString()),
            // An account's own calendar first, before shared ones it may write to.
            "${Calendars.IS_PRIMARY} DESC, ${Calendars._ID} ASC"
        )?.use { cursor ->
            generateSequence { cursor.takeIf { it.moveToNext() } }
                .map { GoogleCalendar(it.getLong(0), it.getString(1).orEmpty()) }
                .toList()
        }
        preferredCalendar(calendars.orEmpty(), signedInEmail())
    }

    override suspend fun insert(calendarId: Long, event: CalendarEvent): Long = withContext(Dispatchers.IO) {
        val values = values(event).apply { put(Events.CALENDAR_ID, calendarId) }
        val uri = checkNotNull(resolver.insert(Events.CONTENT_URI, values)) { "Couldn't add to the calendar." }
        ContentUris.parseId(uri)
    }

    override suspend fun update(eventId: Long, event: CalendarEvent) {
        withContext(Dispatchers.IO) { resolver.update(eventUri(eventId), values(event), null, null) }
    }

    override suspend fun delete(eventId: Long) {
        withContext(Dispatchers.IO) { resolver.delete(eventUri(eventId), null, null) }
    }

    override suspend fun saveFile(uri: String, text: String) {
        withContext(Dispatchers.IO) {
            checkNotNull(resolver.openOutputStream(Uri.parse(uri))) { "Couldn't save the file." }
                .use { it.write(text.toByteArray()) }
        }
    }

    private fun eventUri(eventId: Long) = ContentUris.withAppendedId(Events.CONTENT_URI, eventId)

    private fun values(event: CalendarEvent) = ContentValues().apply {
        val start = event.start.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        put(Events.TITLE, event.title)
        put(Events.DESCRIPTION, event.description)
        put(Events.DTSTART, start)
        put(Events.DTEND, start + event.minutes * 60_000)
        put(Events.EVENT_TIMEZONE, ZoneId.systemDefault().id)
    }
}
