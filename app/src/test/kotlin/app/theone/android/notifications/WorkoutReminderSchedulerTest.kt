package app.theone.android.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

class WorkoutReminderSchedulerTest {
    private val now = ZonedDateTime.of(LocalDateTime.of(2026, 10, 13, 12, 0), ZoneId.of("Europe/London"))

    @Test
    fun `the delay runs from now, and a past time has none left`() {
        assertEquals(3_600_000L, WorkoutReminderScheduler.delayMillis(LocalDateTime.of(2026, 10, 13, 13, 0), now))
        assertTrue(WorkoutReminderScheduler.delayMillis(LocalDateTime.of(2026, 10, 13, 11, 0), now) < 0)
    }
}
