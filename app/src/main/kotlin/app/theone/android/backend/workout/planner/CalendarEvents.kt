package app.theone.android.backend.workout.planner

import app.theone.android.backend.database.workout.dto.CalendarEvent
import app.theone.android.backend.database.workout.dto.WorkoutTemplate
import java.time.format.DateTimeFormatter

/** Planned sessions as calendar events, and the `.ics` file for one of them (#101). */
object CalendarEvents {
    private val STAMP = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")

    fun of(session: PlannedSession, names: Map<String, String>, templates: List<WorkoutTemplate>): CalendarEvent = CalendarEvent(
        key = session.sourceDate.toString(),
        title = names[session.templateId] ?: "Workout",
        start = session.date.atTime(session.time),
        description = templates.firstOrNull { it.id == session.templateId }?.exercises.orEmpty().joinToString("\n") {
            "${it.name}: ${it.sets.size} ${if (it.sets.size == 1) "set" else "sets"}"
        }
    )

    /** Times carry no zone, so the calendar reading the file takes them as local. */
    fun ics(event: CalendarEvent): String = listOf(
        "BEGIN:VCALENDAR",
        "VERSION:2.0",
        "PRODID:-//One//Training plan//EN",
        "BEGIN:VEVENT",
        "UID:${event.key}@one.app",
        "DTSTAMP:${event.start.format(STAMP)}",
        "DTSTART:${event.start.format(STAMP)}",
        "DTEND:${event.start.plusMinutes(event.minutes).format(STAMP)}",
        "SUMMARY:${escape(event.title)}",
        "DESCRIPTION:${escape(event.description)}",
        "END:VEVENT",
        "END:VCALENDAR"
    ).joinToString("\r\n", postfix = "\r\n")

    private fun escape(text: String) = text.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace("\n", "\\n")
}
