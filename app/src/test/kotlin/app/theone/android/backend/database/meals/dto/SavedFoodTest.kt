package app.theone.android.backend.database.meals.dto

import app.theone.android.backend.database.meals.dao.productDraft
import app.theone.android.backend.database.settings.dto.EnergyUnit
import app.theone.android.meals.foods.backend.suggestFoods
import app.theone.android.meals.foods.frontend.foodTable
import app.theone.android.meals.foods.frontend.resultLine
import app.theone.android.meals.search.backend.IngredientFood
import app.theone.android.meals.search.backend.IngredientNutrition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SavedFoodTest {
    private val rice = SavedFood(
        id = "rice",
        name = "Basmati rice 500g",
        brand = "Tesco",
        kcal = 350.0,
        proteinG = 8.9,
        carbsG = 75.0,
        fatG = 1.1,
        packSize = 500.0
    )

    @Test
    fun `values per 1 g, 100 g and pack`() {
        assertEquals(
            listOf(
                "1 g" to "3.5 kcal · P 0.09 · C 0.75 · F 0.01",
                "100 g" to "350 kcal · P 8.9 · C 75 · F 1.1",
                "Whole pack (500 g)" to "1750 kcal · P 44.5 · C 375 · F 5.5"
            ),
            foodTable(rice, EnergyUnit.KCAL)
        )
        assertEquals("1 ml", foodTable(rice.copy(unit = MILLILITRES, packSize = 0.0), EnergyUnit.KJ).first().first)
    }

    @Test
    fun `a portion becomes a planned meal with its own values`() {
        val meal = FoodPortion(rice, 150.0).toPlannedMeal("2026-12-28", MealSlot.LUNCH)
        assertEquals("Basmati rice 500g (150 g)", meal.name)
        assertEquals(listOf(525, 13, 113, 2), listOf(meal.kcal, meal.proteinG, meal.carbsG, meal.fatG))
        assertEquals("LUNCH", meal.slot)
    }

    @Test
    fun `a food needs a name and possible values`() {
        val draft = rice.toDraft()
        assertEquals(rice, draft.toSaved())
        assertEquals(true, draft.copy(favourite = true).toSaved()?.favourite)
        assertNull(draft.copy(name = " ").toSaved())
        assertNull(draft.copy(fatG = null).toSaved())
        assertNull(draft.copy(proteinG = 63.0).toSaved())
        assertTrue(draft.copy(proteinG = 63.0).tooManyGrams())
        assertFalse(draft.copy(proteinG = 63.0, unit = MILLILITRES).tooManyGrams())
    }

    @Test
    fun `typed numbers`() {
        assertEquals(8.9, parseDecimal("8,9")!!, 0.0)
        assertEquals(0.0, parseDecimal("0")!!, 0.0)
        assertNull(parseDecimal("-1"))
        assertNull(parsePortion("0"))
        assertNull(parsePortion(""))
    }

    @Test
    fun `finding my foods by words, in any order`() {
        val foods = listOf(rice, SavedFood(id = "milk", name = "Milk", brand = "Tesco"))
        assertEquals(listOf("rice"), foods.matching("tesco RICE").map { it.id })
        assertEquals(2, foods.matching(" ").size)
    }

    @Test
    fun `products from Open Food Facts`() {
        fun product(unit: String = "", quantity: String = "", kcal: Double? = null, kj: Double? = null, fat: Double? = 1.0) =
            productDraft("Rice", "Tesco,Tesco Ireland", "1", quantity, 500.0, unit, kcal, kj, 8.9, 75.0, fat)
        assertEquals("Tesco", product().brand)
        assertEquals(355.0, product(kj = 1486.0).kcal!!, 0.0)
        assertEquals(134.0, product(kcal = 134.4, kj = 9.0).kcal!!, 0.0)
        assertEquals(MILLILITRES, product(unit = "ml").unit)
        assertEquals(MILLILITRES, product(quantity = "1.5 L").unit)
        assertEquals(GRAMS, product(quantity = "500g").unit)
        assertNull(product().kcal)
        assertEquals("Tesco · Some values missing", resultLine(product(kcal = 1.0, fat = null), EnergyUnit.KCAL))
    }

    @Test
    fun `recipes suggest the foods that share the noun`() {
        val foods = listOf(rice, SavedFood(id = "stock", name = "Chicken stock"), SavedFood(id = "onion", name = "Onions"))

        fun suggested(name: String) = suggestFoods(name, foods).map { it.id }
        assertEquals(listOf("rice"), suggested("Rice"))
        assertEquals(listOf("onion"), suggested("Chopped Red Onion"))
        assertEquals(emptyList<String>(), suggested("Chicken"))
        assertEquals(emptyList<String>(), suggested(""))
    }

    @Test
    fun `a linked food replaces the ingredient's generic values`() {
        val nutrition = IngredientNutrition(listOf(IngredientFood(listOf("rice"), 100.0, 1.0, 20.0, 0.0)))
        val ingredient = RecipeIngredient(name = "Rice", qty = 200.0, unit = "g")
        assertEquals(100, nutrition.estimate(listOf(ingredient), 2, listOf(rice))!!.kcal)
        assertEquals(350, nutrition.estimate(listOf(ingredient.copy(foodId = "rice")), 2, listOf(rice))!!.kcal)
        assertEquals(875, nutrition.estimate(listOf(ingredient.copy(foodId = "rice", qty = 1.0, unit = "pack")), 2, listOf(rice))!!.kcal)
        // A food deleted since falls back to the generic one.
        assertEquals(100, nutrition.estimate(listOf(ingredient.copy(foodId = "rice")), 2)!!.kcal)
    }
}
