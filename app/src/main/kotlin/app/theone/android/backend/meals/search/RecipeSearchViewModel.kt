package app.theone.android.backend.meals.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.theone.android.backend.database.meals.RecipeSearchRepository
import app.theone.android.backend.database.meals.dao.TheMealDbRepository
import app.theone.android.backend.database.meals.dto.RecipeIdea
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** What Search Recipe shows: the typed [query], and the [results] for the last [searchedFor] (null = not searched yet). */
data class RecipeSearchState(
    val query: String = "",
    val results: List<RecipeIdea> = emptyList(),
    val searchedFor: String? = null,
    val loading: Boolean = false
)

/**
 * The suggestions below the search box (#126): [recipes] from [cuisine], name and photo only. The one tapped is fetched in
 * full ([openingId]) and then [opened].
 */
data class RecipeSuggestionsState(
    val cuisine: Cuisine = Cuisine.entries.first(),
    val recipes: List<RecipeIdea> = emptyList(),
    val loading: Boolean = false,
    val openingId: String? = null,
    val opened: RecipeIdea? = null
)

/** Meals -> Recipes -> Search Recipe (#87): searches only on submit, never per keystroke. Suggests recipes until then (#126). */
class RecipeSearchViewModel(private val repository: RecipeSearchRepository = TheMealDbRepository()) : ViewModel() {
    private val _state = MutableStateFlow(RecipeSearchState())
    val state: StateFlow<RecipeSearchState> = _state

    private val _searchError = MutableStateFlow<String?>(null)
    val searchError: StateFlow<String?> = _searchError

    private val _suggestions = MutableStateFlow(RecipeSuggestionsState())
    val suggestions: StateFlow<RecipeSuggestionsState> = _suggestions

    private val _suggestionsError = MutableStateFlow<String?>(null)
    val suggestionsError: StateFlow<String?> = _suggestionsError

    /** Cuisines already looked up: switching back doesn't ask TheMealDB again. */
    private val loadedCuisines = mutableMapOf<Cuisine, List<RecipeIdea>>()

    /** Emptying the box ends the search, so the suggestions show again. */
    fun setQuery(query: String) {
        if (query.isEmpty()) {
            _state.value = RecipeSearchState()
            _searchError.value = null
        } else {
            _state.value = _state.value.copy(query = query)
        }
    }

    /** Looks the typed query up; a blank query or a search already running does nothing. */
    fun search() {
        val query = _state.value.query.trim()
        if (query.isEmpty() || _state.value.loading) return
        _state.value = _state.value.copy(loading = true)
        _searchError.value = null
        viewModelScope.launch {
            val answer = runCatching { repository.search(query) }
            // The box was emptied while this ran: nobody is waiting for it any more.
            if (!_state.value.loading) return@launch
            answer
                .onSuccess { results -> _state.value = _state.value.copy(results = results, searchedFor = query, loading = false) }
                .onFailure {
                    _state.value = _state.value.copy(loading = false)
                    _searchError.value = SEARCH_FAILED
                }
        }
    }

    fun clearSearchError() {
        _searchError.value = null
    }

    /** Called when the suggestions come on screen, so nothing is looked up before that. */
    fun showSuggestions() {
        if (_suggestions.value.recipes.isEmpty()) selectCuisine(_suggestions.value.cuisine)
    }

    /** Shows a cuisine's recipes; also the way to try again after a failure. */
    fun selectCuisine(cuisine: Cuisine) {
        val current = _suggestions.value
        if (current.loading && current.cuisine == cuisine) return
        val loaded = loadedCuisines[cuisine]
        _suggestions.value = current.copy(cuisine = cuisine, recipes = loaded.orEmpty(), loading = loaded == null)
        _suggestionsError.value = null
        if (loaded != null) return
        viewModelScope.launch {
            val answer = runCatching { repository.byArea(cuisine.mealDbArea) }
            answer.onSuccess { if (it.isNotEmpty()) loadedCuisines[cuisine] = it }
            // Another cuisine was chosen while this ran.
            if (_suggestions.value.cuisine != cuisine) return@launch
            _suggestions.value = _suggestions.value.copy(recipes = answer.getOrDefault(emptyList()), loading = false)
            if (answer.isFailure) _suggestionsError.value = SEARCH_FAILED
        }
    }

    /** Fetches the tapped suggestion in full, then opens it. One at a time. */
    fun openSuggestion(idea: RecipeIdea) {
        if (_suggestions.value.openingId != null) return
        _suggestions.value = _suggestions.value.copy(openingId = idea.id)
        _suggestionsError.value = null
        viewModelScope.launch {
            val recipe = runCatching { repository.byId(idea.id) }.getOrNull()
            _suggestions.value = _suggestions.value.copy(openingId = null, opened = recipe)
            if (recipe == null) _suggestionsError.value = OPEN_FAILED
        }
    }

    fun closeSuggestion() {
        _suggestions.value = _suggestions.value.copy(opened = null)
    }

    companion object {
        const val SEARCH_FAILED = "Couldn't reach TheMealDB. Check your connection and try again."
        const val OPEN_FAILED = "Couldn't open that recipe. Check your connection and try again."
    }
}
