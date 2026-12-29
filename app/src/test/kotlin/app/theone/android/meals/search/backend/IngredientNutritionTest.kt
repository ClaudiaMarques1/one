package app.theone.android.meals.search.backend

import app.theone.android.backend.database.meals.dto.RecipeIngredient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class IngredientNutritionTest {
    // The real bundled table: unit tests run in the module folder.
    private val nutrition = IngredientNutrition.parse(File("src/main/assets/ingredient_nutrition.tsv").readText())

    private fun food(name: String) = requireNotNull(nutrition.find(name)) { "$name not found" }

    private fun grams(measure: String, name: String): Double? {
        val (qty, unit) = RecipeIdeaText.parseMeasure(measure)
        return IngredientNutrition.grams(qty, unit, food(name))
    }

    private fun ingredient(name: String, measure: String): RecipeIngredient {
        val (qty, unit) = RecipeIdeaText.parseMeasure(measure)
        return RecipeIngredient(name, qty, unit)
    }

    @Test
    fun `find matches the longest known name, whatever the plural or extra words`() {
        assertEquals("onion", food("Red Onions").names.first())
        assertEquals("potato", food("Potatoes").names.first())
        assertEquals("stock", food("Chicken Stock").names.first())
        assertEquals("stock cube", food("Chicken Stock Cube").names.first())
        assertEquals("coconut milk", food("Unsweetened Coconut Milk").names.first())
        assertEquals("feta", food("Cubed Feta Cheese").names.first())
        assertNull(nutrition.find("Christmas Pudding"))
        // Whole words only.
        assertNull(nutrition.find("Hamster"))
    }

    @Test
    fun `grams reads weights and volumes`() {
        assertEquals(450.0, grams("450 grams Boneless skin", "Chicken")!!, 0.1)
        assertEquals(400.0, grams("400g/14oz", "Beef")!!, 0.1)
        assertEquals(1360.8, grams("3 Lbs", "Lamb")!!, 0.1)
        assertEquals(27.25, grams("2 tbs", "Vegetable Oil")!!, 0.1)
        assertEquals(187.5, grams("1 1/2 cups", "Plain Flour")!!, 0.1)
        assertEquals(3.5 * 15 * 339 / 240, grams("3-4 tbsp", "Honey")!!, 0.1)
    }

    @Test
    fun `grams tells a total weight from a weight each`() {
        assertEquals(650.0, grams("4 (650g)", "Chicken Thighs")!!, 0.1)
        assertEquals(800.0, grams("2 x 400g tins", "Chopped Tomatoes")!!, 0.1)
        assertEquals(800.0, grams("2 (400g) tins", "Chopped Tomatoes")!!, 0.1)
        assertEquals(800.0, grams("2 400g", "Chopped Tomatoes")!!, 0.1)
    }

    @Test
    fun `grams uses typical weights for pieces and loose amounts`() {
        assertEquals(220.0, grams("2 chopped", "Onion")!!, 0.1)
        assertEquals(137.5, grams("1 large", "Onion")!!, 0.1)
        assertEquals(9.0, grams("3 cloves", "Garlic")!!, 0.1)
        assertEquals(900.0, grams("1 whole", "Chicken")!!, 0.1)
        assertEquals(30.0, grams("handful", "Spinach")!!, 0.1)
        assertEquals(37.8, grams("Juice of 1", "Lemon")!!, 0.1)
        assertNull(grams("to serve", "Rice"))
        assertNull(grams("", "Sugar"))
    }

    @Test
    fun `deep-frying oil isn't counted`() {
        assertNull(grams("2 quarts neutral frying", "Oil"))
        assertNull(grams("1 L", "Sunflower Oil"))
        assertNull(grams("For frying", "Vegetable Oil"))
        assertNotNull(grams("1/3 cup", "Vegetable Oil"))
    }

    @Test
    fun `estimate splits the total over the portions and lists what it left out`() {
        val ingredients = listOf(
            ingredient("Chicken Breast", "400g"),
            ingredient("Rice", "200g"),
            ingredient("Salt", "to taste"),
            ingredient("Vegetable Oil", "for frying"),
            ingredient("Christmas Pudding", "1")
        )

        // 400 g x 120 + 200 g x 365 kcal per 100 g = 1210 kcal in all.
        val four = nutrition.estimate(ingredients, 4)!!
        assertEquals(303, four.kcal)
        assertEquals(26, four.proteinG)
        assertEquals(40, four.carbsG)
        assertEquals(listOf("Vegetable Oil", "Christmas Pudding"), four.notCounted)
        assertEquals(605, nutrition.estimate(ingredients, 2)!!.kcal)
    }

    @Test
    fun `estimate gives nothing rather than zero when no ingredient counts`() {
        assertNull(nutrition.estimate(emptyList(), 4))
        assertNull(nutrition.estimate(listOf(ingredient("Christmas Pudding", "1"), ingredient("Salt", "1 tsp")), 4))
        assertNull(nutrition.estimate(listOf(ingredient("Rice", "200g")), 0))
    }

    @Test
    fun `every row of the bundled table is plausible`() {
        val rows = File("src/main/assets/ingredient_nutrition.tsv").readLines().filter { it.isNotBlank() && !it.startsWith("#") }
        assertTrue(rows.size > 300)
        rows.forEach { row ->
            val cells = row.split('\t')
            assertEquals(row, 13, cells.size)
            val (kcal, protein, carbs, fat) = cells.subList(2, 6).map { it.toDouble() }
            assertTrue(row, kcal in 0.0..902.0 && protein + carbs + fat <= 101.0)
        }
    }
}
