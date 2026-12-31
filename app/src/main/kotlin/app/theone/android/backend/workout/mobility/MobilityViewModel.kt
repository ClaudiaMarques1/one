package app.theone.android.backend.workout.mobility

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.theone.android.backend.database.workout.dto.MobilityCategory
import app.theone.android.backend.database.workout.dto.MobilityRoutine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** The Mobility tab and its routine page (#111). [content] is the bundled routines, loaded by the screen. */
class MobilityViewModel(
    content: Flow<List<MobilityRoutine>>,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle()
) : ViewModel() {
    val routines: StateFlow<List<MobilityRoutine>> = content
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val category = savedStateHandle.getStateFlow(KEY_CATEGORY, MobilityCategory.YOGA.name)
    private val query = savedStateHandle.getStateFlow(KEY_QUERY, "")

    val list: StateFlow<MobilityListState> = combine(routines, category, query) { routines, category, query ->
        mobilityList(routines, MobilityCategory.valueOf(category), query)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MobilityListState())

    /** Picking a category also ends a search. */
    fun selectCategory(selected: MobilityCategory) {
        savedStateHandle[KEY_QUERY] = ""
        savedStateHandle[KEY_CATEGORY] = selected.name
    }

    fun setQuery(text: String) {
        savedStateHandle[KEY_QUERY] = text
    }

    private companion object {
        const val KEY_CATEGORY = "mobilityCategory"
        const val KEY_QUERY = "mobilityQuery"
    }
}
