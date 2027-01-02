package app.theone.android.backend.database.workout.dto

import java.time.LocalDateTime

/** A planned session as a calendar event (#101). [key] is the date the routine put it on, so a move keeps it. */
data class CalendarEvent(
    val key: String,
    val title: String,
    val start: LocalDateTime,
    val minutes: Long = 60,
    val description: String = ""
)

/** An event the app put in the phone's calendar: its row, the day it is on and what was last written. */
data class SyncedEvent(val eventId: Long, val date: String, val content: Int)

/** A calendar the app can write to, and the Google account it belongs to. */
data class GoogleCalendar(val id: Long, val account: String)
