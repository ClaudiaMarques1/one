package app.theone.android.meals.search.backend

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * [RecipeSearchRepository] on TheMealDB's free API (#87). Key `1` is TheMealDB's public test key, not a
 * secret; a public release needs a supporter key instead. Plain `HttpURLConnection` + `org.json`, like
 * the exercise catalog - no HTTP library.
 */
class TheMealDbRepository(private val baseUrl: String = BASE_URL) : RecipeSearchRepository {
    override suspend fun search(query: String): List<RecipeIdea> = withContext(Dispatchers.IO) {
        parseMeals(get("$baseUrl/search.php?s=${URLEncoder.encode(query.trim(), "UTF-8")}"))
    }

    private fun get(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.setRequestProperty("User-Agent", USER_AGENT)
            connection.setRequestProperty("Accept", "application/json")
            val code = connection.responseCode
            if (code != HttpURLConnection.HTTP_OK) throw IOException("TheMealDB answered $code")
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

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
                sourceUrl = meal.text("strSource")
            )
        }
    }

    /** The field as trimmed text; JSON null or missing -> "". */
    private fun JSONObject.text(key: String): String = if (isNull(key)) "" else optString(key).trim()

    private companion object {
        const val BASE_URL = "https://www.themealdb.com/api/json/v1/1"
        const val USER_AGENT = "One/1.0 (+https://github.com/ClaudiaMarques1/one)"
        const val TIMEOUT_MS = 10_000
        const val MAX_INGREDIENTS = 20
    }
}
