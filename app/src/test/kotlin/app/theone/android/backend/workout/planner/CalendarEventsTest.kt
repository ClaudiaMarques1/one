package app.theone.android.backend.workout.planner

import app.theone.android.backend.database.workout.dto.TemplateExercise
import app.theone.android.backend.database.workout.dto.TemplateSet
import app.theone.android.backend.database.workout.dto.WorkoutTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class CalendarEventsTest {
    private val day = LocalDate.of(2026, 10, 13)
    private val template = WorkoutTemplate(
        id = "pull",
        name = "Pull day",
        exercises = listOf(
            TemplateExercise("Rows, cable", listOf(TemplateSet(8), TemplateSet(8))),
            TemplateExercise("Curl", listOf(TemplateSet(10)))
        )
    )
    private val event = CalendarEvents.of(
        PlannedSession(day, day, "pull", LocalTime.of(18, 0)),
        mapOf("pull" to "Pull day"),
        listOf(template)
    )

    @Test
    fun `an event carries the name, time and exercises`() {
        assertEquals("Pull day", event.title)
        assertEquals(day.atTime(18, 0), event.start)
        assertEquals("Rows, cable: 2 sets\nCurl: 1 set", event.description)
    }

    @Test
    fun `the file holds an hour-long event with its text escaped`() {
        val file = CalendarEvents.ics(event)

        assertTrue(file.contains("DTSTART:20261013T180000\r\n"))
        assertTrue(file.contains("DTEND:20261013T190000\r\n"))
        assertTrue(file.contains("DESCRIPTION:Rows\\, cable: 2 sets\\nCurl: 1 set\r\n"))
    }
}
