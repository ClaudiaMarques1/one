package app.theone.android.backend.dashboard.tour

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.theone.android.backend.database.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The tabs the app tour (#167) visits, in order. */
enum class TourStep { HOME, CALENDAR, WORKOUT, MEALS, DIARY }

/** Where the app tour is. It runs until closed once on this phone, and again after [replay]. */
class TourViewModel(private val repository: SettingsRepository) : ViewModel() {
    // Closed now, whether or not saving it works: a failed write must not keep anyone on the tour.
    private val closed = MutableStateFlow(false)
    private val replaying = MutableStateFlow(false)
    private val index = MutableStateFlow(0)

    /** The step whose popup is showing, or null. */
    val step: StateFlow<TourStep?> = combine(
        repository.observeTourSeen().catch { emit(true) },
        closed,
        replaying,
        index
    ) { seen, closedNow, replay, at -> if (replay || !(seen || closedNow)) TourStep.entries[at] else null }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun next() = index.update { (it + 1).coerceAtMost(TourStep.entries.lastIndex) }

    fun back() = index.update { (it - 1).coerceAtLeast(0) }

    fun replay() {
        index.value = 0
        replaying.value = true
    }

    fun close() {
        closed.value = true
        replaying.value = false
        index.value = 0
        viewModelScope.launch { runCatching { repository.setTourSeen() } }
    }
}
