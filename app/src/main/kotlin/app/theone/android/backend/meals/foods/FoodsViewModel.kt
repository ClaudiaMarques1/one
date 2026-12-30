package app.theone.android.backend.meals.foods

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.theone.android.backend.database.meals.FoodLookupRepository
import app.theone.android.backend.database.meals.FoodsRepository
import app.theone.android.backend.database.meals.dao.FirestoreFoodsRepository
import app.theone.android.backend.database.meals.dao.OpenFoodFactsRepository
import app.theone.android.backend.database.meals.dto.FoodDraft
import app.theone.android.backend.database.meals.dto.SavedFood
import app.theone.android.backend.database.meals.dto.sameBarcode
import app.theone.android.backend.database.meals.dto.toDraft
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

/** The food form: what it's filled with, and a line on where that came from. */
data class FoodForm(val draft: FoodDraft, val note: String? = null)

/** The typed [query], and what Open Food Facts found for [searchedFor] (null = not searched yet). */
data class FoodLookupState(
    val query: String = "",
    val results: List<FoodDraft> = emptyList(),
    val searchedFor: String? = null,
    val loading: Boolean = false,
    val form: FoodForm? = null,
    /** A food just saved, or one of the user's own that was scanned: the screen picks it, then calls [FoodsViewModel.arrivalHandled]. */
    val arrived: SavedFood? = null,
    val arrivedByScan: Boolean = false
)

/** The user's foods (#89): added by hand, found by words, or scanned. */
class FoodsViewModel(
    private val repository: FoodsRepository = FirestoreFoodsRepository(),
    private val lookup: FoodLookupRepository = OpenFoodFactsRepository()
) : ViewModel() {
    private val _foodsError = MutableStateFlow<String?>(null)
    val foodsError: StateFlow<String?> = _foodsError

    /** A failed lookup, shown in the list with Try again. */
    private val _lookupError = MutableStateFlow<String?>(null)
    val lookupError: StateFlow<String?> = _lookupError

    private val _state = MutableStateFlow(FoodLookupState())
    val state: StateFlow<FoodLookupState> = _state

    private var retry: () -> Unit = {}

    val foods: StateFlow<List<SavedFood>> = repository.observeFoods()
        .catch { e -> _foodsError.value = e.message }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setQuery(query: String) {
        _state.value = _state.value.copy(query = query)
        _lookupError.value = null
    }

    /** Looks the typed words up; a blank query or a lookup already running does nothing. */
    fun search() {
        val query = _state.value.query.trim()
        if (query.isEmpty()) return
        runLookup(::search) {
            val results = lookup.search(query)
            _state.value = _state.value.copy(results = results, searchedFor = query)
        }
    }

    /** A scanned barcode: one of the user's foods, else Open Food Facts, else the empty form with the code kept. */
    fun onBarcode(barcode: String) {
        val own = foods.value.firstOrNull { sameBarcode(it.barcode, barcode) }
        if (own != null) {
            _state.value = _state.value.copy(arrived = own, arrivedByScan = true)
            return
        }
        runLookup({ onBarcode(barcode) }) {
            val found = lookup.findByBarcode(barcode)
            val form = if (found == null) FoodForm(FoodDraft(barcode = barcode), NOT_FOUND) else FoodForm(found, CHECK_LABEL)
            _state.value = _state.value.copy(form = form)
        }
    }

    fun retryLookup() = retry()

    fun onScannerFailed() {
        _lookupError.value = null
        _foodsError.value = SCANNER_FAILED
    }

    /** The empty form, with the typed words as the name. */
    fun addByHand() = openForm(FoodForm(FoodDraft(name = _state.value.query.trim())))

    /** A search result, to check before it is saved; one saved earlier opens with the user's own values. */
    fun openResult(result: FoodDraft) {
        val own = foods.value.firstOrNull { sameBarcode(it.barcode, result.barcode) }
        openForm(if (own != null) FoodForm(own.toDraft()) else FoodForm(result, CHECK_LABEL))
    }

    fun edit(food: SavedFood) = openForm(FoodForm(food.toDraft()))

    fun closeForm() {
        _state.value = _state.value.copy(form = null)
    }

    fun save(draft: FoodDraft) {
        // The id is made here, so the food can be picked at once, also offline.
        val food = draft.copy(id = draft.id.ifEmpty { UUID.randomUUID().toString() }).toSaved() ?: return
        _state.value = _state.value.copy(form = null, arrived = food, arrivedByScan = false)
        launchCatching { repository.saveFood(food) }
    }

    fun setFavourite(food: SavedFood, favourite: Boolean) {
        launchCatching { repository.saveFood(food.copy(favourite = favourite)) }
    }

    /** Relabels the food's values: without its density, grams can't be converted to millilitres. */
    fun setUnit(food: SavedFood, unit: String) {
        launchCatching { repository.saveFood(food.copy(unit = unit)) }
    }

    fun delete(id: String) {
        closeForm()
        launchCatching { repository.deleteFood(id) }
    }

    fun arrivalHandled() {
        _state.value = _state.value.copy(arrived = null)
    }

    fun clearFoodsError() {
        _foodsError.value = null
    }

    private fun openForm(form: FoodForm) {
        _state.value = _state.value.copy(form = form)
    }

    private fun runLookup(again: () -> Unit, block: suspend () -> Unit) {
        if (_state.value.loading) return
        retry = again
        _lookupError.value = null
        _state.value = _state.value.copy(loading = true)
        viewModelScope.launch {
            runCatching { block() }.onFailure { _lookupError.value = LOOKUP_FAILED }
            _state.value = _state.value.copy(loading = false)
        }
    }

    private fun launchCatching(block: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { block() }.onFailure { _foodsError.value = it.message }
        }
    }

    companion object {
        const val LOOKUP_FAILED = "Couldn't reach Open Food Facts. Check your connection and try again."
        const val SCANNER_FAILED = "Couldn't open the scanner. It needs Google Play services and downloads on first use."
        const val CHECK_LABEL = "From Open Food Facts, where anyone can add products. Check the values against the label."
        const val NOT_FOUND = "This barcode isn't in Open Food Facts. Fill in the label once and the next scan finds it."
    }
}
