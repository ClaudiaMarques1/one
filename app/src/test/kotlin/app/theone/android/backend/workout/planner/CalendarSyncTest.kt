package app.theone.android.backend.workout.planner

import app.theone.android.backend.database.settings.FakeSettingsRepository
import app.theone.android.backend.database.workout.FakeDeviceCalendarRepository
import app.theone.android.backend.database.workout.dto.CalendarEvent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class CalendarSyncTest {
    private val today = LocalDate.of(2026, 10, 13)
    private val calendar = FakeDeviceCalendarRepository()
    private val sync = CalendarSync(calendar, FakeSettingsRepository())

    private fun event(key: String, start: LocalDateTime = LocalDate.parse(key).atTime(18, 0), title: String = "Pull day") =
        CalendarEvent(key, title, start)

    private val tuesday = event("2026-10-13")
    private val thursday = event("2026-10-15", title = "Leg day")

    @Test
    fun `syncing twice adds each session once`() = runTest {
        sync.sync(listOf(tuesday, thursday), today)
        sync.sync(listOf(tuesday, thursday), today)

        assertEquals(listOf(tuesday, thursday), calendar.events.values.toList())
    }

    @Test
    fun `a moved session keeps its event and a skipped one loses it`() = runTest {
        sync.sync(listOf(tuesday, thursday), today)
        val moved = event("2026-10-13", start = LocalDateTime.of(2026, 10, 14, 7, 30))

        sync.sync(listOf(moved), today)

        assertEquals(mapOf(1L to moved), calendar.events)
    }

    @Test
    fun `turning sync off removes the coming events and keeps the past ones`() = runTest {
        sync.sync(listOf(tuesday, thursday), today)

        sync.sync(emptyList(), today.plusDays(1))

        assertEquals(listOf(tuesday), calendar.events.values.toList())
    }

    @Test
    fun `nothing happens without calendar access`() = runTest {
        calendar.permission = false

        sync.sync(listOf(tuesday), today)

        assertTrue(calendar.events.isEmpty())
    }

    @Test
    fun `no Google calendar is an error`() = runTest {
        calendar.calendarId = null

        val result = runCatching { sync.sync(listOf(tuesday), today) }

        assertEquals(CalendarSync.NO_CALENDAR, result.exceptionOrNull()?.message)
    }
}
