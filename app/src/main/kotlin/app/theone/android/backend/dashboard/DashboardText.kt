package app.theone.android.backend.dashboard

import app.theone.android.backend.database.diary.dto.DiaryEntry
import app.theone.android.backend.database.diary.dto.effectiveSoreness
import app.theone.android.backend.database.diary.dto.minuteOfDay
import app.theone.android.backend.database.settings.dto.EnergyUnit
import app.theone.android.backend.database.settings.dto.WeightUnit
import app.theone.android.backend.diary.goals.CheckItem
import app.theone.android.backend.diary.goals.GoalToday
import app.theone.android.backend.meals.SlotMeals
import app.theone.android.backend.workout.planner.DayState
import app.theone.android.backend.workout.planner.PlanDay
import app.theone.android.backend.workout.planner.PlannedSession
import app.theone.android.backend.workout.planner.TrainingWeek
import app.theone.android.backend.workout.sessions.PersonalBest
import java.text.NumberFormat
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

// Home dashboard (#82, handover 3a): everything the cards say, kept pure (no clock, no Android) so it can be
// unit-tested. The composables only render these.

/** Calorie ring: [left] kcal to go, below zero past the target (#133); [progress] 0..1 (full once over). */
data class CalorieRing(val left: Int, val progress: Float)

/** How a day looks in the week strip. MISSED and SKIPPED days show as rest - the strip has four looks. */
enum class WeekCellLook { DONE, TODAY_PLANNED, PLANNED, REST }

data class WeekCell(val letter: String, val isToday: Boolean, val look: WeekCellLook)

/** The Goals card: up to [MAX_HABITS] habits and tasks (none once all are done), and how many of all of today's are [done]. */
data class GoalRows(val items: List<CheckItem> = emptyList(), val done: Int = 0, val total: Int = 0)

const val MAX_HABITS = 3

