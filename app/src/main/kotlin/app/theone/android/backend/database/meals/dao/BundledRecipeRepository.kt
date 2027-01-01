package app.theone.android.backend.database.meals.dao

import app.theone.android.backend.database.meals.RecipeSearchRepository
import app.theone.android.backend.database.meals.dto.RecipeIdea
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The app's own recipes (#178) together with an [online] source. Own recipes work offline: a search that finds some
 * of them still answers when [online] can't be reached.
 */
class BundledRecipeRepository(
    content: () -> List<RecipeIdea>,
    private val online: RecipeSearchRepository = TheMealDbRepository()
) : RecipeSearchRepository {
    private val recipes by lazy(content)

    private suspend fun own(): List<RecipeIdea> = withContext(Dispatchers.IO) { recipes }

    /** Matches the name or the cuisine, so "korean" finds them all. */
    override suspend fun search(query: String): List<RecipeIdea> {
        val wanted = query.trim()
        val matches = own().filter { it.name.contains(wanted, ignoreCase = true) || it.area.equals(wanted, ignoreCase = true) }
        val found = try {
            online.search(query)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (matches.isEmpty()) throw e
            emptyList()
        }
        return matches + found
    }

    override suspend fun byArea(area: String): List<RecipeIdea> =
        own().filter { it.area == area }.ifEmpty { online.byArea(area) }

    override suspend fun byId(id: String): RecipeIdea? = own().firstOrNull { it.id == id } ?: online.byId(id)
}
