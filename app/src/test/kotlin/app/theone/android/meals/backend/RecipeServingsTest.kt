package app.theone.android.meals.backend

import app.theone.android.backend.database.meals.dto.MealSlot
import app.theone.android.backend.database.meals.dto.Recipe
import org.junit.Assert.assertEquals
import org.junit.Test

class RecipeServingsTest {
    private val stew = Recipe(id = "stew", name = "Stew", portions = 4, kcal = 455, proteinG = 31, carbsG = 40, fatG = 15)

    @Test
    fun `servings step by half from 0_5 to 20`() {
        assertEquals(1.5, nextServings(1.0), 0.0)
        assertEquals(20.0, nextServings(20.0), 0.0)
        assertEquals(0.5, previousServings(1.0), 0.0)
        assertEquals(0.5, previousServings(0.5), 0.0)
    }

    @Test
    fun `servings read without a trailing zero`() {
        assertEquals("1", formatServings(1.0))
        assertEquals("1.5", formatServings(1.5))
        assertEquals("1 serving", servingsLabel(1.0))
        assertEquals("2.5 servings", servingsLabel(2.5))
    }

    @Test
    fun `a planned meal scales kcal and macros per portion by its servings, rounded`() {
        val meal = stew.toPlannedMeal("2026-12-12", MealSlot.DINNER, servings = 1.5)
        assertEquals(683, meal.kcal) // 682.5
        assertEquals(47, meal.proteinG) // 46.5
        assertEquals(60, meal.carbsG)
        assertEquals(23, meal.fatG) // 22.5
        assertEquals("stew", meal.recipeId)
        assertEquals(1.5, meal.servings, 0.0)
        assertEquals(455, stew.toPlannedMeal("2026-12-12", MealSlot.DINNER).kcal)
    }
}
