package app.theone.android.backend.database.meals

import androidx.test.core.app.ApplicationProvider
import app.theone.android.backend.database.meals.dao.BundledRecipeContent
import app.theone.android.backend.meals.search.Cuisine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The bundled assets/recipes/recipes.json (#178). */
@RunWith(RobolectricTestRunner::class)
class BundledRecipeContentTest {
    private val recipes = BundledRecipeContent.load(ApplicationProvider.getApplicationContext())

    @Test
    fun `has eight complete recipes for each cuisine of the app's own`() {
        val own = listOf(Cuisine.KOREAN, Cuisine.GERMAN, Cuisine.LEBANESE)

        assertEquals(own.associate { it.mealDbArea to 8 }, recipes.groupingBy { it.area }.eachCount())
        assertEquals(recipes.size, recipes.map { it.id }.toSet().size)
        recipes.forEach { recipe ->
            assertTrue(recipe.name, recipe.portions > 0 && recipe.instructions.isNotBlank() && recipe.ingredients.size > 2)
            assertTrue(recipe.name, recipe.ingredients.all { it.name.isNotBlank() && it.measure.isNotBlank() })
        }
    }
}
