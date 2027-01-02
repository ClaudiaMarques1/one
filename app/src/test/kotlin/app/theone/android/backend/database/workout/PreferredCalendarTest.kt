package app.theone.android.backend.database.workout

import app.theone.android.backend.database.workout.dto.GoogleCalendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PreferredCalendarTest {
    private val work = GoogleCalendar(1, "work@one.test")
    private val own = GoogleCalendar(2, "me@one.test")

    @Test
    fun `the signed-in account's calendar wins over an earlier one`() {
        assertEquals(own, preferredCalendar(listOf(work, own), "Me@one.test"))
    }

    @Test
    fun `without a matching account the first calendar is used`() {
        assertEquals(work, preferredCalendar(listOf(work, own), "other@one.test"))
        assertEquals(work, preferredCalendar(listOf(work, own), null))
    }

    @Test
    fun `no calendar gives none`() {
        assertNull(preferredCalendar(emptyList(), "me@one.test"))
    }
}
