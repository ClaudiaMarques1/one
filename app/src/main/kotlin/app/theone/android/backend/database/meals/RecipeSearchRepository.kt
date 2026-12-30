package app.theone.android.backend.database.meals

import app.theone.android.backend.database.meals.dto.RecipeIdea

/** Looks recipes up by name for Search Recipe (#87). Tests pass a fake. */
interface RecipeSearchRepository {
    /** Recipes whose name matches [query]; empty when there are none. Throws when the lookup fails. */
    suspend fun search(query: String): List<RecipeIdea>
}
