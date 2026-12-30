package app.theone.android.frontend.diary

import android.Manifest
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.work.Configuration
import androidx.work.WorkManager
import app.theone.android.backend.database.diary.FakeCycleRepository
import app.theone.android.backend.database.diary.FakeDiaryRepository
import app.theone.android.backend.database.diary.FakeGoalRepository
import app.theone.android.backend.database.diary.FakeHabitCheckRepository
import app.theone.android.backend.database.diary.dto.Goal
import app.theone.android.backend.database.diary.dto.Habit
import app.theone.android.backend.database.diary.dto.HabitReminder
import app.theone.android.backend.database.settings.FakeSettingsRepository
import app.theone.android.backend.diary.cycle.CycleViewModel
import app.theone.android.backend.diary.goals.GoalViewModel
import app.theone.android.backend.diary.journal.DiaryViewModel
import app.theone.android.backend.diary.measurements.BodyCheckInViewModel
import app.theone.android.backend.diary.measurements.FakeBodyCheckInRepository
import app.theone.android.frontend.shared.theme.OneTheme
import app.theone.android.frontend.shared.theme.SectionAccent
import app.theone.android.frontend.shared.theme.SectionTheme
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

/** Diary on its own (#146): a journal entry, a body check-in and a goal, each shown after saving. */
@RunWith(RobolectricTestRunner::class)
class DiaryScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val entries = FakeDiaryRepository()
    private val goals = FakeGoalRepository()
    private val checks = FakeHabitCheckRepository()
    private val checkIns = FakeBodyCheckInRepository()

    // The Goals tab asks for this permission when it opens, and saving a goal goes through WorkManager to update its
    // reminders. The system dialog and the reminders themselves aren't part of these tests.
    @Before
    fun prepareReminders() {
        val app = RuntimeEnvironment.getApplication()
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        if (!WorkManager.isInitialized()) WorkManager.initialize(app, Configuration.Builder().build())
    }

    private fun openDiary() {
        val cycle = FakeCycleRepository()
        val diaryViewModel = DiaryViewModel(entries, cycle)
        val goalViewModel = GoalViewModel(goals, checks)
        val cycleViewModel = CycleViewModel(FakeSettingsRepository(), cycle)
        val bodyCheckInViewModel = BodyCheckInViewModel(checkIns)
        compose.setContent {
            OneTheme(darkTheme = false) {
                SectionTheme(SectionAccent.Diary) {
                    DiaryScreen(
                        viewModel = diaryViewModel,
                        goalViewModel = goalViewModel,
                        cycleViewModel = cycleViewModel,
                        bodyCheckInViewModel = bodyCheckInViewModel
                    )
                }
            }
        }
    }

    @Test
    fun `today's entry is saved and shown`() {
        openDiary()
        compose.onNodeWithText("Write today's entry").performClick()
        compose.onNodeWithContentDescription("More sleep").performClick()
        compose.onNodeWithText("Save entry").performClick()

        compose.onNodeWithText("Energy 5/10").assertIsDisplayed()
        compose.onNodeWithText("Sleep 8 h").assertIsDisplayed()
        assertEquals(8, entries.stored.single().sleepHours)
    }

    @Test
    fun `a body check-in takes only numbers, and is shown after saving`() {
        openDiary()
        compose.onNodeWithText("Check in").performClick()
        compose.onNodeWithText("Save check-in").assertIsNotEnabled()

        val weight = compose.onNode(hasSetTextAction() and hasText("Weight"))
        weight.performTextInput("abc")
        compose.onNodeWithText("Save check-in").assertIsNotEnabled()
        weight.performTextReplacement("72.5")
        compose.onNodeWithText("Save check-in").performClick()

        compose.onNodeWithText("72.5 kg").assertIsDisplayed()
        assertEquals(72.5, checkIns.stored.value.values.single().weightKg)
    }

    @Test
    fun `a goal needs a name and a habit, and is listed after saving`() {
        openDiary()
        compose.onNodeWithText("Goals").performClick()
        compose.onNodeWithText("New goal").performClick()
        compose.onNodeWithText("Save goal").assertIsNotEnabled()

        // Neither field has its own label: the goal's name comes first, then the habit's.
        compose.onAllNodes(hasSetTextAction())[0].performTextInput("Read more")
        compose.onNodeWithText("Save goal").assertIsNotEnabled()
        compose.onAllNodes(hasSetTextAction())[1].performTextInput("Ten pages")
        compose.onNodeWithText("Save goal").performClick()

        compose.onNodeWithText("Read more").assertIsDisplayed()
        compose.onNodeWithText("Ten pages").assertIsDisplayed()
        assertEquals("Read more", goals.stored.single().name)
    }

    @Test
    fun `each time of a habit and a task are ticked on their own`() = runTest {
        val times = listOf(HabitReminder(id = "am", hour = 7, minute = 30), HabitReminder(id = "pm", hour = 13, minute = 15))
        goals.addGoal(
            Goal(
                name = "Feel better",
                habits = listOf(
                    Habit(id = "water", name = "Drink water", reminders = times),
                    Habit(id = "shoes", name = "Buy shoes", task = true)
                )
            )
        )
        openDiary()
        compose.onNodeWithText("Goals").performClick()
        compose.onNodeWithText("0 of 3 today").assertIsDisplayed()

        val water = compose.onAllNodesWithContentDescription("Drink water", substring = true)
        water[0].performClick()
        water[0].assertIsOn()
        water[1].assertIsOff()
        compose.onNodeWithText("Buy shoes").performClick()
        compose.onNodeWithText("2 of 3 today").assertIsDisplayed()

        water[0].performClick()
        compose.onNodeWithText("1 of 3 today").assertIsDisplayed()
    }

    @Test
    fun `a task is added in the goal builder without times`() {
        openDiary()
        compose.onNodeWithText("Goals").performClick()
        compose.onNodeWithText("New goal").performClick()
        compose.onNodeWithText("Add a task").performClick()
        compose.onNodeWithText("Task, done once").assertIsDisplayed()
        compose.onNodeWithText("Add time").assertDoesNotExist()

        compose.onAllNodes(hasSetTextAction())[0].performTextInput("Run a 5K")
        compose.onAllNodes(hasSetTextAction())[1].performTextInput("Sign up")
        compose.onNodeWithText("Save goal").performClick()

        compose.onNodeWithText("Sign up").assertIsDisplayed()
        assertTrue(goals.stored.single().habits.single().task)
    }
}
