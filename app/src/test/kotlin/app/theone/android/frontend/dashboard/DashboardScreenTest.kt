package app.theone.android.frontend.dashboard

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import app.theone.android.backend.dashboard.guides.NutritionViewModel
import app.theone.android.backend.database.dashboard.dto.NutritionContent
import app.theone.android.backend.database.diary.FakeCycleRepository
import app.theone.android.backend.database.diary.FakeDiaryRepository
import app.theone.android.backend.database.diary.FakeGoalRepository
import app.theone.android.backend.database.diary.FakeHabitCheckRepository
import app.theone.android.backend.database.diary.dto.Goal
import app.theone.android.backend.database.diary.dto.Habit
import app.theone.android.backend.database.meals.FakeMealsRepository
import app.theone.android.backend.database.settings.FakeSettingsRepository
import app.theone.android.backend.database.settings.dto.EnergyUnit
import app.theone.android.backend.database.settings.dto.Units
import app.theone.android.backend.database.workout.FakeCardioRepository
import app.theone.android.backend.database.workout.FakeStrengthRepository
import app.theone.android.backend.database.workout.FakeTrainingPlanRepository
import app.theone.android.backend.database.workout.FakeWorkoutTemplateRepository
import app.theone.android.backend.diary.goals.GoalViewModel
import app.theone.android.backend.diary.journal.DiaryViewModel
import app.theone.android.backend.meals.MealsViewModel
import app.theone.android.backend.workout.planner.TrainingPlanViewModel
import app.theone.android.backend.workout.sessions.StrengthViewModel
import app.theone.android.frontend.shared.theme.NeutralTheme
import app.theone.android.frontend.shared.theme.OneTheme
import app.theone.android.frontend.utils.LocalUnits
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

/** Home on its own (#146): the water glasses, and the calories left in the chosen unit. */
@RunWith(RobolectricTestRunner::class)
class DashboardScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 11, 19)

    private fun openHome(units: Units = Units(), goals: List<Goal> = emptyList()) {
        val settings = FakeSettingsRepository()
        val strength = FakeStrengthRepository()
        val cardio = FakeCardioRepository()
        val mealsViewModel = MealsViewModel(
            settingsRepository = settings,
            repository = FakeMealsRepository(),
            strengthRepository = strength,
            today = today,
            cardioRepository = cardio
        )
        val planViewModel = TrainingPlanViewModel(
            settingsRepository = settings,
            repository = FakeTrainingPlanRepository(),
            templateRepository = FakeWorkoutTemplateRepository(),
            strengthRepository = strength,
            today = today,
            cardioRepository = cardio
        )
        val strengthViewModel = StrengthViewModel(strength)
        val diaryViewModel = DiaryViewModel(FakeDiaryRepository(), FakeCycleRepository())
        val goalViewModel = GoalViewModel(FakeGoalRepository(goals), FakeHabitCheckRepository())
        val nutritionViewModel = NutritionViewModel(settings, NutritionContent())
        compose.setContent {
            CompositionLocalProvider(LocalUnits provides units) {
                OneTheme(darkTheme = false) {
                    NeutralTheme {
                        DashboardScreen(
                            profile = null,
                            onAvatarClick = {},
                            mealsViewModel = mealsViewModel,
                            planViewModel = planViewModel,
                            strengthViewModel = strengthViewModel,
                            diaryViewModel = diaryViewModel,
                            goalViewModel = goalViewModel,
                            nutritionViewModel = nutritionViewModel
                        )
                    }
                }
            }
        }
    }

    @Test
    fun `a glass of water can be added and taken back`() {
        openHome()
        compose.onNodeWithText("This week").assertIsDisplayed()
        compose.onNodeWithText("0 of 10 glasses").assertIsDisplayed()

        compose.onNodeWithContentDescription("Add a glass").performClick()
        compose.onNodeWithText("1 of 10 glasses").assertIsDisplayed()

        // Tapping the last full glass empties it.
        compose.onNodeWithContentDescription("Glass 1 of 10, full").performClick()
        compose.onNodeWithText("0 of 10 glasses").assertIsDisplayed()
    }

    @Test
    fun `habits are crossed off on the Goals card until all are done`() {
        val habits = listOf(Habit(id = "h", name = "Stretch"), Habit(id = "r", name = "Read"))
        openHome(goals = listOf(Goal(id = "g", name = "Feel better", habits = habits)))
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Stretch"))
        compose.onNodeWithText("0 of 2 today").assertIsDisplayed()

        compose.onNodeWithText("Stretch").performClick()
        compose.onNodeWithText("Stretch").assertIsOn()
        compose.onNodeWithText("1 of 2 today").assertIsDisplayed()

        compose.onNodeWithText("Read").performClick()
        compose.onNodeWithText("Your tasks are completed for today").assertIsDisplayed()
        compose.onNodeWithText("Stretch").assertDoesNotExist()
    }

    @Test
    fun `the calories left are in kcal by default`() {
        openHome()
        compose.onNodeWithText("2,300").assertIsDisplayed()
        compose.onNodeWithText("kcal left").assertIsDisplayed()
    }

    @Test
    fun `the calories left follow the energy unit`() {
        openHome(Units(energy = EnergyUnit.KJ))
        compose.onNodeWithText("9,623").assertIsDisplayed()
        compose.onNodeWithText("kJ left").assertIsDisplayed()
    }
}
