package app.theone.android.diary.cycle.backend

import app.theone.android.backend.database.diary.dto.CycleSettings
import app.theone.android.backend.database.diary.dto.PeriodLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class CycleTextTest {
    private val today = LocalDate.of(2026, 10, 10) // a Saturday
    private val periods = listOf(PeriodLog(start = "2026-10-08"))
    private val cycle = CycleCalendar(periods, cycleLength = 28, today = today)

    @Test
    fun `settings copy`() {
        assertEquals("Cycle tracking: Off", cycleSummary(CycleSettings()))
        assertEquals("Cycle tracking: On", cycleSummary(CycleSettings(enabled = true)))
        assertEquals("28 days", cycleLengthText(28))
        assertEquals("1 day", cycleLengthText(1))
        assertEquals("90 days", cycleLengthText(90))
        assertEquals("8 October", lastStartText(LocalDate.of(2026, 10, 8)))
        assertEquals("–", lastStartText(null))
    }

    @Test
    fun `journal header counts the day of the cycle, hidden without a start`() {
        assertEquals("Day 3 of 28", journalCycleDayText(periods, today, 28))
        assertNull(journalCycleDayText(periods, LocalDate.of(2026, 10, 1), 28))
    }

    @Test
    fun `summary during a period, later in the cycle, and with nothing logged`() {
        assertEquals(CycleSummaryText("Period day 3 · cycle day 3", "Next period expected around Thu 5 Nov"), cycle.summaryText())
        assertEquals("Cycle day 14", CycleCalendar(periods, 28, LocalDate.of(2026, 10, 21)).summaryText().title)
        assertEquals(
            CycleSummaryText("No period logged yet", "Tap a day and choose Period started"),
            CycleCalendar(emptyList(), 28, today).summaryText()
        )
    }

    @Test
    fun `day sheet status and action per day`() {
        assertEquals(
            CycleDayText("Period day 1 · started Thu 8 Oct", CycleDayAction.REMOVE, "Period started this day"),
            cycle.dayText(LocalDate.of(2026, 10, 8))
        )
        assertEquals(CycleDayAction.END, cycle.dayText(LocalDate.of(2026, 10, 9)).action)
        assertEquals("Period day 3 · started Thu 8 Oct", cycle.dayText(today).status)
        assertEquals("Period started today", cycle.dayText(today).startLabel)

        val future = cycle.dayText(LocalDate.of(2026, 10, 11))
        assertEquals("Period expected", future.status)
        assertEquals(CycleDayAction.FUTURE, future.action)
        assertEquals("Cycle day 27 (predicted)", cycle.dayText(LocalDate.of(2026, 11, 3)).status)

        val past = cycle.dayText(LocalDate.of(2026, 10, 1))
        assertEquals(CycleDayText("No period logged", CycleDayAction.START, "Period started this day"), past)
        assertEquals("No prediction yet", CycleCalendar(emptyList(), 28, today).dayText(LocalDate.of(2026, 10, 20)).status)
    }
}
