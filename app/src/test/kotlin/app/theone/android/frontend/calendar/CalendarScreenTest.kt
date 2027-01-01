package app.theone.android.frontend.calendar

import android.Manifest
import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import app.theone.android.backend.calendar.CalendarViewModel
import app.theone.android.backend.database.diary.FakeCycleRepository
import app.theone.android.backend.database.diary.FakeDiaryRepository
import app.theone.android.backend.database.diary.dto.DiaryEntry
import app.theone.android.backend.database.meals.FakeMealsRepository
import app.theone.android.backend.database.meals.dto.MealSlot
import app.theone.android.backend.database.meals.dto.PlannedMeal
import app.theone.android.backend.database.settings.FakeSettingsRepository
import app.theone.android.backend.database.settings.dto.EnergyUnit
import app.theone.android.backend.database.settings.dto.Units
import app.theone.android.backend.database.workout.FakeCardioRepository
import app.theone.android.backend.database.workout.FakeStrengthRepository
import app.theone.android.backend.database.workout.FakeTrainingPlanRepository
import app.theone.android.backend.database.workout.FakeWorkoutTemplateRepository
import app.theone.android.backend.database.workout.dto.ReminderOffset
import app.theone.android.backend.database.workout.dto.TrainingRoutine
import app.theone.android.backend.database.workout.dto.WeekdaySlot
import app.theone.android.backend.database.workout.dto.WorkoutTemplate
import app.theone.android.backend.diary.cycle.CycleViewModel
import app.theone.android.backend.workout.planner.TrainingPlanViewModel
import app.theone.android.frontend.shared.theme.OneTheme
import app.theone.android.frontend.shared.theme.SectionAccent
import app.theone.android.frontend.shared.theme.SectionTheme
import app.theone.android.frontend.utils.LocalUnits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.LocalDate

/**
 * Calendar and the training planner on their own (#146). The schedule's rules are in TrainingPlanViewModelTest and
 * DayEditorTest; here the screens show them and their buttons reach them.
 */
@RunWith(RobolectricTestRunner::class)
class CalendarScreenTest {
    @get:Rule
    val compose = createComposeRule()

    // A Tuesday, with Wednesday 14 a rest day in [tuesdays].
    private val today = LocalDate.of(2026, 10, 13)
    private val pushDay = WorkoutTemplate(id = "push", name = "Push day")
    private val tuesdays = TrainingRoutine(
        effectiveFrom = "2026-10-05",
        weekdayPlan = mapOf("TUESDAY" to WeekdaySlot("push")),
        weeklyTarget = 1
    )

