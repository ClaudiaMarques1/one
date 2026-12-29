package app.theone.android.dashboard.guides.backend

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.theone.android.backend.database.dashboard.dto.NutritionContent
import app.theone.android.backend.database.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Tips and nutrition guides (#94): the bundled [content], which tip the card is on, and the saved tip and
 * guide ids (local settings). Screens build it with `nutritionViewModel()` (dashboard/guides/frontend);
 * NutritionText turns this into what the cards say.
 */
class NutritionViewModel(
    private val settingsRepository: SettingsRepository,
    val content: NutritionContent
) : ViewModel() {
    private val _nutritionError = MutableStateFlow<String?>(null)
    val nutritionError: StateFlow<String?> = _nutritionError

    private val _tipIndex = MutableStateFlow(0)

    /** Counts up with Next tip; NutritionText.tipCard loops it over today's order. */
    val tipIndex: StateFlow<Int> = _tipIndex

    val savedTipIds: StateFlow<Set<String>> = settingsRepository.observeSavedTipIds()
        .catch { e -> _nutritionError.value = e.message }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val savedGuideIds: StateFlow<Set<String>> = settingsRepository.observeSavedGuideIds()
        .catch { e -> _nutritionError.value = e.message }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    fun nextTip() {
        _tipIndex.update { it + 1 }
    }

    fun toggleTipSaved(id: String) {
        viewModelScope.launch {
            runCatching {
                val current = settingsRepository.observeSavedTipIds().first()
                settingsRepository.setSavedTipIds(NutritionText.toggle(current, id))
            }.onFailure { _nutritionError.value = it.message }
        }
    }

    fun toggleGuideSaved(id: String) {
        viewModelScope.launch {
            runCatching {
                val current = settingsRepository.observeSavedGuideIds().first()
                settingsRepository.setSavedGuideIds(NutritionText.toggle(current, id))
            }.onFailure { _nutritionError.value = it.message }
        }
    }

    fun clearNutritionError() {
        _nutritionError.value = null
    }
}
