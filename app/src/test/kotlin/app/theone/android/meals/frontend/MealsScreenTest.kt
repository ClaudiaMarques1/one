package app.theone.android.meals.frontend

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import app.theone.android.meals.backend.FakeMealsRepository
import app.theone.android.meals.backend.FakeRecipesRepository
import app.theone.android.meals.backend.MealSlot
import app.theone.android.meals.backend.MealsViewModel
import app.theone.android.meals.backend.PlannedMeal
import app.theone.android.meals.backend.RecipesViewModel
import app.theone.android.meals.foods.backend.FakeFoodLookupRepository
import app.theone.android.meals.foods.backend.FakeFoodsRepository
import app.theone.android.meals.foods.backend.FoodsViewModel
import app.theone.android.meals.search.backend.FakeRecipeSearchRepository
import app.theone.android.meals.search.backend.RecipeSearchViewModel
import app.theone.android.settings.backend.FakeSettingsRepository
import app.theone.android.ui.theme.OneTheme
import app.theone.android.ui.theme.SectionAccent
import app.theone.android.ui.theme.SectionTheme
import app.theone.android.workout.cardio.backend.FakeCardioRepository
import app.theone.android.workout.sessions.backend.FakeStrengthRepository
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Meals on its own (#132): the real screen and ViewModels over the fake repositories, so a test starts on the
 * day it needs - no sign-in, no navigation, no Firebase. Which amounts are valid is MealsLabelsTest's job; here
 * one bad amount proves the form uses that rule.
 */
@RunWith(RobolectricTestRunner::class)
class MealsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 11, 19)

    private fun openMeals(vararg planned: PlannedMeal): FakeMealsRepository {
        val meals = FakeMealsRepository(planned.toList())
        val mealsViewModel = MealsViewModel(
            settingsRepository = FakeSettingsRepository(),
            repository = meals,
            strengthRepository = FakeStrengthRepository(),
            today = today,
            zone = ZoneOffset.UTC,
            cardioRepository = FakeCardioRepository()
        )
        val recipesViewModel = RecipesViewModel(FakeRecipesRepository())
        val searchViewModel = RecipeSearchViewModel(FakeRecipeSearchRepository())
        val foodsViewModel = FoodsViewModel(FakeFoodsRepository(), FakeFoodLookupRepository())
        compose.setContent {
            OneTheme(darkTheme = false) {
                SectionTheme(SectionAccent.Meals) {
                    MealsScreen(
                        viewModel = mealsViewModel,
                        recipesViewModel = recipesViewModel,
                        searchViewModel = searchViewModel,
                        foodsViewModel = foodsViewModel
                    )
                }
            }
        }
        return meals
    }

    private fun openNewMealForm() {
        compose.onNodeWithText("Plan breakfast").performClick()
        compose.onNodeWithText("Foods").performClick()
        compose.onNodeWithText("Add as new").performClick()
        compose.onNodeWithText("100 g").performClick()
        compose.onNodeWithText("Whole meal").performClick()
    }

    private fun field(label: String): SemanticsNodeInteraction = compose.onNode(hasSetTextAction() and hasText(label))

    // The sheet behind the form has the same text as its title; only the form's is a button.
    private fun addButton(): SemanticsNodeInteraction = compose.onNode(hasText("Add to Breakfast") and hasClickAction())

    @Test
    fun `a planned day shows its meals and totals`() {
        openMeals(
            meal("Oats", MealSlot.BREAKFAST, kcal = 350, eaten = true),
            meal("Soup", MealSlot.LUNCH, kcal = 600)
        )

        compose.onNodeWithText("Oats").assertIsDisplayed()
        compose.onNodeWithText("Soup").assertIsDisplayed()
        compose.onNodeWithText("350 eaten of 2,300 · 600 more planned").assertIsDisplayed()
        compose.onNodeWithText("Plan dinner").assertIsDisplayed()
        // No macros eaten yet: the whole rest-day target is left.
        listOf("144 g left", "259 g left", "77 g left").forEach { compose.onNodeWithText(it).assertIsDisplayed() }
    }

    @Test
    fun `a new meal is saved to its slot and listed`() {
        val meals = openMeals()
        openNewMealForm()

        field("Meal name").performTextInput("Oats")
        field("Calories").performTextInput("350")
        addButton().performClick()

        compose.onNodeWithText("Oats").assertIsDisplayed()
        compose.onNodeWithText("350 kcal · P 0 · C 0 · F 0").assertIsDisplayed()
        val saved = meals.storedMeals.single()
        assertEquals(listOf("Oats", "BREAKFAST", today.toString()), listOf(saved.name, saved.slot, saved.date))
        assertEquals(350, saved.kcal)
    }

    @Test
    fun `a bad amount keeps Add disabled until it is fixed`() {
        openMeals()
        openNewMealForm()

        field("Meal name").performTextInput("Oats")
        field("Calories").performTextInput("3.5")
        addButton().assertIsNotEnabled()

        field("Calories").performTextReplacement("350")
        addButton().assertIsEnabled()
    }

    @Test
    fun `each macro field is checked too, and calories can't be left blank`() {
        openMeals()
        openNewMealForm()

        field("Meal name").performTextInput("Oats")
        addButton().assertIsNotEnabled()
        field("Calories").performTextInput("350")
        addButton().assertIsEnabled()

        listOf("Protein", "Carbs", "Fat").forEach { macro ->
            field(macro).performTextInput("3.5")
            addButton().assertIsNotEnabled()
            field(macro).performTextReplacement("3")
            addButton().assertIsEnabled()
        }
    }

    private fun meal(name: String, slot: MealSlot, kcal: Int, eaten: Boolean = false) =
        PlannedMeal(id = name, date = today.toString(), slot = slot.name, name = name, kcal = kcal, eaten = eaten)
}
