package app.theone.android.frontend.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.theone.android.backend.calendar.CalendarDateKeys
import app.theone.android.backend.calendar.CalendarView
import app.theone.android.backend.calendar.CalendarViewModel
import app.theone.android.backend.calendar.DayActivity
import app.theone.android.backend.database.diary.dto.DiaryEntry
import app.theone.android.backend.database.meals.dto.PlannedMeal
import app.theone.android.backend.database.workout.dto.StrengthExercise
import app.theone.android.backend.database.workout.dto.StrengthSession
import app.theone.android.backend.database.workout.dto.StrengthSet
import app.theone.android.backend.diary.cycle.CycleCalendar
import app.theone.android.backend.diary.cycle.CycleViewModel
import app.theone.android.backend.workout.planner.DayState
import app.theone.android.backend.workout.planner.EditorKind
import app.theone.android.backend.workout.planner.TrainingPlanViewModel
import app.theone.android.frontend.calendar.components.DayDetailsSection
import app.theone.android.frontend.calendar.components.DaySheet
import app.theone.android.frontend.calendar.components.HeaderRow
import app.theone.android.frontend.calendar.components.MonthGridSection
import app.theone.android.frontend.calendar.components.ViewSwitcher
import app.theone.android.frontend.calendar.components.WeekAgendaSection
import app.theone.android.frontend.calendar.components.WeekStrip
import app.theone.android.frontend.diary.cycle.cycleViewModel
import app.theone.android.frontend.shared.ErrorBanner
import app.theone.android.frontend.shared.theme.CalendarColors
import app.theone.android.frontend.shared.theme.OneTheme
import app.theone.android.frontend.utils.LocalWeekStart
import app.theone.android.frontend.workout.planner.MissedCard
import app.theone.android.frontend.workout.planner.TrainingPlanDayCard
import app.theone.android.frontend.workout.planner.TrainingPlanSheet
import app.theone.android.frontend.workout.planner.TrainingWeekCard
import app.theone.android.frontend.workout.planner.trainingPlanViewModel
import java.time.LocalDate
import java.time.YearMonth

private val C = CalendarColors

