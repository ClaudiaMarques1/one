package app.theone.android.backend.database.meals

import app.theone.android.backend.database.meals.dao.BundledRecipeRepository
import app.theone.android.backend.database.meals.dto.RecipeIdea
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class BundledRecipeRepositoryTest {
    private val own = RecipeIdea(id = "app-ko-bibimbap", name = "Bibimbap", area = "Korean")
    private val remote = RecipeIdea(id = "1", name = "Rice bowl", area = "Japanese")

    private class Online(private val answer: List<RecipeIdea>, private val offline: Boolean = false) : RecipeSearchRepository {
        private fun answer() = if (offline) throw IOException("offline") else answer

        override suspend fun search(query: String) = answer()

        override suspend fun byArea(area: String) = answer()

        override suspend fun byId(id: String) = answer().firstOrNull { it.id == id }
    }

    private fun repository(offline: Boolean = false) = BundledRecipeRepository({ listOf(own) }, Online(listOf(remote), offline))

    @Test
    fun `own cuisines come from the app, the others from online`() = runTest {
        assertEquals(listOf(own), repository(offline = true).byArea("Korean"))
        assertEquals(listOf(remote), repository().byArea("Japanese"))
        assertEquals(own, repository(offline = true).byId("app-ko-bibimbap"))
        assertEquals(remote, repository().byId("1"))
    }

    @Test
    fun `search finds own recipes by name or cuisine, before the online ones`() = runTest {
        assertEquals(listOf(own, remote), repository().search(" BIBIM "))
        assertEquals(listOf(own, remote), repository().search("korean"))
        assertEquals(listOf(remote), repository().search("rice"))
    }

    @Test
    fun `offline, a search still finds own recipes and otherwise fails`() = runTest {
        assertEquals(listOf(own), repository(offline = true).search("bibim"))
        assertTrue(runCatching { repository(offline = true).search("pizza") }.isFailure)
    }
}
