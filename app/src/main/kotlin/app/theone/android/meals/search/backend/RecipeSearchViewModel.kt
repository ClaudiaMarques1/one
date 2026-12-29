package app.theone.android.meals.search.backend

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

/** Meals -> Recipes -> Search Recipe (#87): searches only on submit, never per keystroke. */
class RecipeSearchViewModel(private val repository: RecipeSearchRepository = TheMealDbRepository()) : ViewModel() {
    private val _state = MutableStateFlow(RecipeSearchState())
    val state: StateFlow<RecipeSearchState> = _state

    private val _searchError = MutableStateFlow<String?>(null)
    val searchError: StateFlow<String?> = _searchError

    fun setQuery(query: String) {
        _state.value = _state.value.copy(query = query)
    }

    /** Looks the typed query up; a blank query or a search already running does nothing. */
    fun search() {
        val query = _state.value.query.trim()
        if (query.isEmpty() || _state.value.loading) return
        _state.value = _state.value.copy(loading = true)
        _searchError.value = null
        viewModelScope.launch {
            runCatching { repository.search(query) }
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

    companion object {
        const val SEARCH_FAILED = "Couldn't reach TheMealDB. Check your connection and try again."
    }
}
