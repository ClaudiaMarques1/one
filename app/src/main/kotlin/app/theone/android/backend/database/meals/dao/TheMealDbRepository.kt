package app.theone.android.backend.database.meals.dao

import app.theone.android.backend.database.meals.RecipeSearchRepository
import app.theone.android.backend.database.meals.dto.IdeaIngredient
import app.theone.android.backend.database.meals.dto.RecipeIdea
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder

/**
 * [RecipeSearchRepository] on TheMealDB's free API (#87). Key `1` is TheMealDB's public test key, not a
 * secret; a public release needs a supporter key instead. Plain `HttpURLConnection` + `org.json`, like
 * the exercise catalog - no HTTP library.
 */
class TheMealDbRepository(private val baseUrl: String = BASE_URL) : RecipeSearchRepository {
    override suspend fun search(query: String): List<RecipeIdea> = withContext(Dispatchers.IO) {
        parseMeals(get("$baseUrl/search.php?s=${encoded(query.trim())}"))
    }

    override suspend fun byArea(area: String): List<RecipeIdea> = withContext(Dispatchers.IO) {
        parseMeals(get("$baseUrl/filter.php?a=${encoded(area)}"))
    }

    override suspend fun byId(id: String): RecipeIdea? = withContext(Dispatchers.IO) {
        parseMeals(get("$baseUrl/lookup.php?i=${encoded(id)}")).firstOrNull()
    }

    private fun encoded(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun get(url: String): String = MealsHttp.get(url) ?: throw IOException("TheMealDB answered 404")

    /** `{"meals": [...]}`, or `{"meals": null}` when nothing matches. Ingredients are strIngredient1..20 + strMeasure1..20. */
    private fun parseMeals(body: String): List<RecipeIdea> {
        val meals = JSONObject(body).optJSONArray("meals") ?: return emptyList()
        return (0 until meals.length()).map { index ->
            val meal = meals.getJSONObject(index)
            RecipeIdea(
                id = meal.text("idMeal"),
                name = meal.text("strMeal"),
                category = meal.text("strCategory"),
                area = meal.text("strArea"),
                instructions = meal.text("strInstructions"),
                ingredients = (1..MAX_INGREDIENTS).mapNotNull { n ->
                    meal.text("strIngredient$n").takeIf { it.isNotBlank() }?.let { IdeaIngredient(it, meal.text("strMeasure$n")) }
                },
                sourceUrl = meal.text("strSource"),
                imageUrl = meal.text("strMealThumb")
            )
        }
    }

    /** The field as trimmed text; JSON null or missing -> "". */
    private fun JSONObject.text(key: String): String = if (isNull(key)) "" else optString(key).trim()

    private companion object {
        const val BASE_URL = "https://www.themealdb.com/api/json/v1/1"
        const val MAX_INGREDIENTS = 20
    }
}
