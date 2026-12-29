package app.theone.android.backend.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.theone.android.backend.database.meals.dto.MealSettings
import app.theone.android.backend.database.settings.SettingsRepository
import app.theone.android.backend.database.settings.dao.DEFAULT_MUSIC_APP
import app.theone.android.backend.database.settings.dao.DEFAULT_VIBRATE_ON_REST_END
import app.theone.android.backend.database.settings.dto.DEFAULT_THEME_MODE
import app.theone.android.backend.database.settings.dto.ThemeMode
import app.theone.android.backend.database.settings.dto.Units
import app.theone.android.backend.database.settings.dto.WeekStart
import app.theone.android.backend.database.workout.dto.DEFAULT_REST_SECONDS
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// The repository needs a Context, so there's no default argument - screens build this through a
// viewModelFactory with the application context (`settingsViewModel()` in settings/frontend).
class SettingsViewModel(private val repository: SettingsRepository) : ViewModel() {
    private val _settingsError = MutableStateFlow<String?>(null)
    val settingsError: StateFlow<String?> = _settingsError

    val vibrateOnRestEnd: StateFlow<Boolean> = repository.observeVibrateOnRestEnd()
        .catch { e -> _settingsError.value = e.message }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DEFAULT_VIBRATE_ON_REST_END)

    fun setVibrateOnRestEnd(enabled: Boolean) {
        viewModelScope.launch {
            runCatching { repository.setVibrateOnRestEnd(enabled) }
                .onFailure { _settingsError.value = it.message }
        }
    }

    /** Settings -> Workout -> Default rest timer (#93). */
    val defaultRestSeconds: StateFlow<Int> = repository.observeDefaultRestSeconds()
        .catch { e -> _settingsError.value = e.message }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DEFAULT_REST_SECONDS)

    fun setDefaultRestSeconds(seconds: Int) {
        viewModelScope.launch {
            runCatching { repository.setDefaultRestSeconds(seconds) }
                .onFailure { _settingsError.value = it.message }
        }
    }

    /** Settings -> Workout -> Music app (#124). */
    val musicApp: StateFlow<String> = repository.observeMusicApp()
        .catch { e -> _settingsError.value = e.message }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DEFAULT_MUSIC_APP)

    fun setMusicApp(packageName: String) {
        viewModelScope.launch {
            runCatching { repository.setMusicApp(packageName) }
                .onFailure { _settingsError.value = it.message }
        }
    }

    /** Units of measure (#83), set from the Workout, Meals and Diary sections. */
    val units: StateFlow<Units> = repository.observeUnits()
        .catch { e -> _settingsError.value = e.message }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Units())

    fun setUnits(units: Units) {
        viewModelScope.launch {
            runCatching { repository.setUnits(units) }
                .onFailure { _settingsError.value = it.message }
        }
    }

    val dndDuringWorkout: StateFlow<Boolean> = repository.observeDndDuringWorkout()
        .catch { e -> _settingsError.value = e.message }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun setDndDuringWorkout(enabled: Boolean) {
        viewModelScope.launch {
            runCatching { repository.setDndDuringWorkout(enabled) }
                .onFailure { _settingsError.value = it.message }
        }
    }

    val themeMode: StateFlow<ThemeMode> = repository.observeThemeMode()
        .catch { e -> _settingsError.value = e.message }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DEFAULT_THEME_MODE)

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            runCatching { repository.setThemeMode(mode) }
                .onFailure { _settingsError.value = it.message }
        }
    }

    val mealSettings: StateFlow<MealSettings> = repository.observeMealSettings()
        .catch { e -> _settingsError.value = e.message }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MealSettings())

    val weekStart: StateFlow<WeekStart> = repository.observeWeekStart()
        .catch { e -> _settingsError.value = e.message }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WeekStart.fromLocale())

    fun setWeekStart(weekStart: WeekStart) {
        viewModelScope.launch {
            runCatching { repository.setWeekStart(weekStart) }
                .onFailure { _settingsError.value = it.message }
        }
    }

    fun setMealSettings(settings: MealSettings) {
        viewModelScope.launch {
            runCatching { repository.setMealSettings(settings) }
                .onFailure { _settingsError.value = it.message }
        }
    }

    fun clearSettingsError() {
        _settingsError.value = null
    }
}
