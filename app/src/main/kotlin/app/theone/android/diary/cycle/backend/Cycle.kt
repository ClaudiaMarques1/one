package app.theone.android.diary.cycle.backend

import app.theone.android.backend.database.diary.dto.DEFAULT_PERIOD_LENGTH
import app.theone.android.backend.database.diary.dto.MIN_CYCLE_LENGTH
import app.theone.android.backend.database.diary.dto.PeriodFlow
import app.theone.android.backend.database.diary.dto.PeriodLog
import java.time.LocalDate
import java.time.temporal.ChronoUnit

// Menstrual cycle tracking (#91, design_handoff_cycle_tracking). The predictions are a simple average -
// not a medical or fertility feature, so nothing here should be worded as one.

/** How many predicted starts the Calendar shows after the last logged one. */
private const val PREDICTED_STARTS = 3

/** A new start replaces any start within this many days after it (6a "Period started"). */
private const val REPLACED_DAYS = 4

fun nextCycleLength(length: Int): Int = (length + 1).coerceAtLeast(MIN_CYCLE_LENGTH)

fun previousCycleLength(length: Int): Int = (length - 1).coerceAtLeast(MIN_CYCLE_LENGTH)

/** What the journal's Cycle block (4b) saves with an entry. */
data class CycleEntry(val flow: PeriodFlow? = null, val symptoms: List<String> = emptyList())

/** The journal's Symptoms chips (4b), in display order. */
val CYCLE_SYMPTOMS = listOf("Cramps", "Bloating", "Headache", "Back pain", "Tender breasts", "Tired", "Cravings", "Acne")

/** Where a logged day sits in its period: day [index] (1-based) of [length], started on [start]. */
data class PeriodDay(val start: LocalDate, val index: Int, val length: Int) {
    val isFirst: Boolean get() = index == 1

    /** "Period ended this day" can shorten the period on any day but its first and last. */
    val canEnd: Boolean get() = index in 2 until length
}

/**
 * The cycle as the Calendar shows it, worked out once per change from the logged periods.
 * [periodDays] are logged days up to today; [predicted] are the rest of the current period after today
 * and the next [PREDICTED_STARTS] periods after the latest start on or before today.
 */
class CycleCalendar(periods: List<PeriodLog>, val cycleLength: Int, val today: LocalDate) {
    private val starts: List<PeriodLog> = periods.filter { it.startDate != null }.sortedBy { it.start }
    val periodDays: Map<LocalDate, PeriodDay>
    val predicted: Set<LocalDate>

    /** The latest start on or before today - what the next prediction counts from. */
    val lastStart: LocalDate? = starts.mapNotNull { it.startDate }.lastOrNull { !it.isAfter(today) }

    /** Around when the next period is expected, if one has been logged. */
    val nextStart: LocalDate? = lastStart?.plusDays(cycleLength.toLong())

    init {
        val days = mutableMapOf<LocalDate, PeriodDay>()
        val ahead = mutableSetOf<LocalDate>()
        // Later starts win where two periods overlap, as in the mock.
        starts.forEach { log ->
            val start = log.startDate ?: return@forEach
            val length = log.lengthDays.coerceAtLeast(1)
            for (i in 0 until length) {
                val day = start.plusDays(i.toLong())
                if (day.isAfter(today)) ahead += day else days[day] = PeriodDay(start, i + 1, length)
            }
        }
        lastStart?.let { last ->
            for (n in 1..PREDICTED_STARTS) {
                val start = last.plusDays(cycleLength.toLong() * n)
                for (i in 0 until DEFAULT_PERIOD_LENGTH) {
                    val day = start.plusDays(i.toLong())
                    if (day.isAfter(today)) ahead += day
                }
            }
        }
        periodDays = days
        predicted = ahead - days.keys
    }

    fun periodDay(date: LocalDate): PeriodDay? = periodDays[date]

    fun isPredicted(date: LocalDate): Boolean = date in predicted

    /** Day of the cycle on [date], counted from the latest start on or before it; null before any start. */
    fun cycleDay(date: LocalDate): Int? = cycleDay(starts, date)
}

private val PeriodLog.startDate: LocalDate? get() = runCatching { LocalDate.parse(start) }.getOrNull()

/** Day of the cycle on [date] (1 = a start day), from the latest start on or before it; null if there is none. */
fun cycleDay(periods: List<PeriodLog>, date: LocalDate): Int? {
    val start = periods.mapNotNull { it.startDate }.filter { !it.isAfter(date) }.maxOrNull() ?: return null
    return ChronoUnit.DAYS.between(start, date).toInt() + 1
}

/** The latest logged start (Settings > Diary `Last period started`). */
fun lastPeriodStart(periods: List<PeriodLog>): LocalDate? = periods.mapNotNull { it.startDate }.maxOrNull()

/** The starts a new start on [date] replaces: any in the [REPLACED_DAYS] days after it. */
fun startsReplacedBy(periods: List<PeriodLog>, date: LocalDate): List<String> = periods.mapNotNull { log ->
    val start = log.startDate ?: return@mapNotNull null
    log.start.takeIf { start.isAfter(date) && !start.isAfter(date.plusDays(REPLACED_DAYS.toLong())) }
}

/**
 * 4b: saving an entry with a flow other than None, on a date whose day before had no flow, starts a period
 * on that date - unless the date is already inside a logged period (e.g. one started from the Calendar).
 */
fun startsPeriod(flow: PeriodFlow?, previousDayFlow: PeriodFlow?, periods: List<PeriodLog>, date: LocalDate): Boolean {
    if (flow == null || !flow.isBleeding) return false
    if (previousDayFlow?.isBleeding == true) return false
    return periods.none { log ->
        val start = log.startDate ?: return@none false
        !date.isBefore(start) && date.isBefore(start.plusDays(log.lengthDays.coerceAtLeast(1).toLong()))
    }
}
