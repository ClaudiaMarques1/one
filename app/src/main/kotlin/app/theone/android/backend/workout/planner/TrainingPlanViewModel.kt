package app.theone.android.backend.workout.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.theone.android.backend.database.settings.SettingsRepository
import app.theone.android.backend.database.workout.CardioRepository
import app.theone.android.backend.database.workout.StrengthRepository
import app.theone.android.backend.database.workout.TrainingPlanRepository
import app.theone.android.backend.database.workout.WorkoutTemplateRepository
import app.theone.android.backend.database.workout.dao.FirestoreCardioRepository
import app.theone.android.backend.database.workout.dao.FirestoreStrengthRepository
import app.theone.android.backend.database.workout.dao.FirestoreTrainingPlanRepository
import app.theone.android.backend.database.workout.dao.FirestoreWorkoutTemplateRepository
import app.theone.android.backend.database.workout.dto.CalendarEvent
import app.theone.android.backend.database.workout.dto.DEFAULT_TRAINING_TIME
import app.theone.android.backend.database.workout.dto.DayOverride
import app.theone.android.backend.database.workout.dto.PlanMode
import app.theone.android.backend.database.workout.dto.ReminderOffset
import app.theone.android.backend.database.workout.dto.TrainingRoutine
import app.theone.android.backend.database.workout.dto.WeekdaySlot
import app.theone.android.backend.database.workout.dto.WorkoutTemplate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/** Calendar's "Training this week" card (5a section 3). */
data class TrainingWeekUi(
    val loaded: Boolean = false,
    val hasRoutine: Boolean = false,
    val week: TrainingWeek = TrainingWeek(),
    val note: String = "",
    val routineLine: String = "",
    /** The plan has run its weeks (#95); [note] says when. */
    val ended: Boolean = false,
    val expanded: Boolean = false
)

/** The open 4a sheet: the routine being edited (not saved until Save plan) and what the sheet shows about it. */
data class PlanSheetUi(
    val draft: TrainingRoutine,
    val options: List<PlanOption>,
    val weekDays: List<DayOfWeek>,
    val nextUp: String,
    val targetNote: String,
    /** The routine has fewer days than the target - the note shows in the accent colour. */
    val targetShort: Boolean,
    /** The last day of the plan as edited, or null when it runs forever (#95). */
    val endsOn: LocalDate? = null,
    /** The fewest weeks that don't end the plan before today. */
    val minWeeks: Int = 1,
    val saving: Boolean = false,
    val tab: PlanTab = PlanTab.ROUTINE,
    val upcoming: List<UpcomingRow> = emptyList()
) {
    val canAddSplit: Boolean get() = draft.splitOrder.size < MAX_SPLIT && options.isNotEmpty()

    /** Cardio can be planned without any template; the sheet then says how to add strength days. */
    val hasTemplates: Boolean get() = options.any { it.activity == null }
}

const val MAX_SPLIT = 6
const val MAX_WEEKS = 52

/** What "Weeks" starts on when the plan ran forever until now. */
private const val DEFAULT_WEEKS = 8

/** What the plan looks like right now, from the stored routine versions, overrides, templates and logged workouts. */
private data class PlanData(
    val routine: TrainingRoutine?,
    val routines: List<TrainingRoutine>,
    val overrides: List<DayOverride>,
    val templates: List<WorkoutTemplate>,
    val loggedDates: Set<LocalDate>,
    val firstDayOfWeek: DayOfWeek
) {
    val options: List<PlanOption> = PlanOptions.build(templates)
    val names: Map<String, String> = options.associate { it.id to it.name }

    fun sessions(from: LocalDate, to: LocalDate): List<PlannedSession> =
        TrainingSchedule.build(routines, overrides, from, to, options.first().id, names.keys)

    /** When the current plan ended, or null while it still runs (#95). */
    fun endedOn(today: LocalDate): LocalDate? = routine?.let(TrainingSchedule::endDate)?.takeIf { it < today }

    /** Where a saved length counts from: a plan that is running its weeks keeps its start, any other starts [today]. */
    fun weeksStart(today: LocalDate): LocalDate {
        val current = routine?.takeIf { it.weeks != null && endedOn(today) == null } ?: return today
        return runCatching { LocalDate.parse(current.weeksAnchor.ifBlank { current.effectiveFrom }) }.getOrDefault(today)
    }

    fun minWeeks(today: LocalDate): Int = (ChronoUnit.DAYS.between(weeksStart(today), today) / 7).toInt() + 1

    fun routineOn(date: LocalDate): TrainingRoutine? = routines.lastOrNull { it.effectiveFrom <= date.toString() }
}