    // Save plan asks for it first when the plan has reminders (#101); the prompt itself is a Manual step.
    @Before
    fun allowNotifications() {
        shadowOf(ApplicationProvider.getApplicationContext<Application>()).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun openCalendar(
        templates: List<WorkoutTemplate> = listOf(pushDay),
        routines: List<TrainingRoutine> = emptyList(),
        entries: List<DiaryEntry> = emptyList(),
        meals: List<PlannedMeal> = emptyList(),
        units: Units = Units()
    ): FakeTrainingPlanRepository {
        val plan = FakeTrainingPlanRepository(routines)
        val settings = FakeSettingsRepository()
        val strength = FakeStrengthRepository()
        val cardio = FakeCardioRepository()
        val calendarViewModel = CalendarViewModel(
            strengthRepository = strength,
            diaryRepository = FakeDiaryRepository(entries),
            savedStateHandle = SavedStateHandle(mapOf("calendarSelectedDate" to today.toString())),
            mealsRepository = FakeMealsRepository(meals),
            cardioRepository = cardio
        )
        val planViewModel = TrainingPlanViewModel(settings, plan, FakeWorkoutTemplateRepository(templates), strength, today, cardio)
        val cycleViewModel = CycleViewModel(settings, FakeCycleRepository())
        compose.setContent {
            CompositionLocalProvider(LocalUnits provides units) {
                OneTheme(darkTheme = false) {
                    SectionTheme(SectionAccent.Calendar) {
                        CalendarScreen(viewModel = calendarViewModel, trainingPlan = planViewModel, cycleViewModel = cycleViewModel)
                    }
                }
            }
        }
        return plan
    }

    private fun openSplit() {
        compose.onNodeWithText("Training this week").performClick()
        compose.onNodeWithText("Rotating split").performClick()
    }

    private fun tapText(text: String) {
        compose.onNodeWithText(text).performScrollTo().performClick()
    }

    private fun tapLabel(label: String) {
        compose.onNodeWithContentDescription(label).performScrollTo().performClick()
    }

    private fun assertShown(text: String, substring: Boolean = false) {
        compose.onNodeWithText(text, substring = substring).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `week and day views show what was logged, in the chosen units`() {
        openCalendar(
            entries = listOf(DiaryEntry(id = "d1", date = today.toString(), mood = "🙂", energyLevel = 5, sleepHours = 7)),
            meals = listOf(
                PlannedMeal(id = "m1", date = today.toString(), slot = MealSlot.LUNCH.name, name = "Soup", kcal = 350, eaten = true)
            ),
            units = Units(energy = EnergyUnit.KJ)
        )
        compose.onNodeWithContentDescription("Next month").assertIsDisplayed()

        compose.onNodeWithText("Week").performClick()
        compose.onNodeWithContentDescription("Next week").assertIsDisplayed()
        assertShown("Energy 5/10 · Sleep 7 h")
        assertShown("1,464 kJ eaten")

        compose.onNodeWithText("Day").performClick()
        compose.onNodeWithContentDescription("Next day").assertIsDisplayed()
        assertShown("5/10")
        assertShown("7 h")
    }

    @Test
    fun `week and day count the same meals on a past day`() {
        val monday = today.minusDays(1).toString()
        val meals = MealSlot.entries.take(4).mapIndexed { i, slot ->
            PlannedMeal(id = "m$i", date = monday, slot = slot.name, name = "Meal $i", kcal = 100, eaten = i < 2)
        }
        openCalendar(meals = meals)

        compose.onNodeWithText("Week").performClick()
        assertShown("200 kcal eaten")
        assertShown("2 meals logged")
        tapText("2 meals logged")
        compose.onNodeWithContentDescription("Next day").assertIsDisplayed()
        assertShown("2 meals logged")
    }

    @Test
    fun `a rotating split is saved and shows in the week card`() {
        val plan = openCalendar()
        openSplit()
        tapLabel("Tuesday")
        tapLabel("Thursday")
        compose.onNodeWithText("Save plan").performClick()

        compose.onNodeWithText("Save plan").assertDoesNotExist()
        assertShown("2 more planned", substring = true)
        assertEquals(listOf("TUESDAY", "THURSDAY"), plan.storedRoutines.single().splitDays)
    }

    @Test
    fun `a split without training days shows why it isn't saved`() {
        val plan = openCalendar()
        openSplit()
        compose.onNodeWithText("Save plan").performClick()

        compose.onNodeWithText("Pick at least one training day and one workout for the split.").assertIsDisplayed()
        compose.onNodeWithText("Save plan").assertIsDisplayed()
        assertTrue(plan.storedRoutines.isEmpty())
    }

    @Test
    fun `without templates the planner says how to add strength days, and offers cardio`() {
        openCalendar(templates = emptyList())
        openSplit()

        assertShown("No workout templates yet", substring = true)
        assertShown("Running")
    }

    @Test
    fun `the reminder and the nudge are saved with the plan`() {
        val plan = openCalendar()
        compose.onNodeWithText("Training this week").performClick()

        compose.onNodeWithText("1 hour before").performScrollTo().performClick()
        compose.onNodeWithText("30 min before").performClick()
        compose.onNodeWithText("Nudge if not started").performScrollTo().performClick()
        compose.onNodeWithText("Save plan").performClick()

        assertEquals(ReminderOffset.MIN_30, plan.storedRoutines.single().reminder)
        assertEquals(false, plan.storedRoutines.single().nudgeIfNotStarted)
    }

    @Test
    fun `cardio can be picked for a weekday`() {
        val plan = openCalendar()
        compose.onNodeWithText("Training this week").performClick()
        compose.onAllNodesWithText("Rest")[0].performScrollTo().performClick()
        compose.onNodeWithText("Cycling").performScrollTo().performClick()
        compose.onNodeWithText("Save plan").performClick()

        assertEquals("cardio:CYCLING", plan.storedRoutines.single().weekdayPlan.values.single().templateId)
    }

    @Test
    fun `a planned day can be changed to cardio`() {
        val plan = openCalendar(routines = listOf(tuesdays))
        compose.onNodeWithText("13").performClick()

        tapText("Rowing")
        assertShown("Changed for this day only")
        assertEquals("cardio:ROWING", plan.storedOverrides.single().templateId)
    }

    @Test
    fun `without a Google sign-in a planned day offers a calendar file`() {
        openCalendar(routines = listOf(tuesdays))
        compose.onNodeWithText("13").performClick()

        assertShown("Save calendar file")
    }

    @Test
    fun `the weekly target stops at 1 and 7 days`() {
        openCalendar()
        openSplit()
        assertShown("3 days")

        repeat(2) { tapLabel("Fewer days") }
        assertShown("1 day")
        compose.onNodeWithContentDescription("Fewer days").assertIsNotEnabled()

        repeat(6) { tapLabel("More days") }
        assertShown("7 days")
        compose.onNodeWithContentDescription("More days").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Fewer days").assertIsEnabled()
    }

    @Test
    fun `a plan can run for a number of weeks`() {
        val plan = openCalendar(routines = listOf(tuesdays.copy(effectiveFrom = today.toString())))
        compose.onNodeWithText("Training this week").performClick()
        compose.onNodeWithText("Edit routine").performClick()
        compose.onNodeWithText("8 weeks").assertDoesNotExist()

        tapText("Weeks")
        assertShown("8 weeks")
        tapLabel("Fewer weeks")
        assertShown("7 weeks")
        assertShown("Ends Mon 30 Nov")
        compose.onNodeWithText("Save plan").performClick()
        assertEquals(7, plan.storedRoutines.single().weeks)
    }

    @Test
    fun `an ended plan shows on the week card and opens the routine`() {
        openCalendar(routines = listOf(tuesdays.copy(weeks = 1)))
        assertShown("Plan ended Sun 11 Oct")
        tapText("Edit routine")
        compose.onNodeWithText("Save plan").assertIsDisplayed()
    }

    @Test
    fun `a split holds one to six workouts`() {
        openCalendar()
        openSplit()
        compose.onNodeWithContentDescription("Remove A").assertIsNotEnabled()

        repeat(5) { tapText("Add a workout") }
        compose.onNodeWithContentDescription("Remove F").assertExists()
        compose.onNodeWithText("Add a workout").assertDoesNotExist()

        repeat(5) { tapLabel("Remove B") }
        compose.onNodeWithContentDescription("Remove B").assertDoesNotExist()
        compose.onNodeWithContentDescription("Remove A").assertIsNotEnabled()
        assertShown("Add a workout")
    }

    @Test
    fun `a planned day can be skipped and brought back`() {
        openCalendar(routines = listOf(tuesdays))
        compose.onNodeWithText("13").performClick()
        assertShown("From your routine")

        tapText("Skip this day")
        assertShown("Skipped Push day.", substring = true)

        tapText("Undo")
        assertShown("Skip this day")
        compose.onNodeWithText("Skipped Push day.", substring = true).assertDoesNotExist()
    }

    @Test
    fun `a planned day can be moved, and reset to its own day`() {
        val plan = openCalendar(routines = listOf(tuesdays))
        compose.onNodeWithText("13").performClick()

        tapLabel("Wed 14")
        assertShown("Moved from Tue 13 Oct")
        assertEquals("2026-10-14", plan.storedOverrides.single().moveTo)

        tapText("Reset")
        assertShown("From your routine")
        assertTrue(plan.storedOverrides.isEmpty())
    }

    @Test
    fun `a workout can be added to a rest day, and removed`() {
        openCalendar(routines = listOf(tuesdays))
        compose.onNodeWithText("14").performClick()
        assertShown("Rest day in your routine")

        tapText("Plan a workout")
        assertShown("Added for this day only")

        tapText("Remove")
        assertShown("Rest day in your routine")
    }
}
