package app.theone.android.backend.diary.cycle

import app.theone.android.backend.database.diary.dto.CycleSettings
import app.theone.android.backend.database.diary.dto.PeriodLog
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// The cycle copy from design_handoff_cycle_tracking - English, like DashboardText.

private val shortDate = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)
private val dayMonth = DateTimeFormatter.ofPattern("d MMMM", Locale.ENGLISH)

/** Settings > Diary row summary (1e). */
fun cycleSummary(settings: CycleSettings): String = "Cycle tracking: ${if (settings.enabled) "On" else "Off"}"

/** "28 days" on the 1f stepper. */
fun cycleLengthText(length: Int): String = if (length == 1) "1 day" else "$length days"

/** 1f `Last period started`: "8 October", or "–" before any start. */
fun lastStartText(start: LocalDate?): String = start?.format(dayMonth) ?: "–"

/** 4b header: "Day 3 of 28", or null (hidden) when no start is logged on or before the entry date. */
fun journalCycleDayText(periods: List<PeriodLog>, date: LocalDate, cycleLength: Int): String? =
    cycleDay(periods, date)?.let { "Day $it of $cycleLength" }

/** 6a summary card: the two lines about today. */
data class CycleSummaryText(val title: String, val detail: String)

fun CycleCalendar.summaryText(): CycleSummaryText {
    val day = periodDay(today)
    val cycle = cycleDay(today)
    val title = when {
        day != null && cycle != null -> "Period day ${day.index} · cycle day $cycle"
        cycle != null -> "Cycle day $cycle"
        else -> "No period logged yet"
    }
    val detail = nextStart?.let { "Next period expected around ${it.format(shortDate)}" } ?: "Tap a day and choose Period started"
    return CycleSummaryText(title, detail)
}

/** What the day sheet's Cycle card offers for one date (6a "Cycle card in the day sheet"). */
enum class CycleDayAction { START, REMOVE, END, NONE, FUTURE }

data class CycleDayText(val status: String, val action: CycleDayAction, val startLabel: String)

fun CycleCalendar.dayText(date: LocalDate): CycleDayText {
    val day = periodDay(date)
    val future = date.isAfter(today)
    val cycle = cycleDay(date)
    val status = when {
        day != null -> "Period day ${day.index} · started ${day.start.format(shortDate)}"
        future -> when {
            isPredicted(date) -> "Period expected"
            cycle != null -> "Cycle day $cycle (predicted)"
            else -> "No prediction yet"
        }
        cycle != null -> "Cycle day $cycle"
        else -> "No period logged"
    }
    val action = when {
        future -> CycleDayAction.FUTURE
        day == null -> CycleDayAction.START
        day.isFirst -> CycleDayAction.REMOVE
        day.canEnd -> CycleDayAction.END
        else -> CycleDayAction.NONE
    }
    val startLabel = if (date == today) "Period started today" else "Period started this day"
    return CycleDayText(status, action, startLabel)
}

/** The note under the disabled start button on a future day. */
fun futureDayNote(cycleLength: Int): String =
    "You can log a start on today or an earlier day. Predictions use your typical cycle length of ${cycleLengthText(cycleLength)}."
