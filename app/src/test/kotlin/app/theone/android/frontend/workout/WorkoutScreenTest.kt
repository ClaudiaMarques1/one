package app.theone.android.frontend.workout

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import app.theone.android.backend.database.settings.FakeSettingsRepository
import app.theone.android.backend.database.workout.FakeCardioRepository
import app.theone.android.backend.database.workout.FakeStrengthRepository
import app.theone.android.backend.database.workout.FakeWorkoutTemplateRepository
import app.theone.android.backend.database.workout.dto.TemplateExercise
import app.theone.android.backend.database.workout.dto.WorkoutTemplate
import app.theone.android.backend.settings.SettingsViewModel
import app.theone.android.backend.workout.cardio.CardioViewModel
import app.theone.android.backend.workout.sessions.StrengthViewModel
import app.theone.android.backend.workout.templates.WorkoutTemplateViewModel
import app.theone.android.frontend.shared.theme.OneTheme
import app.theone.android.frontend.shared.theme.SectionAccent
import app.theone.android.frontend.shared.theme.SectionTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Workout on its own (#146): doing a workout, and the template builder's rules. The exercise picker is in the smoke flow. */
@RunWith(RobolectricTestRunner::class)
class WorkoutScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val sessions = FakeStrengthRepository()

    // Rest is off: a running rest timer keeps animating, so the test would never see the screen settle.
    private val pushDay = WorkoutTemplate(
        id = "push",
        name = "Push day",
        exercises = listOf(TemplateExercise(name = "barbell bench press", restSeconds = 0))
    )

    private fun openWorkout(vararg templates: WorkoutTemplate, startId: String? = null): FakeWorkoutTemplateRepository {
        val templateRepository = FakeWorkoutTemplateRepository(templates.toList())
        val settings = FakeSettingsRepository()
        val templateViewModel = WorkoutTemplateViewModel(templateRepository)
        val strengthViewModel = StrengthViewModel(sessions)
        val settingsViewModel = SettingsViewModel(settings)
        val cardioViewModel = CardioViewModel(settings, FakeCardioRepository())
        compose.setContent {
            OneTheme(darkTheme = false) {
                SectionTheme(SectionAccent.Workout) {
                    WorkoutScreen(
                        startTemplateId = startId,
                        templateViewModel = templateViewModel,
                        strengthViewModel = strengthViewModel,
                        settingsViewModel = settingsViewModel,
                        cardioViewModel = cardioViewModel
                    )
                }
            }
        }
        return templateRepository
    }

    private fun editPushDay() {
        compose.onNodeWithContentDescription("Options for Push day").performClick()
        compose.onNodeWithText("Edit").performClick()
    }

    // The label is a separate text above the field, so find the field by what it holds.
    private fun fieldWith(value: String): SemanticsNodeInteraction = compose.onNode(hasSetTextAction() and hasText(value))

    @Test
    fun `a finished workout is saved, counted this week and listed under Recent`() {
        openWorkout(pushDay)
        compose.onNodeWithText("0 workouts this week").assertIsDisplayed()

        compose.onNodeWithText("Start").performClick()
        compose.onNodeWithText("Start workout").performClick()
        compose.onNodeWithText("Finish").assertIsNotEnabled()
        compose.onNodeWithText("Add set").performClick()
        compose.onNodeWithContentDescription("Mark set done").performClick()
        compose.onNodeWithText("1 of 1 sets").assertIsDisplayed()
        compose.onNodeWithText("Finish").performClick()

        compose.onNodeWithText("1 workout this week").assertIsDisplayed()
        compose.onNodeWithText("Recent").assertIsDisplayed()
        compose.onNodeWithText("1 set · <1 min").assertIsDisplayed()
        val saved = sessions.stored.single()
        assertEquals("Push day", saved.templateName)
        assertEquals(1, saved.exercises.single().sets.size)
    }

    @Test
    fun `starting planned cardio opens the Cardio tab on that activity`() {
        openWorkout(startId = "cardio:ROWING")
        compose.onNodeWithText("ROWING · 7").assertIsDisplayed()
    }

    @Test
    fun `a new template can't be saved while it is empty`() {
        openWorkout(pushDay)
        compose.onNodeWithText("Template").performClick()

        compose.onNodeWithText("Save template").assertIsNotEnabled()
    }

    @Test
    fun `a template needs both a name and an exercise`() {
        openWorkout(pushDay)
        editPushDay()
        compose.onNodeWithText("Save changes").assertIsEnabled()

        fieldWith("Push day").performTextReplacement("  ")
        compose.onNodeWithText("Save changes").assertIsNotEnabled()

        fieldWith("  ").performTextReplacement("Push day")
        compose.onNodeWithContentDescription("Remove barbell bench press").performClick()
        compose.onNodeWithText("Save changes").assertIsNotEnabled()
    }

    @Test
    fun `an unusual or very long template name is kept as typed`() {
        val templates = openWorkout(pushDay)
        val name = "💪 ação !@#" + "x".repeat(190)
        editPushDay()

        fieldWith("Push day").performTextReplacement(name)
        compose.onNodeWithText("Save changes").performClick()

        compose.onNodeWithText(name).assertIsDisplayed()
        assertEquals(name, templates.stored.single().name)
    }
}
