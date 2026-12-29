package app.theone.android.backend.database.meals

import app.theone.android.backend.database.meals.dto.RecipeIdea

/** In-memory [RecipeSearchRepository]: name contains the query, case ignored. Set [failNext] to make the next search throw. */
class FakeRecipeSearchRepository(private val ideas: List<RecipeIdea> = emptyList()) : RecipeSearchRepository {
    var failNext: Throwable? = null
    val queries = mutableListOf<String>()

    override suspend fun search(query: String): List<RecipeIdea> {
        queries += query
        failNext?.let {
            failNext = null
            throw it
        }
        return ideas.filter { it.name.contains(query, ignoreCase = true) }
    }
}
