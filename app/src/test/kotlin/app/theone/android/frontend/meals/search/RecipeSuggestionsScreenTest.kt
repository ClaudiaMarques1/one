package app.theone.android.frontend.meals.search

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import app.theone.android.backend.database.meals.FakeRecipeSearchRepository
import app.theone.android.backend.database.meals.dto.RecipeIdea
import app.theone.android.backend.meals.search.RecipeSearchViewModel
import app.theone.android.frontend.shared.theme.NeutralTheme
import app.theone.android.frontend.shared.theme.OneTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Suggested recipes below the search box (#126), over the fake repository. */
@RunWith(RobolectricTestRunner::class)
class RecipeSuggestionsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val chinese = (1..12).map { RecipeIdea(id = "i$it", name = "Noodles $it.", area = "Chinese") }
    private val greek = RecipeIdea(id = "g", name = "Moussaka", area = "Greek")
    private val korean = RecipeIdea(id = "k", name = "Bibimbap", area = "Korean")
    private val viewModel =
        RecipeSearchViewModel(FakeRecipeSearchRepository(chinese + greek + korean))

    private fun open() {
        compose.setContent {
            val state by viewModel.state.collectAsState()
            val error by viewModel.searchError.collectAsState()
            val suggestions by viewModel.suggestions.collectAsState()
            val suggestionsError by viewModel.suggestionsError.collectAsState()
            OneTheme(darkTheme = false) {
                NeutralTheme {
                    RecipeSearchContent(
                        state = state,
                        error = error,
                        onQueryChange = viewModel::setQuery,
                        onSearch = viewModel::search,
                        onOpenIdea = {},
                        suggestions = suggestions,
                        suggestionsError = suggestionsError,
                        onShowSuggestions = viewModel::showSuggestions,
                        onSelectCuisine = viewModel::selectCuisine,
                        onOpenSuggestion = viewModel::openSuggestion
                    )
                }
            }
        }
    }

    @Test
    fun `the first cuisine shows 10 recipes, and Show more the rest`() {
        open()

        compose.onNodeWithText("Noodles 10.").assertExists()
        compose.onNodeWithText("Noodles 11.").assertDoesNotExist()
        compose.onNodeWithText("Show more").performScrollTo().performClick()

        compose.onNodeWithText("Noodles 12.").assertExists()
        compose.onNodeWithText("Show more").assertDoesNotExist()
    }

    @Test
    fun `choosing a cuisine shows its recipes, and tapping one opens it`() {
        open()
        compose.onNodeWithText("Greek").performScrollTo().performClick()

        compose.onNodeWithText("Noodles 1.").assertDoesNotExist()
        compose.onNodeWithText("Moussaka").performScrollTo().performClick()

        compose.runOnIdle { assertEquals("Moussaka", viewModel.suggestions.value.opened?.name) }
    }

    @Test
    fun `the app's own cuisines are in the row`() {
        open()
        compose.onNodeWithText("German").assertExists()
        compose.onNodeWithText("Lebanese").assertExists()
        compose.onNodeWithText("Korean").performScrollTo().performClick()

        compose.onNodeWithText("Bibimbap").assertExists()
    }

    @Test
    fun `search results replace the suggestions until the box is emptied`() {
        open()
        val box = compose.onNode(hasSetTextAction())
        box.performTextInput("moussaka")
        box.performImeAction()

        compose.onNodeWithText("Moussaka").assertExists()
        compose.onNodeWithText("Suggested recipes").assertDoesNotExist()
        box.performTextClearance()

        compose.onNodeWithText("Suggested recipes").assertExists()
    }
}