object DashboardText {
    private val grouping: NumberFormat = NumberFormat.getIntegerInstance(Locale.UK)
    private val dayMonth = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ENGLISH)
    private val shortDay = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)
    private val shortMonth = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)
    private val dayShortMonth = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)

    fun kcal(value: Int, energy: EnergyUnit = EnergyUnit.KCAL): String = grouping.format(energy.fromKcal(value))

    /** `Good morning, Claudia`: morning before 12:00, afternoon until 18:00. First word of the name; none if blank. */
    fun greeting(time: LocalTime, displayName: String): String {
        val part = when {
            time.hour < 12 -> "morning"
            time.hour < 18 -> "afternoon"
            else -> "evening"
        }
        val first = displayName.trim().split(Regex("\\s+")).firstOrNull().orEmpty()
        return if (first.isEmpty()) "Good $part" else "Good $part, $first"
    }

    /** `Wednesday 25 November · Training day` - the suffix only with a workout planned today. */
    fun dateLine(today: LocalDate, plannedToday: Boolean): String =
        today.format(dayMonth) + if (plannedToday) " · Training day" else ""

    fun ring(eatenKcal: Int, targetKcal: Int): CalorieRing {
        val progress = if (targetKcal <= 0) 1f else (eatenKcal.toFloat() / targetKcal).coerceIn(0f, 1f)
        return CalorieRing(left = targetKcal - eatenKcal, progress = progress)
    }

    /** `1,480 of 2,500 kcal eaten`. */
    fun eatenLine(eatenKcal: Int, targetKcal: Int, energy: EnergyUnit = EnergyUnit.KCAL): String =
        "${kcal(eatenKcal, energy)} of ${kcal(targetKcal, energy)} ${energy.label} eaten"

    /** `Target +200 kcal on training days`, or null on a rest day or when training adds nothing. */
    fun trainingNote(
        isTrainingDay: Boolean,
        trainingKcal: Int,
        restKcal: Int,
        energy: EnergyUnit = EnergyUnit.KCAL
    ): String? {
        val bump = trainingKcal - restKcal
        return if (isTrainingDay && bump > 0) "Target +${kcal(bump, energy)} ${energy.label} on training days" else null
    }

    /** `5 of 8 glasses` (`1 of 8 glasses` reads fine too - it's of the goal). */
    fun waterLine(glasses: Int, goal: Int): String = "$glasses of $goal glasses"

    /** `22–28 Nov`; across months `29 Nov – 5 Dec`. */
    fun weekRange(start: LocalDate): String {
        val end = start.plusDays(6)
        return if (start.month == end.month) {
            "${start.dayOfMonth}–${end.dayOfMonth} ${end.format(shortMonth)}"
        } else {
            "${start.dayOfMonth} ${start.format(shortMonth)} – ${end.dayOfMonth} ${end.format(shortMonth)}"
        }
    }

    fun weekCells(days: List<PlanDay>, today: LocalDate): List<WeekCell> = days.map { day ->
        val isToday = day.date == today
        val look = when (day.state) {
            DayState.DONE -> WeekCellLook.DONE
            DayState.PLANNED -> if (isToday) WeekCellLook.TODAY_PLANNED else WeekCellLook.PLANNED
            DayState.MISSED, DayState.SKIPPED, DayState.REST -> WeekCellLook.REST
        }
        WeekCell(day.date.dayOfWeek.name.take(1), isToday, look)
    }

    /** `2 / 4`: done against everything this week - done plus still planned. */
    fun workoutsStat(week: TrainingWeek): String = "${week.done} / ${week.done + week.planned}"

    /** `7.1 h`: average sleep of Diary entries dated [from]..[to]; `–` with none. */
    fun avgSleep(entries: List<DiaryEntry>, from: LocalDate, to: LocalDate): String {
        val hours = entries.filter { entry -> entry.localDate()?.let { it in from..to } == true }.map { it.sleepHours }
        if (hours.isEmpty()) return "–"
        return String.format(Locale.UK, "%.1f h", hours.average())
    }

    /** `Bench press 72.5 kg × 5 on Tuesday` (whole kilos without `.0`). */
    fun newBest(best: PersonalBest, unit: WeightUnit = WeightUnit.KG): String {
        val day = best.date.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }
        return "${best.exercise} ${unit.format(best.weightKg)} ${unit.label} × ${best.reps} on $day"
    }

    /** `Up next · 18:00` today, `Up next · Fri` on a later day. */
    fun upNextLabel(session: PlannedSession, today: LocalDate, is24Hour: Boolean = true): String =
        if (session.date == today) {
            "Up next · " + session.time.format(DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm a", Locale.ENGLISH))
        } else {
            "Up next · " + session.date.format(shortDay)
        }

    /** `5 exercises · about 55 min`; the duration only when known. */
    fun upNextDetail(exerciseCount: Int, lastMinutes: Long?): String {
        val exercises = if (exerciseCount == 1) "1 exercise" else "$exerciseCount exercises"
        return if (lastMinutes != null && lastMinutes > 0) "$exercises · about $lastMinutes min" else exercises
    }

    /** `2 of 4 logged. Lunch is next.` - a slot counts once a meal in it is ticked eaten. */
    fun mealsLine(slots: List<SlotMeals>): String {
        val logged = slots.count { slot -> slot.meals.any { it.eaten } }
        val next = slots.firstOrNull { slot -> slot.meals.none { it.eaten } }
        val head = "$logged of ${slots.size} logged."
        return if (next == null) head else "$head ${next.slot.label} is next."
    }

    /** `Yesterday 💪 · Energy 7/10 · Sore shoulders` from the latest entry; `No entries yet` with none. */
    fun diaryLine(entries: List<DiaryEntry>, today: LocalDate): String {
        val latest = entries.maxWithOrNull(compareBy({ it.date }, { it.createdAt })) ?: return "No entries yet"
        val day = when (val date = latest.localDate()) {
            null -> latest.date
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            else -> date.format(dayShortMonth)
        }
        val head = if (latest.mood.isBlank()) day else "$day ${latest.mood}"
        val parts = mutableListOf(head, "Energy ${latest.energyLevel}/10")
        val sore = latest.effectiveSoreness.entries.sortedByDescending { it.value }.map { it.key }
        if (sore.isNotEmpty()) parts += "Sore " + sore.take(2).joinToString(", ")
        return parts.joinToString(" · ")
    }

    /**
     * Today's habits and tasks across goals: by time, then habits without a time, then tasks. Shows [MAX_HABITS] at once and moves
     * on when all of them are done, so a done row stays in place and can be undone.
     * No rows are left once everything is done: the card then says so.
     */
    fun goalRows(goals: List<GoalToday>): GoalRows {
        val items = goals.sortedBy { it.goal.createdAt }
            .flatMap { it.items }
            .filter { it.today }
            .sortedWith(compareBy({ it.task }, { it.time?.minuteOfDay ?: Int.MAX_VALUE }))
        val pages = items.chunked(MAX_HABITS)
        val page = pages.firstOrNull { rows -> rows.any { !it.done } } ?: emptyList()
        return GoalRows(page, done = items.count { it.done }, total = items.size)
    }

    private fun DiaryEntry.localDate(): LocalDate? =
        try {
            LocalDate.parse(date)
        } catch (e: DateTimeParseException) {
            null
        }
}