enum class PlanTab { ROUTINE, UPCOMING }

enum class CalendarButtonState { ADD, ADDED, IN_CALENDAR }

data class CalendarButtonUi(val event: CalendarEvent, val state: CalendarButtonState)

/**
 * The training plan for Calendar's week card and the 4a Training plan sheet (#76). Built through
 * `trainingPlanViewModel()` in workout/planner/frontend, which passes the DataStore settings.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TrainingPlanViewModel(
    private val settingsRepository: SettingsRepository,
    private val repository: TrainingPlanRepository = FirestoreTrainingPlanRepository(),
    private val templateRepository: WorkoutTemplateRepository = FirestoreWorkoutTemplateRepository(),
    // Done = a workout logged that day, the same source Calendar uses.
    private val strengthRepository: StrengthRepository = FirestoreStrengthRepository(),
    private val today: LocalDate = LocalDate.now(),
    private val cardioRepository: CardioRepository = FirestoreCardioRepository(),
    private val calendarSync: CalendarSync? = null
) : ViewModel() {
    private val _planError = MutableStateFlow<String?>(null)
    val planError: StateFlow<String?> = _planError

    // The month Calendar shows (#78): its past days need their overrides too (skipped vs missed).
    private val visibleMonth = MutableStateFlow(YearMonth.from(today))

    private val plan = combine(
        repository.observeRoutines(),
        // Moves stay within a week, so overrides from a week before the range can still land in it.
        visibleMonth
            .map { minOf(it.atDay(1), today).minusDays(7).toString() }
            .distinctUntilChanged()
            .flatMapLatest { repository.observeOverrides(it) },
        templateRepository.observeTemplates(),
        // A saved cardio course makes its day done too (#85).
        combine(
            strengthRepository.observeSessions().map { list -> list.map { it.date } },
            cardioRepository.observeSessions().map { list -> list.map { it.date } }
        ) { strength, cardio ->
            (strength + cardio).mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.toSet()
        },
        settingsRepository.observeWeekStart()
    ) { routines, overrides, templates, logged, weekStart ->
        PlanData(
            routine = routines.lastOrNull { it.effectiveFrom <= today.toString() },
            routines = routines,
            overrides = overrides,
            templates = templates.sortedBy { it.name.lowercase() },
            loggedDates = logged,
            firstDayOfWeek = weekStart.dayOfWeek
        )
    }.catch { e -> _planError.value = e.message }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val week: StateFlow<TrainingWeekUi> = combine(plan, settingsRepository.observeTrainingWeekExpanded()) { data, expanded ->
        val routine = data?.routine
        if (data == null || routine == null) {
            TrainingWeekUi(loaded = data != null, expanded = expanded)
        } else {
            val start = today.with(TemporalAdjusters.previousOrSame(data.firstDayOfWeek))
            val endedOn = data.endedOn(today)
            val week = TrainingPlanText.week(
                data.sessions(start, start.plusDays(6)),
                data.loggedDates,
                today,
                data.firstDayOfWeek,
                routine.weeklyTarget
            )
            TrainingWeekUi(
                loaded = true,
                hasRoutine = true,
                week = week,
                note = endedOn?.let(TrainingPlanText::endedNote) ?: TrainingPlanText.weekNote(week),
                ended = endedOn != null,
                routineLine = TrainingPlanText.routineLine(routine, data.names, data.firstDayOfWeek),
                expanded = expanded
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TrainingWeekUi())

    /** Home (#82): this week's day states, its counts and the next session. Null until the plan has loaded. */
    val snapshot: StateFlow<PlanSnapshot?> = plan.map { data ->
        if (data == null) return@map null
        val start = today.with(TemporalAdjusters.previousOrSame(data.firstDayOfWeek))
        PlanSnapshots.build(
            sessions = data.sessions(minOf(start, today), maxOf(start.plusDays(6), today.plusDays(UPCOMING_DAYS))),
            loggedDates = data.loggedDates,
            templates = data.templates,
            today = today,
            firstDayOfWeek = data.firstDayOfWeek,
            target = data.routine?.takeIf { data.endedOn(today) == null }?.weeklyTarget ?: 0
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** The notifications the plan asks for (#101). Null until it has loaded, so nothing is cancelled before then. */
    val reminders: StateFlow<List<WorkoutReminder>?> = plan.map { data ->
        if (data == null) return@map null
        WorkoutReminders.build(
            sessions = data.sessions(today, today.plusDays(REMINDER_DAYS)),
            routineOn = data::routineOn,
            loggedDates = data.loggedDates,
            names = data.names
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** The coming sessions the phone's calendar should hold; empty while sync is off (#101). Null until loaded. */
    val calendarEvents: StateFlow<List<CalendarEvent>?> = plan.map { data ->
        if (data == null) return@map null
        if (data.routine?.syncGoogleCalendar != true) return@map emptyList()
        data.sessions(today, today.plusDays(REMINDER_DAYS))
            .filter { !it.skipped }
            .map { CalendarEvents.of(it, data.names, data.templates) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun syncCalendar(events: List<CalendarEvent>) {
        val sync = calendarSync ?: return
        viewModelScope.launch {
            runCatching { sync.sync(events, LocalDate.now()) }.onFailure { _planError.value = it.message }
        }
    }

    fun markAddedToCalendar(event: CalendarEvent) {
        viewModelScope.launch {
            runCatching { settingsRepository.addToAddedToCalendar(event.addedKey) }.onFailure { _planError.value = it.message }
        }
    }

    /** Writes the `.ics` file for [event] to the document the user picked. */
    fun saveCalendarFile(uri: String, event: CalendarEvent) {
        val calendar = calendarSync?.calendar ?: return
        viewModelScope.launch {
            runCatching { calendar.saveFile(uri, CalendarEvents.ics(event)) }
                .onSuccess { markAddedToCalendar(event) }
                .onFailure { _planError.value = it.message }
        }
    }

    /** 4a's switch, once calendar access is given. Takes effect on Save plan. */
    fun turnOnCalendarSync() {
        val calendar = calendarSync?.calendar ?: return
        viewModelScope.launch {
            runCatching { checkNotNull(calendar.googleCalendar()) { CalendarSync.NO_CALENDAR } }
                .onSuccess { edit { it.copy(syncGoogleCalendar = true) } }
                .onFailure { _planError.value = it.message }
        }
    }

    fun turnOffCalendarSync() = edit { it.copy(syncGoogleCalendar = false) }

    fun calendarAccessRefused() {
        _planError.value = "Calendar access is needed to add your sessions."
    }

    // A moved or re-timed session is a different event to add again.
    private val CalendarEvent.addedKey: String get() = "$key|$start|$title"

    /** A workout or course was started: today's nudge is not needed. */
    fun markWorkoutStarted(date: LocalDate = LocalDate.now()) {
        // Not [today]: the app can stay open past midnight.
        viewModelScope.launch {
            runCatching { settingsRepository.setWorkoutStartedDate(date.toString()) }.onFailure { _planError.value = it.message }
        }
    }

    /** Planned / missed / skipped days of the visible month, keyed `yyyy-MM-dd` like Calendar's cells (5a grid). */
    val monthStates: StateFlow<Map<String, DayState>> = combine(plan, visibleMonth) { data, month ->
        if (data == null || data.routines.isEmpty()) return@combine emptyMap()
        val sessions = data.sessions(month.atDay(1), month.atEndOfMonth())
        (1..month.lengthOfMonth()).map { month.atDay(it) }.mapNotNull { date ->
            val state = TrainingSchedule.dayState(date, today, sessions.filter { it.date == date }, date in data.loggedDates)
            if (state == DayState.PLANNED || state == DayState.MISSED || state == DayState.SKIPPED) date.toString() to state else null
        }.toMap()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // The day open in the editor - the 5a day sheet's date, or the expanded 4a Upcoming row.
    private val editorDate = MutableStateFlow<LocalDate?>(null)

    val dayEditor: StateFlow<DayEditorUi?> = combine(editorDate, plan) { date, data ->
        if (date == null || data == null) return@combine null
        // The week (moves) plus two weeks after (skip note's next-up).
        val from = date.minusDays(7)
        DayEditor.build(
            date = date,
            today = today,
            sessions = data.sessions(from, date.plusDays(UPCOMING_DAYS + 7)),
            overrides = data.overrides,
            names = data.names,
            loggedDates = data.loggedDates,
            firstDayOfWeek = data.firstDayOfWeek,
            isSplit = data.routineOn(date)?.mode == PlanMode.SPLIT
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** The open day's calendar button, or null when the day has no session to add. */
    val calendarButton: StateFlow<CalendarButtonUi?> = combine(
        dayEditor,
        plan,
        settingsRepository.observeAddedToCalendar()
    ) { editor, data, added ->
        val session = editor?.session
        if (data == null || session == null || editor.kind != EditorKind.PLANNED) return@combine null
        val event = CalendarEvents.of(session, data.names, data.templates)
        val state = when {
            data.routine?.syncGoogleCalendar == true -> CalendarButtonState.IN_CALENDAR
            event.addedKey in added -> CalendarButtonState.ADDED
            else -> CalendarButtonState.ADD
        }
        CalendarButtonUi(event, state)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** The editor's workout chips: templates by name, then cardio. */
    val options: StateFlow<List<PlanOption>> = plan.map { it?.options.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val draft = MutableStateFlow<TrainingRoutine?>(null)
    private val saving = MutableStateFlow(false)
    private val tab = MutableStateFlow(PlanTab.ROUTINE)

    /** The account whose calendar sync writes to, shown under the switch; null while it is off. */
    val calendarAccount: StateFlow<String?> = draft.map { it?.syncGoogleCalendar == true }.distinctUntilChanged().map { on ->
        val calendar = calendarSync?.calendar
        if (on && calendar?.hasPermission() == true) runCatching { calendar.googleCalendar()?.account }.getOrNull() else null
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val sheet: StateFlow<PlanSheetUi?> = combine(draft, plan, saving, tab) { routine, data, isSaving, openTab ->
        if (routine == null || data == null) return@combine null
        val ids = data.names.keys
        val days = TrainingPlanText.trainingDays(routine, ids)
        val coming = data.sessions(today, today.plusDays(UPCOMING_DAYS))
        val next = coming.firstOrNull { !it.skipped && it.date !in data.loggedDates }
        PlanSheetUi(
            tab = openTab,
            upcoming = DayEditor.upcoming(coming, data.names, today, UPCOMING_DAYS + 1),
            draft = routine,
            options = data.options,
            weekDays = TrainingPlanText.weekDays(data.firstDayOfWeek),
            nextUp = TrainingPlanText.nextUpLine(next, data.names),
            targetNote = TrainingPlanText.targetNote(days, routine.weeklyTarget),
            targetShort = days < routine.weeklyTarget,
            endsOn = TrainingSchedule.endDate(routine.copy(weeksAnchor = data.weeksStart(today).toString())),
            minWeeks = data.minWeeks(today),
            saving = isSaving
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun toggleWeekExpanded() {
        viewModelScope.launch {
            runCatching { settingsRepository.setTrainingWeekExpanded(!week.value.expanded) }
                .onFailure { _planError.value = it.message }
        }
    }

    /** Opens 4a on the current routine, or a new weekday routine with nothing planned yet. */
    fun openSheet() {
        tab.value = PlanTab.ROUTINE
        editorDate.value = null
        draft.value = plan.value?.routine ?: TrainingRoutine()
    }

    /** Closes 4a without saving (scrim tap, back). Day changes made in Upcoming are already saved. */
    fun closeSheet() {
        draft.value = null
        editorDate.value = null
    }

    fun setTab(newTab: PlanTab) {
        tab.value = newTab
        editorDate.value = null
    }

    // region Day editor (#78) - one-off changes, saved straight away as overrides on the session's original date.

    /** Calendar tells the planner which month it shows, so that month's day states and overrides load. */
    fun showMonth(month: YearMonth) {
        visibleMonth.value = month
    }

    /** Opens [date] in the editor (5a day sheet), or toggles it in 4a Upcoming. */
    fun openDay(date: LocalDate) {
        editorDate.value = date
    }

    fun toggleUpcomingDay(date: LocalDate) {
        editorDate.value = if (editorDate.value == date) null else date
    }

    fun closeDay() {
        editorDate.value = null
    }

    fun setDayTemplate(session: PlannedSession, templateId: String) = changeDay(session.sourceDate) { it.copy(templateId = templateId) }

    fun stepDayTime(session: PlannedSession, minutes: Int) = setDayTime(session, DayEditor.stepTime(session.time, minutes))

    fun setDayTime(session: PlannedSession, time: LocalTime) =
        changeDay(session.sourceDate) { it.copy(time = DayEditor.stepTime(time, 0).toString()) }

    /** Moves the session to [to] in the same week; moving it back to its own day clears the move. The editor follows. */
    fun moveDay(session: PlannedSession, to: LocalDate) {
        changeDay(session.sourceDate) { it.copy(moveTo = to.takeIf { day -> day != session.sourceDate }?.toString()) }
        editorDate.value = to
    }

    fun skipDay(session: PlannedSession) = changeDay(session.sourceDate) { it.copy(skipped = true) }

    fun undoSkip(session: PlannedSession) = changeDay(session.sourceDate) { it.copy(skipped = false) }

    /** Reset (or Remove for an added workout): drops the day's change; the editor goes back to the original day. */
    fun resetDay(session: PlannedSession) {
        editorDate.value = session.sourceDate
        viewModelScope.launch {
            runCatching { repository.deleteOverride(session.sourceDate.toString()) }.onFailure { _planError.value = it.message }
        }
    }

    /** "Plan a workout" on a rest day: the first option (a template if there is one) at 18:00 until changed. */
    fun planWorkout(date: LocalDate) = changeDay(date) { it.copy(added = true) }

    private fun changeDay(sourceDate: LocalDate, change: (DayOverride) -> DayOverride) {
        val key = sourceDate.toString()
        val existing = plan.value?.overrides?.firstOrNull { it.sourceDate == key } ?: DayOverride(sourceDate = key)
        val updated = change(existing)
        val nothingLeft = updated.templateId == null && updated.time == null && updated.moveTo == null && !updated.skipped && !updated.added
        viewModelScope.launch {
            runCatching {
                if (nothingLeft) repository.deleteOverride(key) else repository.saveOverride(updated)
            }.onFailure { _planError.value = it.message }
        }
    }

    // endregion

    fun setMode(mode: PlanMode) = edit { r ->
        if (mode == PlanMode.SPLIT && r.splitOrder.isEmpty()) {
            // Start the split from the weekday plan, so switching over doesn't begin from nothing.
            val days = TrainingPlanText.weekDays(DayOfWeek.MONDAY).filter { it.name in r.weekdayPlan }
            val order = days.mapNotNull { r.weekdayPlan[it.name]?.templateId }.distinct().take(MAX_SPLIT)
            r.copy(
                mode = mode,
                splitDays = r.splitDays.ifEmpty { days.map { it.name } },
                splitOrder = order.ifEmpty { listOfNotNull(plan.value?.options?.firstOrNull()?.id) }
            )
        } else {
            r.copy(mode = mode)
        }
    }

    /** Weekday mode: [templateId] null makes [day] a rest day. */
    fun setWeekdayTemplate(day: DayOfWeek, templateId: String?) = edit { r ->
        val plan = r.weekdayPlan.toMutableMap()
        if (templateId == null) {
            plan.remove(day.name)
        } else {
            plan[day.name] = WeekdaySlot(templateId, r.weekdayPlan[day.name]?.time ?: DEFAULT_TRAINING_TIME)
        }
        r.copy(weekdayPlan = plan)
    }

    fun setWeekdayTime(day: DayOfWeek, time: LocalTime) = edit { r ->
        val slot = r.weekdayPlan[day.name] ?: return@edit r
        r.copy(weekdayPlan = r.weekdayPlan + (day.name to slot.copy(time = time.toString())))
    }

    fun toggleSplitDay(day: DayOfWeek) = edit { r ->
        r.copy(splitDays = if (day.name in r.splitDays) r.splitDays - day.name else r.splitDays + day.name)
    }

    fun setSplitTemplate(index: Int, templateId: String) = edit { r ->
        if (index !in r.splitOrder.indices) r else r.copy(splitOrder = r.splitOrder.toMutableList().also { it[index] = templateId })
    }

    fun moveSplitUp(index: Int) = edit { r ->
        if (index !in 1..r.splitOrder.lastIndex) {
            r
        } else {
            val order = r.splitOrder.toMutableList()
            order[index - 1] = r.splitOrder[index]
            order[index] = r.splitOrder[index - 1]
            r.copy(splitOrder = order)
        }
    }

    fun removeSplit(index: Int) = edit { r ->
        if (r.splitOrder.size < 2 || index !in r.splitOrder.indices) {
            r
        } else {
            r.copy(
                splitOrder = r.splitOrder.filterIndexed {
                        i,
                        _ ->
                    i != index
                }
            )
        }
    }

    /**
     * Adds the template after the last one in the list (wrapping), up to [MAX_SPLIT]. Cardio is only added by
     * itself when there are no templates; otherwise the user picks it in the row.
     */
    fun addSplit() = edit { r ->
        val ids = templateIds().ifEmpty { plan.value?.options?.map { it.id }.orEmpty() }
        if (r.splitOrder.size >= MAX_SPLIT || ids.isEmpty()) return@edit r
        val after = ids.indexOf(r.splitOrder.lastOrNull())
        r.copy(splitOrder = r.splitOrder + ids[(after + 1) % ids.size])
    }

    fun setSplitTime(time: LocalTime) = edit { it.copy(splitTime = time.toString()) }

    fun changeTarget(delta: Int) = edit { it.copy(weeklyTarget = (it.weeklyTarget + delta).coerceIn(1, 7)) }

    fun setReminder(offset: ReminderOffset) = edit { it.copy(reminder = offset) }

    fun setNudge(on: Boolean) = edit { it.copy(nudgeIfNotStarted = on) }

    /** "Runs for": forever, or a number of weeks - the ones the plan already had, else [DEFAULT_WEEKS] (#95). */
    fun setRunsForWeeks(on: Boolean) = edit { r ->
        if (on) r.copy(weeks = allowedWeeks(r.weeks ?: plan.value?.routine?.weeks ?: DEFAULT_WEEKS)) else r.copy(weeks = null)
    }

    fun changeWeeks(delta: Int) = edit { r -> r.copy(weeks = r.weeks?.let { allowedWeeks(it + delta) }) }

    private fun allowedWeeks(weeks: Int): Int = weeks.coerceIn(plan.value?.minWeeks(today) ?: 1, MAX_WEEKS)

    /**
     * Save plan: a new routine version from today (same-day saves overwrite), then [onSaved]. A changed split
     * starts counting from today; an unchanged one keeps its anchor so the order carries on. A length in weeks keeps
     * its start the same way, until the plan has ended.
     */
    fun save(onSaved: () -> Unit) {
        val edited = draft.value ?: return
        if (edited.mode == PlanMode.SPLIT && (edited.splitDays.isEmpty() || edited.splitOrder.isEmpty())) {
            _planError.value = "Pick at least one training day and one workout for the split."
            return
        }
        val current = plan.value?.takeIf { it.endedOn(today) == null }?.routine
        val previous = current?.takeIf {
            it.mode == PlanMode.SPLIT && it.splitDays.toSet() == edited.splitDays.toSet() && it.splitOrder == edited.splitOrder
        }
        val routine = edited.copy(
            effectiveFrom = today.toString(),
            splitAnchor = when {
                edited.mode != PlanMode.SPLIT -> ""
                previous != null -> previous.splitAnchor.ifBlank { previous.effectiveFrom }
                else -> today.toString()
            },
            weeksAnchor = if (edited.weeks == null) "" else (plan.value?.weeksStart(today) ?: today).toString()
        )
        viewModelScope.launch {
            saving.value = true
            runCatching { repository.saveRoutine(routine) }
                .onSuccess {
                    draft.value = null
                    onSaved()
                }
                .onFailure { _planError.value = it.message }
            saving.value = false
        }
    }

    fun clearPlanError() {
        _planError.value = null
    }

    private fun templateIds(): List<String> = plan.value?.templates?.map { it.id }.orEmpty()

    private fun edit(change: (TrainingRoutine) -> TrainingRoutine) {
        draft.value = draft.value?.let(change)
    }

    private companion object {
        /** 4a's "Next:" looks two weeks ahead, like the Upcoming tab. */
        const val UPCOMING_DAYS = 13L

        /** How far ahead reminders are set; opening the app moves the window on. */
        const val REMINDER_DAYS = 27L
    }
}
