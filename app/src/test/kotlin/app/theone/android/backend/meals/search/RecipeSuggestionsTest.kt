package app.theone.android.backend.meals.search

import app.theone.android.backend.database.meals.FakeRecipeSearchRepository
import app.theone.android.backend.database.meals.dto.IdeaIngredient
import app.theone.android.backend.database.meals.dto.RecipeIdea
import app.theone.android.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

/** The suggestions below the search box (#126). */
class RecipeSuggestionsTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val pasta = RecipeIdea(id = "1", name = "Pasta", area = "Chinese", ingredients = listOf(IdeaIngredient("Flour", "200g")))
    private val ramen = RecipeIdea(id = "2", name = "Ramen", area = "Japanese")
    private val quiche = RecipeIdea(id = "3", name = "Quiche", area = "France")
    private val repository = FakeRecipeSearchRepository(listOf(pasta, ramen, quiche))
    private val viewModel by lazy { RecipeSearchViewModel(repository) }
    private val names get() = viewModel.suggestions.value.recipes.map { it.name }

    @Test
    fun `nothing is looked up until the suggestions show`() {
        viewModel.setQuery("pasta")
        assertTrue(repository.areas.isEmpty())

        viewModel.showSuggestions()

        assertEquals(Cuisine.CHINESE, viewModel.suggestions.value.cuisine)
        assertEquals(listOf("Pasta"), names)
    }

    @Test
    fun `a cuisine is asked for by TheMealDB's own label`() {
        viewModel.selectCuisine(Cuisine.FRENCH)

        assertEquals(listOf("France"), repository.areas)
        assertEquals(listOf("Quiche"), names)
    }

    @Test
    fun `switching back to a cuisine doesn't look it up again`() {
        viewModel.selectCuisine(Cuisine.CHINESE)
        viewModel.selectCuisine(Cuisine.JAPANESE)
        viewModel.selectCuisine(Cuisine.CHINESE)
        viewModel.showSuggestions()

        assertEquals(listOf("Chinese", "Japanese"), repository.areas)
        assertEquals(listOf("Pasta"), names)
    }

    @Test
    fun `a slow answer doesn't replace the cuisine chosen after it`() {
        val chinese = CompletableDeferred<Unit>()
        repository.beforeAnswer = { if (it == "Chinese") chinese.await() }

        viewModel.selectCuisine(Cuisine.CHINESE)
        assertTrue(viewModel.suggestions.value.loading)
        viewModel.selectCuisine(Cuisine.JAPANESE)
        chinese.complete(Unit)

        assertEquals(listOf("Ramen"), names)
        assertFalse(viewModel.suggestions.value.loading)
    }

    @Test
    fun `a failed lookup sets the error, and choosing the cuisine again retries`() {
        repository.failNext = IOException("offline")
        viewModel.showSuggestions()

        assertEquals(RecipeSearchViewModel.SEARCH_FAILED, viewModel.suggestionsError.value)
        assertFalse(viewModel.suggestions.value.loading)

        viewModel.selectCuisine(Cuisine.CHINESE)

        assertNull(viewModel.suggestionsError.value)
        assertEquals(listOf("Pasta"), names)
    }

    @Test
    fun `opening a suggestion fetches the full recipe`() {
        viewModel.showSuggestions()
        val listed = viewModel.suggestions.value.recipes.single()
        assertTrue(listed.ingredients.isEmpty())

        viewModel.openSuggestion(listed)

        assertEquals(pasta, viewModel.suggestions.value.opened)
        assertNull(viewModel.suggestions.value.openingId)

        viewModel.closeSuggestion()
        assertNull(viewModel.suggestions.value.opened)
    }

    @Test
    fun `a suggestion that can't be fetched keeps the list and says so`() {
        viewModel.showSuggestions()
        repository.failNext = IOException("offline")

        viewModel.openSuggestion(pasta)

        assertEquals(RecipeSearchViewModel.OPEN_FAILED, viewModel.suggestionsError.value)
        assertNull(viewModel.suggestions.value.opened)
        assertNull(viewModel.suggestions.value.openingId)
        assertEquals(listOf("Pasta"), names)
    }

    @Test
    fun `emptying the search box ends the search, also one still running`() {
        viewModel.setQuery("ramen")
        viewModel.search()
        assertEquals("ramen", viewModel.state.value.searchedFor)
        viewModel.setQuery("")
        assertEquals(RecipeSearchState(), viewModel.state.value)

        val answer = CompletableDeferred<Unit>()
        repository.beforeAnswer = { answer.await() }
        viewModel.setQuery("pasta")
        viewModel.search()
        viewModel.setQuery("")
        answer.complete(Unit)

        assertEquals(RecipeSearchState(), viewModel.state.value)
    }
}
