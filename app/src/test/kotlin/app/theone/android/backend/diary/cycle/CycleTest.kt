package app.theone.android.backend.diary.cycle

import app.theone.android.backend.database.diary.dto.PeriodFlow
import app.theone.android.backend.database.diary.dto.PeriodLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CycleTest {
    private val today = LocalDate.of(2026, 10, 10)

    private fun period(start: String, length: Int = 5) = PeriodLog(start = start, lengthDays = length)

    private fun date(value: String) = LocalDate.parse(value)

    @Test
    fun `cycle length steps by one day, from one day up with no upper limit`() {
        assertEquals(29, nextCycleLength(28))
        assertEquals(91, nextCycleLength(90))
        assertEquals(27, previousCycleLength(28))
        assertEquals(1, previousCycleLength(1))
    }

    @Test
    fun `cycle day counts from the latest start on or before the date`() {
        val periods = listOf(period("2026-09-10"), period("2026-10-08"))

        assertEquals(3, cycleDay(periods, today))
        assertEquals(1, cycleDay(periods, date("2026-10-08")))
        assertEquals(28, cycleDay(periods, date("2026-10-07")))
        assertNull(cycleDay(periods, date("2026-09-01")))
    }

    @Test
    fun `logged days run up to today, the rest of the period and the next three are predicted`() {
        val cycle = CycleCalendar(listOf(period("2026-10-08")), cycleLength = 28, today = today)

        assertEquals(setOf("2026-10-08", "2026-10-09", "2026-10-10"), cycle.periodDays.keys.map { it.toString() }.toSet())
        assertEquals(PeriodDay(date("2026-10-08"), 3, 5), cycle.periodDay(today))
        assertTrue(cycle.isPredicted(date("2026-10-11")))
        assertTrue(cycle.isPredicted(date("2026-10-12")))
        assertFalse(cycle.isPredicted(date("2026-10-13")))
        // Next starts: 5 Nov, 3 Dec, 31 Dec - five days each.
        assertTrue(cycle.isPredicted(date("2026-11-05")))
        assertTrue(cycle.isPredicted(date("2026-11-09")))
        assertFalse(cycle.isPredicted(date("2026-11-10")))
        assertTrue(cycle.isPredicted(date("2026-12-31")))
        assertFalse(cycle.isPredicted(date("2027-01-28")))
        assertEquals(date("2026-11-05"), cycle.nextStart)
    }

    @Test
    fun `a shortened period ends on its new last day`() {
        val cycle = CycleCalendar(listOf(period("2026-09-10", length = 3)), cycleLength = 28, today = today)

        assertEquals(PeriodDay(date("2026-09-10"), 3, 3), cycle.periodDay(date("2026-09-12")))
        assertNull(cycle.periodDay(date("2026-09-13")))
    }

    @Test
    fun `nothing logged means no days and no prediction`() {
        val cycle = CycleCalendar(emptyList(), cycleLength = 28, today = today)

        assertTrue(cycle.periodDays.isEmpty())
        assertTrue(cycle.predicted.isEmpty())
        assertNull(cycle.lastStart)
    }

    @Test
    fun `end is offered between the first and last day only`() {
        assertFalse(PeriodDay(today, 1, 5).canEnd)
        assertTrue(PeriodDay(today, 2, 5).canEnd)
        assertTrue(PeriodDay(today, 4, 5).canEnd)
        assertFalse(PeriodDay(today, 5, 5).canEnd)
    }

    @Test
    fun `a new start replaces starts in the next four days only`() {
        val periods = listOf(period("2026-10-01"), period("2026-10-03"), period("2026-10-05"), period("2026-10-06"))

        assertEquals(listOf("2026-10-03", "2026-10-05"), startsReplacedBy(periods, date("2026-10-01")))
    }

    @Test
    fun `a flow starts a period only after a day without one and outside a logged period`() {
        val periods = listOf(period("2026-10-01"))

        assertTrue(startsPeriod(PeriodFlow.LIGHT, null, periods, date("2026-10-10")))
        assertTrue(startsPeriod(PeriodFlow.SPOTTING, PeriodFlow.NONE, periods, date("2026-10-10")))
        assertFalse(startsPeriod(PeriodFlow.MEDIUM, PeriodFlow.LIGHT, periods, date("2026-10-10")))
        assertFalse(startsPeriod(PeriodFlow.NONE, null, periods, date("2026-10-10")))
        assertFalse(startsPeriod(null, null, periods, date("2026-10-10")))
        assertFalse(startsPeriod(PeriodFlow.HEAVY, null, periods, date("2026-10-03")))
        assertTrue(startsPeriod(PeriodFlow.HEAVY, null, periods, date("2026-10-06")))
    }

    @Test
    fun `the last start is the latest one logged`() {
        assertEquals(date("2026-10-08"), lastPeriodStart(listOf(period("2026-09-10"), period("2026-10-08"))))
        assertNull(lastPeriodStart(emptyList()))
    }
}
