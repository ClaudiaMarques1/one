package app.theone.android.backend.database.meals

import app.theone.android.backend.database.meals.dto.RecipeIdea

/**
 * In-memory [RecipeSearchRepository]: search matches part of the name, case ignored. Set [failNext] to make the next call
 * throw, or [beforeAnswer] to hold calls back.
 */
class FakeRecipeSearchRepository(private val ideas: List<RecipeIdea> = emptyList()) : RecipeSearchRepository {
    var failNext: Throwable? = null
    var beforeAnswer: suspend (request: String) -> Unit = {}
    val queries = mutableListOf<String>()
    val areas = mutableListOf<String>()

    override suspend fun search(query: String): List<RecipeIdea> {
        queries += query
        answer(query)
        return ideas.filter { it.name.contains(query, ignoreCase = true) }
    }

    override suspend fun byArea(area: String): List<RecipeIdea> {
        areas += area
        answer(area)
        return ideas.filter { it.area == area }.map { RecipeIdea(id = it.id, name = it.name, area = it.area, imageUrl = it.imageUrl) }
    }

    override suspend fun byId(id: String): RecipeIdea? {
        answer(id)
        return ideas.find { it.id == id }
    }

    private suspend fun answer(request: String) {
        beforeAnswer(request)
        failNext?.let {
            failNext = null
            throw it
        }
    }
}
