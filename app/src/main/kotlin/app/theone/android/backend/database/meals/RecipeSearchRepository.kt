package app.theone.android.backend.database.meals

import app.theone.android.backend.database.meals.dto.RecipeIdea

/** Looks recipes up for Search Recipe (#87). Every call throws when the lookup fails. Tests pass a fake. */
interface RecipeSearchRepository {
    /** Recipes whose name matches [query]; empty when there are none. */
    suspend fun search(query: String): List<RecipeIdea>

    /** Recipes from one cuisine (#126), with only their id, name, area and photo: [byId] has the rest. */
    suspend fun byArea(area: String): List<RecipeIdea>

    /** The full recipe, or null when it doesn't exist (any more). */
    suspend fun byId(id: String): RecipeIdea?
}
