package app.theone.android.frontend.meals

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import app.theone.android.backend.database.meals.FakeFoodLookupRepository
import app.theone.android.backend.database.meals.FakeFoodsRepository
import app.theone.android.backend.database.meals.FakeMealsRepository
import app.theone.android.backend.database.meals.FakeRecipeSearchRepository
import app.theone.android.backend.database.meals.FakeRecipesRepository
import app.theone.android.backend.database.meals.dto.MealSlot
import app.theone.android.backend.database.meals.dto.PlannedMeal
import app.theone.android.backend.database.settings.FakeSettingsRepository
import app.theone.android.backend.database.workout.FakeCardioRepository
import app.theone.android.backend.database.workout.FakeStrengthRepository
import app.theone.android.backend.meals.MealsViewModel
import app.theone.android.backend.meals.RecipesViewModel
import app.theone.android.backend.meals.foods.FoodsViewModel
import app.theone.android.backend.meals.search.RecipeSearchViewModel
import app.theone.android.frontend.shared.theme.OneTheme
import app.theone.android.frontend.shared.theme.SectionAccent
import app.theone.android.frontend.shared.theme.SectionTheme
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

    private fun openNewMealForm(slot: String = "breakfast") {
        compose.onNodeWithText("Plan $slot").performClick()
        compose.onNodeWithText("Foods").performClick()
        compose.onNodeWithText("Add as new").performClick()
        compose.onNodeWithText("100 g").performClick()
        compose.onNodeWithText("Whole meal").performClick()
    }

    private fun field(label: String): SemanticsNodeInteraction = compose.onNode(hasSetTextAction() and hasText(label))

    // The sheet behind the form has the same text as its title; only the form's is a button.
    private fun addButton(slot: String = "Breakfast"): SemanticsNodeInteraction =
        compose.onNode(hasText("Add to $slot") and hasClickAction())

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
    fun `eating past the target shows how far over`() {
        openMeals(meal("Feast", MealSlot.LUNCH, kcal = 9_000, eaten = true))

        compose.onNodeWithText("kcal over today", substring = true).assertIsDisplayed()
        compose.onNodeWithText("-6,700", substring = true).assertIsDisplayed()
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
    fun `a meal with 0 calories can be added`() {
        val meals = openMeals()
        openNewMealForm()

        field("Meal name").performTextInput("Black coffee")
        field("Calories").performTextInput("0")
        addButton().performClick()

        compose.onNodeWithText("Black coffee").assertIsDisplayed()
        assertEquals(0, meals.storedMeals.single().kcal)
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

    @Test
    fun `unusual and very long meal names are kept as typed`() {
        val meals = openMeals()
        val names = mapOf("Breakfast" to "!@#$%^&*()_+<>?", "Lunch" to "💪 ação", "Snacks" to "x".repeat(200))

        names.forEach { (slot, name) ->
            openNewMealForm(slot.lowercase())
            field("Meal name").performTextInput(name)
            field("Calories").performTextInput("1")
            addButton(slot).performClick()
            compose.onNodeWithText(name).assertIsDisplayed()
        }
        assertEquals(names.values.toSet(), meals.storedMeals.map { it.name }.toSet())
    }

    @Test
    fun `a food typed by hand is logged by amount and can be a favourite`() {
        val meals = openMeals()
        compose.onNodeWithText("Plan breakfast").performClick()
        compose.onNodeWithText("Foods").performClick()
        compose.onNodeWithText("Add as new").performClick()
        field("Food name").performTextInput("Rice")
        mapOf("Calories" to "350", "Protein" to "7", "Carbs" to "78", "Fat" to "1").forEach { (label, value) ->
            field(label).performTextInput(value)
        }
        compose.onNodeWithText("Save").performClick()

        compose.onNodeWithContentDescription("Add Rice to favourites").performClick()
        compose.onNodeWithContentDescription("Remove Rice from favourites").assertIsDisplayed()
        // Saving picks the food with 100 g filled in; the values were typed per 100 g.
        field("100").performTextReplacement("200")
        compose.onNodeWithText("Favourites").performClick()
        compose.onNodeWithText("Rice").assertIsDisplayed()
        compose.onNodeWithText("Add 1 to Breakfast").performClick()

        compose.onNodeWithText("700 kcal · P 14 · C 156 · F 2", substring = true).assertIsDisplayed()
        assertEquals(700, meals.storedMeals.single().kcal)
    }

    private fun meal(name: String, slot: MealSlot, kcal: Int, eaten: Boolean = false) =
        PlannedMeal(id = name, date = today.toString(), slot = slot.name, name = name, kcal = kcal, eaten = eaten)
}
