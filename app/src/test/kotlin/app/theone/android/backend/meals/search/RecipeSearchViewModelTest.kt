package app.theone.android.backend.meals.search

import app.theone.android.backend.database.meals.FakeRecipeSearchRepository
import app.theone.android.backend.database.meals.dto.RecipeIdea
import app.theone.android.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class RecipeSearchViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val teriyaki = RecipeIdea(id = "1", name = "Chicken Teriyaki", category = "Chicken", area = "Japanese")
    private val curry = RecipeIdea(id = "2", name = "Lamb Curry", category = "Lamb", area = "Indian")
    private val repository = FakeRecipeSearchRepository(listOf(teriyaki, curry))
    private val viewModel by lazy { RecipeSearchViewModel(repository) }

    @Test
    fun `typing doesn't search - only search() does`() {
        viewModel.setQuery("chicken")

        assertTrue(repository.queries.isEmpty())
        assertNull(viewModel.state.value.searchedFor)

        viewModel.search()

        assertEquals(listOf("chicken"), repository.queries)
        assertEquals(listOf(teriyaki), viewModel.state.value.results)
        assertEquals("chicken", viewModel.state.value.searchedFor)
        assertFalse(viewModel.state.value.loading)
    }

    @Test
    fun `the query is trimmed and a blank one is ignored`() {
        viewModel.setQuery("   ")
        viewModel.search()
        assertTrue(repository.queries.isEmpty())

        viewModel.setQuery("  curry ")
        viewModel.search()
        assertEquals(listOf("curry"), repository.queries)
        assertEquals(listOf(curry), viewModel.state.value.results)
    }

    @Test
    fun `no match gives empty results for that query`() {
        viewModel.setQuery("zzzz")
        viewModel.search()

        assertEquals(emptyList<RecipeIdea>(), viewModel.state.value.results)
        assertEquals("zzzz", viewModel.state.value.searchedFor)
    }

    @Test
    fun `a failed search sets the error and keeps the last results`() {
        viewModel.setQuery("chicken")
        viewModel.search()
        repository.failNext = IOException("offline")

        viewModel.setQuery("curry")
        viewModel.search()

        assertEquals(RecipeSearchViewModel.SEARCH_FAILED, viewModel.searchError.value)
        assertEquals(listOf(teriyaki), viewModel.state.value.results)
        assertEquals("chicken", viewModel.state.value.searchedFor)
        assertFalse(viewModel.state.value.loading)
    }

    @Test
    fun `a new search clears the error`() {
        repository.failNext = IOException("offline")
        viewModel.setQuery("curry")
        viewModel.search()
        assertEquals(RecipeSearchViewModel.SEARCH_FAILED, viewModel.searchError.value)

        viewModel.search()

        assertNull(viewModel.searchError.value)
        assertEquals(listOf(curry), viewModel.state.value.results)
    }
}
