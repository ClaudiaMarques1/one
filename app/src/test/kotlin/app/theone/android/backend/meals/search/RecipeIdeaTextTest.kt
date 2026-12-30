package app.theone.android.backend.meals.search

import app.theone.android.backend.database.meals.dto.IdeaIngredient
import app.theone.android.backend.database.meals.dto.Recipe
import app.theone.android.backend.database.meals.dto.RecipeIdea
import app.theone.android.backend.database.meals.dto.RecipeIngredient
import org.junit.Assert.assertEquals
import org.junit.Test

class RecipeIdeaTextTest {
    @Test
    fun `parseMeasure splits the leading amount from the unit`() {
        assertEquals(200.0 to "g", RecipeIdeaText.parseMeasure("200g"))
        assertEquals(1.0 to "cup", RecipeIdeaText.parseMeasure("1 cup"))
        assertEquals(1.5 to "cups", RecipeIdeaText.parseMeasure("1 1/2 cups"))
        assertEquals(0.5 to "tsp", RecipeIdeaText.parseMeasure("1/2 tsp"))
        assertEquals(0.5 to "tsp", RecipeIdeaText.parseMeasure("½ tsp"))
        assertEquals(1.5 to "tbs", RecipeIdeaText.parseMeasure("1½ tbs"))
        assertEquals(2.5 to "kg", RecipeIdeaText.parseMeasure(" 2.5kg "))
        assertEquals(0.33 to "cup", RecipeIdeaText.parseMeasure("1/3 cup"))
    }

    @Test
    fun `parseMeasure keeps text without an amount as the unit`() {
        assertEquals(0.0 to "pinch", RecipeIdeaText.parseMeasure("pinch"))
        assertEquals(0.0 to "to taste", RecipeIdeaText.parseMeasure("to taste"))
        assertEquals(0.0 to "", RecipeIdeaText.parseMeasure(""))
        assertEquals(0.0 to "0/0 cup", RecipeIdeaText.parseMeasure("0/0 cup"))
    }

    @Test
    fun `guessAisle sorts by keyword, processed foods to the cupboard`() {
        assertEquals("Meat & fish", RecipeIdeaText.guessAisle("Chicken Breasts"))
        assertEquals("Cupboard", RecipeIdeaText.guessAisle("Chicken Stock"))
        assertEquals("Cupboard", RecipeIdeaText.guessAisle("Potato starch"))
        assertEquals("Cupboard", RecipeIdeaText.guessAisle("Breadcrumbs"))
        assertEquals("Dairy & eggs", RecipeIdeaText.guessAisle("Eggs"))
        assertEquals("Fruit & veg", RecipeIdeaText.guessAisle("Eggplant"))
        assertEquals("Fruit & veg", RecipeIdeaText.guessAisle("Red Pepper"))
        assertEquals("Cupboard", RecipeIdeaText.guessAisle("Black Pepper"))
        assertEquals("Bakery", RecipeIdeaText.guessAisle("Tortillas"))
        assertEquals("Frozen", RecipeIdeaText.guessAisle("Frozen Peas"))
        assertEquals("Other", RecipeIdeaText.guessAisle("Mirin"))
    }

    @Test
    fun `subtitle joins category, area and ingredient count`() {
        val idea = RecipeIdea(
            id = "1",
            name = "Teriyaki",
            category = "Chicken",
            area = "Japanese",
            ingredients = listOf(IdeaIngredient("Chicken", "2"), IdeaIngredient("Soy sauce", "3 tbs"))
        )

        assertEquals("Chicken · Japanese · 2 ingredients", RecipeIdeaText.subtitle(idea))
        assertEquals("Chicken", RecipeIdeaText.subtitle(idea.copy(area = "Unknown", ingredients = emptyList())))
        assertEquals("1 ingredient", RecipeIdeaText.subtitle(RecipeIdea("2", "Toast", ingredients = listOf(IdeaIngredient("Bread", "1")))))
    }

    @Test
    fun `toRecipeDraft fills name and ingredients, leaves calories to the estimate`() {
        val idea = RecipeIdea(
            id = "52772",
            name = " Teriyaki Chicken Casserole ",
            imageUrl = "https://www.themealdb.com/images/media/meals/a.jpg",
            ingredients = listOf(
                IdeaIngredient("soy sauce", "3/4 cup"),
                IdeaIngredient("Chicken Breasts", "2"),
                IdeaIngredient("salt", "pinch")
            )
        )

        val draft = RecipeIdeaText.toRecipeDraft(idea)

        assertEquals("", draft.id)
        assertEquals("Teriyaki Chicken Casserole", draft.name)
        assertEquals(RecipeIdeaText.DEFAULT_PORTIONS, draft.portions)
        assertEquals(Recipe().kcal, draft.kcal)
        assertEquals(idea.imageUrl, draft.imageUrl)
        assertEquals(
            listOf(
                RecipeIngredient("soy sauce", 0.75, "cup", "Cupboard"),
                RecipeIngredient("Chicken Breasts", 2.0, "", "Meat & fish"),
                RecipeIngredient("salt", 0.0, "pinch", "Cupboard")
            ),
            draft.ingredients
        )
    }
}