@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel = viewModel(),
    onNavigateToWorkout: () -> Unit = {},
    onNavigateToDiary: () -> Unit = {},
    onOpenWorkoutSession: (sessionId: String) -> Unit = {},
    onOpenMeals: (dateKey: String) -> Unit = {},
    // Training planner (#76): the "Training this week" card and the 4a sheet it opens.
    trainingPlan: TrainingPlanViewModel = trainingPlanViewModel(),
    // Cycle tracking (#91): summary card, period dots and the day sheet's Cycle card - only when it's on.
    cycleViewModel: CycleViewModel = cycleViewModel()
) {
    val cycleState by cycleViewModel.state.collectAsState()
    val cycleError by cycleViewModel.cycleError.collectAsState()
    val view by viewModel.view.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    val dayByDate by viewModel.dayByDate.collectAsState()
    val calendarError by viewModel.calendarError.collectAsState()
    val trainingWeek by trainingPlan.week.collectAsState()
    val planSheet by trainingPlan.sheet.collectAsState()
    val planError by trainingPlan.planError.collectAsState()
    val planStates by trainingPlan.monthStates.collectAsState()
    val dayEditor by trainingPlan.dayEditor.collectAsState()
    val planTemplates by trainingPlan.templates.collectAsState()

    // #78: the planner loads the shown month's day states and overrides.
    val shownMonth = selectedDate.take(7)
    LaunchedEffect(shownMonth) { trainingPlan.showMonth(YearMonth.parse(shownMonth)) }

    CalendarScreenContent(
        view = view,
        selectedDate = selectedDate,
        dayByDate = dayByDate,
        cycle = cycleState.calendar.takeIf { cycleState.enabled },
        cycleCard = { dateKey ->
            CycleDayCard(
                cycle = cycleState.calendar,
                dateKey = dateKey,
                onStart = cycleViewModel::logStart,
                onEnd = cycleViewModel::endPeriodOn,
                onRemove = cycleViewModel::removePeriod
            )
        },
        planStates = planStates,
        dayPlan = { dateKey, follow ->
            // The editor follows the open day sheet; a move or reset re-points the sheet through [follow].
            DisposableEffect(dateKey) {
                trainingPlan.openDay(LocalDate.parse(dateKey))
                onDispose { trainingPlan.closeDay() }
            }
            val editor = dayEditor?.takeIf { it.date.toString() == dateKey }
            when {
                editor == null -> Unit
                editor.kind == EditorKind.PAST -> editor.missedLine?.let { MissedCard(it) }
                else -> TrainingPlanDayCard(editor, planTemplates, trainingPlan) { follow(it.toString()) }
            }
        },
        // A planner error shows in its sheet while that's open, otherwise here.
        errorMessage = calendarError ?: cycleError ?: planError.takeIf { planSheet == null },
        onDismissError = {
            viewModel.clearCalendarError()
            cycleViewModel.clearCycleError()
            trainingPlan.clearPlanError()
        },
        weekCard = {
            TrainingWeekCard(week = trainingWeek, onToggle = trainingPlan::toggleWeekExpanded, onEditRoutine = trainingPlan::openSheet)
        },
        onViewChange = viewModel::setView,
        onSelectDate = viewModel::selectDate,
        onOpenDay = { dateKey ->
            viewModel.selectDate(dateKey)
            viewModel.setView(CalendarView.DAY)
        },
        onPrevious = viewModel::stepPrevious,
        onNext = viewModel::stepNext,
        onToday = viewModel::goToToday,
        onLogWorkout = onNavigateToWorkout,
        onAddDiaryEntry = onNavigateToDiary,
        onOpenWorkoutSession = onOpenWorkoutSession,
        onOpenMeals = onOpenMeals
    )

    planSheet?.let { sheet -> TrainingPlanSheet(sheet = sheet, viewModel = trainingPlan, errorMessage = planError) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarScreenContent(
    view: CalendarView,
    selectedDate: String,
    dayByDate: Map<String, DayActivity>,
    errorMessage: String? = null,
    onDismissError: () -> Unit = {},
    weekCard: @Composable () -> Unit = {},
    cycle: CycleCalendar? = null,
    cycleCard: @Composable (dateKey: String) -> Unit = {},
    planStates: Map<String, DayState> = emptyMap(),
    dayPlan: @Composable (dateKey: String, follow: (String) -> Unit) -> Unit = { _, _ -> },
    onViewChange: (CalendarView) -> Unit = {},
    onSelectDate: (String) -> Unit = {},
    onOpenDay: (String) -> Unit = {},
    onPrevious: () -> Unit = {},
    onNext: () -> Unit = {},
    onToday: () -> Unit = {},
    onLogWorkout: () -> Unit = {},
    onAddDiaryEntry: () -> Unit = {},
    onOpenWorkoutSession: (String) -> Unit = {},
    onOpenMeals: (String) -> Unit = {}
) {
    val todayKey = CalendarDateKeys.todayKey()
    val firstDayOfWeek = LocalWeekStart.current.toCalendarDay()
    val weekKeys = CalendarDateKeys.weekDateKeys(selectedDate, firstDayOfWeek)
    // 5a: tapping a day in Month opens its day sheet (Week and Day keep their inline details).
    var sheetDate by rememberSaveable { mutableStateOf<String?>(null) }

    Scaffold(containerColor = C.Surface) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            ErrorBanner(message = errorMessage, onDismiss = onDismissError)

            HeaderRow(
                view = view,
                selectedDate = selectedDate,
                todayKey = todayKey,
                onPrevious = onPrevious,
                onNext = onNext,
                onToday = onToday,
                cycleTrackingOn = cycle != null
            )

            ViewSwitcher(view = view, onViewChange = onViewChange)

            when (view) {
                CalendarView.MONTH -> MonthGridSection(
                    selectedDate = selectedDate,
                    todayKey = todayKey,
                    firstDayOfWeek = firstDayOfWeek,
                    dayByDate = dayByDate,
                    planStates = planStates,
                    weekCard = weekCard,
                    cycle = cycle,
                    onSelectDate = { dateKey ->
                        onSelectDate(dateKey)
                        sheetDate = dateKey
                    }
                )
                CalendarView.WEEK, CalendarView.DAY -> WeekStrip(
                    weekKeys = weekKeys,
                    selectedDate = selectedDate,
                    todayKey = todayKey,
                    dayByDate = dayByDate,
                    onSelectDate = onSelectDate
                )
            }

            when (view) {
                CalendarView.MONTH -> Unit
                CalendarView.WEEK -> {
                    SectionDivider()
                    WeekAgendaSection(
                        weekKeys = weekKeys,
                        selectedDate = selectedDate,
                        todayKey = todayKey,
                        dayByDate = dayByDate,
                        onSelectRow = { dateKey -> onOpenDay(dateKey) }
                    )
                }
                CalendarView.DAY -> {
                    SectionDivider()
                    DayDetailsSection(
                        selectedDate = selectedDate,
                        todayKey = todayKey,
                        activity = dayByDate[selectedDate] ?: DayActivity(),
                        onOpenWorkoutSession = onOpenWorkoutSession,
                        onOpenMeals = onOpenMeals,
                        onLogWorkout = onLogWorkout,
                        onAddDiaryEntry = onAddDiaryEntry
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    val openSheet = sheetDate
    if (view == CalendarView.MONTH && openSheet != null) {
        DaySheet(
            dateKey = openSheet,
            todayKey = todayKey,
            cycleCard = { if (cycle != null) cycleCard(openSheet) },
            activity = dayByDate[openSheet] ?: DayActivity(),
            planCard = {
                dayPlan(openSheet) { newDate ->
                    // A moved session takes the sheet with it (5a: "keeps the sheet on it").
                    onSelectDate(newDate)
                    sheetDate = newDate
                }
            },
            onDismiss = { sheetDate = null },
            // Leaving from the sheet closes it - otherwise it reopened on coming back, over the bottom nav.
            onOpenWorkoutSession = {
                sheetDate = null
                onOpenWorkoutSession(it)
            },
            onOpenMeals = {
                sheetDate = null
                onOpenMeals(it)
            },
            onLogWorkout = {
                sheetDate = null
                onLogWorkout()
            },
            onAddDiaryEntry = {
                sheetDate = null
                onAddDiaryEntry()
            }
        )
    }
}

@Composable
private fun SectionDivider() {
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(1.dp).background(C.Divider))
}

@Preview(showBackground = true, name = "Month")
@Composable
private fun CalendarScreenMonthPreview() {
    val today = CalendarDateKeys.todayKey()
    OneTheme {
        CalendarScreenContent(
            view = CalendarView.MONTH,
            selectedDate = today,
            dayByDate = mapOf(
                today to DayActivity(
                    sessions = listOf(
                        StrengthSession(
                            templateName = "Push Day",
                            exercises = listOf(StrengthExercise("Bench Press", listOf(StrengthSet(8, 60.0))))
                        )
                    ),
                    diary = DiaryEntry(mood = "💪", energyLevel = 8, sleepHours = 7, reflection = "Good session."),
                    meals = listOf(
                        PlannedMeal(name = "Oats", slot = "BREAKFAST", kcal = 450, eaten = true),
                        PlannedMeal(name = "Chicken rice", slot = "LUNCH", kcal = 700)
                    )
                )
            )
        )
    }
}

@Preview(showBackground = true, name = "Week")
@Composable
private fun CalendarScreenWeekPreview() {
    OneTheme {
        CalendarScreenContent(
            view = CalendarView.WEEK,
            selectedDate = CalendarDateKeys.todayKey(),
            dayByDate = emptyMap()
        )
    }
}

@Preview(showBackground = true, name = "Day - empty")
@Composable
private fun CalendarScreenDayEmptyPreview() {
    OneTheme {
        CalendarScreenContent(
            view = CalendarView.DAY,
            selectedDate = CalendarDateKeys.todayKey(),
            dayByDate = emptyMap()
        )
    }
}
