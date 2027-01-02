package app.theone.android.backend.workout.planner

import app.theone.android.backend.database.settings.FakeSettingsRepository
import app.theone.android.backend.database.settings.dto.WeekStart
import app.theone.android.backend.database.workout.FakeCardioRepository
import app.theone.android.backend.database.workout.FakeDeviceCalendarRepository
import app.theone.android.backend.database.workout.FakeStrengthRepository
import app.theone.android.backend.database.workout.FakeTrainingPlanRepository
import app.theone.android.backend.database.workout.FakeWorkoutTemplateRepository
import app.theone.android.backend.database.workout.dto.CalendarEvent
import app.theone.android.backend.database.workout.dto.CardioActivity
import app.theone.android.backend.database.workout.dto.CardioSession
import app.theone.android.backend.database.workout.dto.DayOverride
import app.theone.android.backend.database.workout.dto.PlanMode
import app.theone.android.backend.database.workout.dto.StrengthSession
import app.theone.android.backend.database.workout.dto.TrainingRoutine
import app.theone.android.backend.database.workout.dto.WeekdaySlot
import app.theone.android.backend.database.workout.dto.WorkoutTemplate
import app.theone.android.testing.MainDispatcherRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

// Today is Tue 13 Oct 2026.
class TrainingPlanViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val today = LocalDate.of(2026, 10, 13)
    private val templates = FakeWorkoutTemplateRepository(
        listOf(
            WorkoutTemplate(id = "push", name = "Push day"),
            WorkoutTemplate(id = "pull", name = "Pull day"),
            WorkoutTemplate(id = "leg", name = "Leg day")
        )
    )
    private var settings = FakeSettingsRepository()
    private var plan = FakeTrainingPlanRepository()
    private var sessions = FakeStrengthRepository()

    private var cardio = FakeCardioRepository()
    private val calendar = FakeDeviceCalendarRepository()
    private val viewModel by lazy {
        TrainingPlanViewModel(settings, plan, templates, sessions, today, cardio, CalendarSync(calendar, settings))
    }

    // week and sheet are WhileSubscribed, so they only reflect the repositories while collected.
    private fun CoroutineScope.collectAll() {
        launch(mainDispatcherRule.testDispatcher) { viewModel.week.collect {} }
        launch(mainDispatcherRule.testDispatcher) { viewModel.sheet.collect {} }
    }

    private val running = PlanOptions.cardioId(CardioActivity.RUNNING)

    private val weekdayRoutine = TrainingRoutine(
        effectiveFrom = "2026-10-05",
        weekdayPlan = mapOf("MONDAY" to WeekdaySlot("push"), "THURSDAY" to WeekdaySlot("leg", "07:30")),
        weeklyTarget = 2
    )

    @Test
    fun `the plan asks for notifications on its coming sessions`() = runTest {
        plan = FakeTrainingPlanRepository(routines = listOf(weekdayRoutine))
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { viewModel.reminders.collect {} }

        val first = viewModel.reminders.value.orEmpty().first()

        // Today is Tuesday 13 October, so the next session is Thursday's leg day at 07:30.
        assertEquals("Leg day at 07:30", first.title)
        assertEquals(LocalDate.of(2026, 10, 15), first.date)
    }

    @Test
    fun `the calendar holds nothing until sync is on`() = runTest {
        plan = FakeTrainingPlanRepository(routines = listOf(weekdayRoutine))
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { viewModel.calendarEvents.collect {} }

        assertEquals(emptyList<CalendarEvent>(), viewModel.calendarEvents.value)
    }

    @Test
    fun `with sync on the calendar gets the coming sessions`() = runTest {
        plan = FakeTrainingPlanRepository(routines = listOf(weekdayRoutine.copy(syncGoogleCalendar = true)))
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { viewModel.calendarEvents.collect {} }

        val first = viewModel.calendarEvents.value.orEmpty().first()

        assertEquals("Leg day", first.title)
        assertEquals(LocalDate.of(2026, 10, 15).atTime(7, 30), first.start)
    }

    @Test
    fun `a day added to the calendar says so`() = runTest {
        plan = FakeTrainingPlanRepository(routines = listOf(weekdayRoutine))
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { viewModel.calendarButton.collect {} }
        viewModel.openDay(LocalDate.of(2026, 10, 15))
        val button = checkNotNull(viewModel.calendarButton.value)
        assertEquals(CalendarButtonState.ADD, button.state)

        viewModel.markAddedToCalendar(button.event)

        assertEquals(CalendarButtonState.ADDED, viewModel.calendarButton.value?.state)
    }

    @Test
    fun `sync can't be turned on without a Google calendar`() = runTest {
        calendar.calendarId = null
        backgroundScope.collectAll()

        viewModel.turnOnCalendarSync()

        assertEquals(CalendarSync.NO_CALENDAR, viewModel.planError.value)
    }

    @Test
    fun `the sheet names the calendar account while sync is on`() = runTest {
        backgroundScope.collectAll()
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { viewModel.calendarAccount.collect {} }
        viewModel.openSheet()
        assertNull(viewModel.calendarAccount.value)

        viewModel.turnOnCalendarSync()

        assertEquals("me@one.test", viewModel.calendarAccount.value)
    }

    @Test
    fun `starting a workout is remembered for the day`() = runTest {
        viewModel.markWorkoutStarted(today)

        assertEquals("2026-10-13", settings.observeWorkoutStartedDate().first())
    }

    @Test
    fun `with no routine the week card is loaded but has nothing to show`() = runTest {
        backgroundScope.collectAll()
        assertTrue(viewModel.week.value.loaded)
        assertFalse(viewModel.week.value.hasRoutine)
    }

    @Test
    fun `the week card counts logged days and planned sessions against the target`() = runTest {
        plan = FakeTrainingPlanRepository(routines = listOf(weekdayRoutine))
        sessions = FakeStrengthRepository(listOf(StrengthSession(id = "s1", date = "2026-10-12")))
        backgroundScope.collectAll()

        val week = viewModel.week.value
        assertEquals(TrainingWeek(done = 1, planned = 1, target = 2), week.week)
        assertEquals("1 of 2 done · 1 more planned", week.note)
        assertEquals("By weekday: Mon Push day, Thu Leg day", week.routineLine)
    }

    @Test
    fun `a saved cardio course counts as a done day`() = runTest {
        plan = FakeTrainingPlanRepository(routines = listOf(weekdayRoutine))
        sessions = FakeStrengthRepository(listOf(StrengthSession(id = "s1", date = "2026-10-12")))
        cardio = FakeCardioRepository(listOf(CardioSession(id = "c1", date = "2026-10-13")))
        backgroundScope.collectAll()

        assertEquals(2, viewModel.week.value.week.done)
    }

    @Test
    fun `a routine day whose template was deleted is a rest day`() = runTest {
        plan = FakeTrainingPlanRepository(
            routines = listOf(weekdayRoutine.copy(weekdayPlan = mapOf("THURSDAY" to WeekdaySlot("deleted"))))
        )
        backgroundScope.collectAll()

        assertEquals(0, viewModel.week.value.week.planned)
        assertEquals("By weekday: no training days", viewModel.week.value.routineLine)
        viewModel.openSheet()
        assertEquals("Your routine has 0 days. Add 2 more to reach it.", viewModel.sheet.value?.targetNote)
    }

    @Test
    fun `toggling the week card stores the expanded state`() = runTest {
        backgroundScope.collectAll()
        viewModel.toggleWeekExpanded()
        assertTrue(settings.storedTrainingWeekExpanded)
        assertTrue(viewModel.week.value.expanded)
    }

    @Test
    fun `a new plan starts empty and saves as a version from today`() = runTest {
        backgroundScope.collectAll()
        viewModel.openSheet()
        assertEquals("Nothing planned yet", viewModel.sheet.value?.nextUp)

        viewModel.setWeekdayTemplate(DayOfWeek.MONDAY, "push")
        viewModel.setWeekdayTime(DayOfWeek.MONDAY, LocalTime.of(7, 30))
        viewModel.changeTarget(-2)
        assertEquals("Your routine has 1 day a week, which matches.", viewModel.sheet.value?.targetNote)

        var saved = false
        viewModel.save { saved = true }

        assertTrue(saved)
        assertNull(viewModel.sheet.value)
        val stored = plan.storedRoutines.single()
        assertEquals("2026-10-13", stored.effectiveFrom)
        assertEquals(mapOf("MONDAY" to WeekdaySlot("push", "07:30")), stored.weekdayPlan)
        assertEquals(1, stored.weeklyTarget)
        assertTrue(viewModel.week.value.hasRoutine)
    }

    @Test
    fun `the sheet opens on the saved routine and shows what's next`() = runTest {
        plan = FakeTrainingPlanRepository(routines = listOf(weekdayRoutine))
        backgroundScope.collectAll()
        viewModel.openSheet()

        val sheet = viewModel.sheet.value!!
        assertEquals(weekdayRoutine, sheet.draft)
        assertEquals("Next: Leg day · Thu 15 Oct at 07:30", sheet.nextUp)
        assertEquals(listOf("leg", "pull", "push"), sheet.options.filter { it.activity == null }.map { it.id })
        assertEquals(CardioActivity.entries, sheet.options.mapNotNull { it.activity })
    }

    @Test
    fun `closing the sheet discards the changes`() = runTest {
        plan = FakeTrainingPlanRepository(routines = listOf(weekdayRoutine))
        backgroundScope.collectAll()
        viewModel.openSheet()
        viewModel.setWeekdayTemplate(DayOfWeek.MONDAY, null)
        viewModel.closeSheet()

        assertNull(viewModel.sheet.value)
        assertEquals(listOf(weekdayRoutine), plan.storedRoutines)
        viewModel.openSheet()
        assertEquals(weekdayRoutine, viewModel.sheet.value?.draft)
    }

    @Test
    fun `switching to a split starts from the weekday plan and the order can be edited`() = runTest {
        plan = FakeTrainingPlanRepository(routines = listOf(weekdayRoutine))
        backgroundScope.collectAll()
        viewModel.openSheet()

        viewModel.setMode(PlanMode.SPLIT)
        var draft = viewModel.sheet.value!!.draft
        assertEquals(listOf("MONDAY", "THURSDAY"), draft.splitDays)
        assertEquals(listOf("push", "leg"), draft.splitOrder)

        viewModel.addSplit() // after "leg" in name order (leg, pull, push) comes "pull"
        viewModel.moveSplitUp(2)
        viewModel.removeSplit(0)
        viewModel.toggleSplitDay(DayOfWeek.FRIDAY)
        viewModel.setSplitTemplate(1, "push")
        draft = viewModel.sheet.value!!.draft
        assertEquals(listOf("pull", "push"), draft.splitOrder)
        assertEquals(listOf("MONDAY", "THURSDAY", "FRIDAY"), draft.splitDays)
    }

    @Test
    fun `the split order is capped at six and keeps at least one`() = runTest {
        backgroundScope.collectAll()
        viewModel.openSheet()
        viewModel.setMode(PlanMode.SPLIT)
        repeat(10) { viewModel.addSplit() }
        assertEquals(MAX_SPLIT, viewModel.sheet.value!!.draft.splitOrder.size)
        assertFalse(viewModel.sheet.value!!.canAddSplit)
        repeat(10) { viewModel.removeSplit(0) }
        assertEquals(1, viewModel.sheet.value!!.draft.splitOrder.size)
    }

    @Test
    fun `saving a changed split counts it from today, an unchanged one keeps its anchor`() = runTest {
        val split = TrainingRoutine(
            effectiveFrom = "2026-10-05",
            mode = PlanMode.SPLIT,
            splitDays = listOf("MONDAY", "THURSDAY"),
            splitOrder = listOf("push", "leg"),
            splitAnchor = "2026-10-05"
        )
        plan = FakeTrainingPlanRepository(routines = listOf(split))
        backgroundScope.collectAll()

        viewModel.openSheet()
        viewModel.changeTarget(1)
        viewModel.save {}
        assertEquals("2026-10-05", plan.storedRoutines.last().splitAnchor)

        viewModel.openSheet()
        viewModel.toggleSplitDay(DayOfWeek.FRIDAY)
        viewModel.save {}
        assertEquals("2026-10-13", plan.storedRoutines.last().splitAnchor)
        // Both saves were today, so the second overwrote the first: one version from 5 Oct, one from today.
        assertEquals(listOf("2026-10-05", "2026-10-13"), plan.storedRoutines.map { it.effectiveFrom })
    }

    @Test
    fun `a new plan can run for some weeks from today`() = runTest {
        backgroundScope.collectAll()
        viewModel.openSheet()
        assertNull(viewModel.sheet.value?.endsOn)

        viewModel.setRunsForWeeks(true)
        assertEquals(8, viewModel.sheet.value?.draft?.weeks)
        repeat(9) { viewModel.changeWeeks(-1) }
        assertEquals(1, viewModel.sheet.value?.draft?.weeks)
        assertEquals(LocalDate.of(2026, 10, 19), viewModel.sheet.value?.endsOn)
        viewModel.save {}

        val saved = plan.storedRoutines.single()
        assertEquals(1, saved.weeks)
        assertEquals(LocalDate.of(2026, 10, 19), TrainingSchedule.endDate(saved))

        viewModel.openSheet()
        repeat(60) { viewModel.changeWeeks(1) }
        assertEquals(MAX_WEEKS, viewModel.sheet.value?.draft?.weeks)
        viewModel.setRunsForWeeks(false)
        viewModel.save {}
        assertNull(plan.storedRoutines.single().weeks)
    }

    @Test
    fun `editing a running plan keeps its end date, and it can't end before today`() = runTest {
        plan = FakeTrainingPlanRepository(routines = listOf(weekdayRoutine.copy(weeks = 3)))
        backgroundScope.collectAll()

        viewModel.openSheet()
        viewModel.changeTarget(1)
        assertEquals(LocalDate.of(2026, 10, 25), viewModel.sheet.value?.endsOn)
        viewModel.save {}
        assertEquals("2026-10-13", plan.storedRoutines.last().effectiveFrom)
        assertEquals(LocalDate.of(2026, 10, 25), TrainingSchedule.endDate(plan.storedRoutines.last()))

        // Today is in its second week.
        viewModel.openSheet()
        repeat(3) { viewModel.changeWeeks(-1) }
        assertEquals(2, viewModel.sheet.value?.minWeeks)
        assertEquals(2, viewModel.sheet.value?.draft?.weeks)
    }

    @Test
    fun `an ended plan says so, and saving it again starts from today`() = runTest {
        val split = TrainingRoutine(
            effectiveFrom = "2026-10-05",
            mode = PlanMode.SPLIT,
            splitDays = listOf("MONDAY", "TUESDAY"),
            splitOrder = listOf("push", "leg"),
            weeks = 1
        )
        plan = FakeTrainingPlanRepository(routines = listOf(split))
        backgroundScope.collectAll()
        assertTrue(viewModel.week.value.ended)
        assertEquals("Plan ended Sun 11 Oct", viewModel.week.value.note)

        viewModel.openSheet()
        viewModel.save {}
        val saved = plan.storedRoutines.last()
        assertEquals(LocalDate.of(2026, 10, 19), TrainingSchedule.endDate(saved))
        assertEquals("2026-10-13", saved.splitAnchor)
        assertFalse(viewModel.week.value.ended)
    }

    @Test
    fun `a split without days is not saved`() = runTest {
        backgroundScope.collectAll()
        viewModel.openSheet()
        viewModel.setMode(PlanMode.SPLIT)
        viewModel.save {}
        assertEquals("Pick at least one training day and one workout for the split.", viewModel.planError.value)
        assertTrue(plan.storedRoutines.isEmpty())
        assertNotNull(viewModel.sheet.value)
    }

    @Test
    fun `a failed save keeps the sheet open and shows the error`() = runTest {
        backgroundScope.collectAll()
        viewModel.openSheet()
        plan.failNext = IllegalStateException("offline")
        var saved = false
        viewModel.save { saved = true }

        assertFalse(saved)
        assertEquals("offline", viewModel.planError.value)
        assertNotNull(viewModel.sheet.value)
        viewModel.clearPlanError()
        assertNull(viewModel.planError.value)
    }

    private fun CoroutineScope.collectDays() {
        launch(mainDispatcherRule.testDispatcher) { viewModel.monthStates.collect {} }
        launch(mainDispatcherRule.testDispatcher) { viewModel.dayEditor.collect {} }
    }

    private fun thu15() = viewModel.dayEditor.value!!.session!!

    @Test
    fun `the month shows planned, missed and skipped days`() = runTest {
        plan = FakeTrainingPlanRepository(
            routines = listOf(weekdayRoutine),
            overrides = listOf(DayOverride("2026-10-22", skipped = true))
        )
        sessions = FakeStrengthRepository(listOf(StrengthSession(id = "s1", date = "2026-10-05")))
        backgroundScope.collectAll()
        backgroundScope.collectDays()

        val states = viewModel.monthStates.value
        // Mon 5 was done (not listed), Thu 8 and Mon 12 missed, Thu 15 on planned, Thu 22 skipped.
        assertNull(states["2026-10-05"])
        assertEquals(DayState.MISSED, states["2026-10-08"])
        assertEquals(DayState.MISSED, states["2026-10-12"])
        assertEquals(DayState.PLANNED, states["2026-10-15"])
        assertEquals(DayState.SKIPPED, states["2026-10-22"])
        assertNull(states["2026-10-14"])
    }

    @Test
    fun `changing a day's workout and time saves one override, and Reset removes it`() = runTest {
        plan = FakeTrainingPlanRepository(routines = listOf(weekdayRoutine))
        backgroundScope.collectAll()
        backgroundScope.collectDays()
        viewModel.openDay(LocalDate.of(2026, 10, 15))

        viewModel.setDayTemplate(thu15(), "pull")
        viewModel.stepDayTime(thu15(), 30)
        assertEquals(listOf(DayOverride("2026-10-15", templateId = "pull", time = "08:00")), plan.storedOverrides)
        assertEquals("Changed for this day only", viewModel.dayEditor.value?.status)

        viewModel.resetDay(thu15())
        assertTrue(plan.storedOverrides.isEmpty())
        assertEquals("From your routine", viewModel.dayEditor.value?.status)
    }

    @Test
    fun `moving a day follows the session, and moving it back clears the change`() = runTest {
        plan = FakeTrainingPlanRepository(routines = listOf(weekdayRoutine))
        backgroundScope.collectAll()
        backgroundScope.collectDays()
        viewModel.openDay(LocalDate.of(2026, 10, 15))

        viewModel.moveDay(thu15(), LocalDate.of(2026, 10, 17))
        assertEquals(LocalDate.of(2026, 10, 17), viewModel.dayEditor.value?.date)
        assertEquals("Moved from Thu 15 Oct", viewModel.dayEditor.value?.status)
        assertEquals("2026-10-17", plan.storedOverrides.single().moveTo)

        viewModel.moveDay(viewModel.dayEditor.value!!.session!!, LocalDate.of(2026, 10, 15))
        assertTrue(plan.storedOverrides.isEmpty())
        assertEquals("From your routine", viewModel.dayEditor.value?.status)
    }

    @Test
    fun `skip and undo leave no override behind`() = runTest {
        plan = FakeTrainingPlanRepository(routines = listOf(weekdayRoutine))
        backgroundScope.collectAll()
        backgroundScope.collectDays()
        viewModel.openDay(LocalDate.of(2026, 10, 15))

        viewModel.skipDay(thu15())
        assertEquals(EditorKind.SKIPPED, viewModel.dayEditor.value?.kind)
        viewModel.undoSkip(thu15())
        assertTrue(plan.storedOverrides.isEmpty())
        assertEquals(EditorKind.PLANNED, viewModel.dayEditor.value?.kind)
    }

    @Test
    fun `plan a workout on a rest day, then remove it`() = runTest {
        plan = FakeTrainingPlanRepository(routines = listOf(weekdayRoutine))
        backgroundScope.collectAll()
        backgroundScope.collectDays()
        val wed = LocalDate.of(2026, 10, 14)
        viewModel.openDay(wed)
        assertEquals(EditorKind.REST, viewModel.dayEditor.value?.kind)

        viewModel.planWorkout(wed)
        val added = viewModel.dayEditor.value!!
        assertEquals("Added for this day only", added.status)
        assertEquals("leg", added.session?.templateId) // first template by name
        assertEquals("Remove", added.resetLabel)

        viewModel.resetDay(added.session!!)
        assertEquals(EditorKind.REST, viewModel.dayEditor.value?.kind)
    }

    @Test
    fun `the Upcoming tab lists the next two weeks and a row toggles the editor`() = runTest {
        plan = FakeTrainingPlanRepository(routines = listOf(weekdayRoutine))
        backgroundScope.collectAll()
        backgroundScope.collectDays()
        viewModel.openSheet()
        viewModel.setTab(PlanTab.UPCOMING)

        val sheet = viewModel.sheet.value!!
        assertEquals(PlanTab.UPCOMING, sheet.tab)
        assertEquals(listOf(15, 19, 22, 26), sheet.upcoming.map { it.day })
        viewModel.toggleUpcomingDay(LocalDate.of(2026, 10, 19))
        assertEquals(LocalDate.of(2026, 10, 19), viewModel.dayEditor.value?.date)
        viewModel.toggleUpcomingDay(LocalDate.of(2026, 10, 19))
        assertNull(viewModel.dayEditor.value)
    }

    @Test
    fun `cardio can be planned on a weekday and shows by its activity`() = runTest {
        backgroundScope.collectAll()
        viewModel.openSheet()
        viewModel.setWeekdayTemplate(DayOfWeek.THURSDAY, running)
        viewModel.save {}

        assertEquals(mapOf("THURSDAY" to WeekdaySlot("cardio:RUNNING")), plan.storedRoutines.single().weekdayPlan)
        assertEquals("By weekday: Thu Running", viewModel.week.value.routineLine)
        viewModel.openSheet()
        assertEquals("Next: Running · Thu 15 Oct at 18:00", viewModel.sheet.value?.nextUp)
        assertEquals(1, viewModel.week.value.week.planned)
    }

    @Test
    fun `a split mixes templates and cardio, and adding a workout keeps to the templates`() = runTest {
        plan = FakeTrainingPlanRepository(routines = listOf(weekdayRoutine))
        backgroundScope.collectAll()
        viewModel.openSheet()
        viewModel.setMode(PlanMode.SPLIT)
        viewModel.setSplitTemplate(1, running)
        viewModel.addSplit()
        assertEquals(listOf("push", running, "leg"), viewModel.sheet.value?.draft?.splitOrder)
    }

    @Test
    fun `without templates cardio can still be planned`() = runTest {
        val cardioOnly = TrainingPlanViewModel(settings, plan, FakeWorkoutTemplateRepository(), sessions, today, cardio)
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { cardioOnly.sheet.collect {} }
        cardioOnly.openSheet()
        cardioOnly.setMode(PlanMode.SPLIT)

        val sheet = cardioOnly.sheet.value!!
        assertFalse(sheet.hasTemplates)
        assertEquals(listOf(running), sheet.draft.splitOrder)
    }

    @Test
    fun `a day can be changed to cardio for once`() = runTest {
        plan = FakeTrainingPlanRepository(routines = listOf(weekdayRoutine))
        backgroundScope.collectAll()
        backgroundScope.collectDays()
        viewModel.openDay(LocalDate.of(2026, 10, 15))
        viewModel.setDayTemplate(thu15(), PlanOptions.cardioId(CardioActivity.CYCLING))

        assertEquals("cardio:CYCLING", plan.storedOverrides.single().templateId)
        assertEquals("Changed for this day only", viewModel.dayEditor.value?.status)
    }

    @Test
    fun `the weekday rows follow the week start setting`() = runTest {
        settings = FakeSettingsRepository(weekStart = WeekStart.SUNDAY)
        backgroundScope.collectAll()
        viewModel.openSheet()
        assertEquals(DayOfWeek.SUNDAY, viewModel.sheet.value?.weekDays?.first())
    }
}
