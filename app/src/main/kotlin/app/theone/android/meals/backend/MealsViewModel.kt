package app.theone.android.meals.backend

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.theone.android.backend.database.meals.MealsRepository
import app.theone.android.backend.database.meals.dao.FirestoreMealsRepository
import app.theone.android.backend.database.meals.dto.FavouriteMeal
import app.theone.android.backend.database.meals.dto.FoodPortion
import app.theone.android.backend.database.meals.dto.MAX_WATER_GLASSES
import app.theone.android.backend.database.meals.dto.MealSettings
import app.theone.android.backend.database.meals.dto.MealSlot
import app.theone.android.backend.database.meals.dto.PlannedMeal
import app.theone.android.backend.database.meals.dto.Recipe
import app.theone.android.backend.database.meals.dto.toPlannedMeal
import app.theone.android.backend.database.settings.SettingsRepository
import app.theone.android.backend.database.workout.CardioRepository
import app.theone.android.backend.database.workout.StrengthRepository
import app.theone.android.backend.database.workout.dao.FirestoreCardioRepository
import app.theone.android.backend.database.workout.dao.FirestoreStrengthRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// The settings repository needs a Context, so there's no default for it - the screen builds this
// through a viewModelFactory (`mealsViewModel()` in meals/frontend), like settingsViewModel().
@OptIn(ExperimentalCoroutinesApi::class)
class MealsViewModel(
    private val settingsRepository: SettingsRepository,
    private val repository: MealsRepository = FirestoreMealsRepository(),
    // Training day = a workout logged for the date, read the same way Calendar does, until workout
    // scheduling exists.
    private val strengthRepository: StrengthRepository = FirestoreStrengthRepository(),
    private val today: LocalDate = LocalDate.now(),
    // Turns a session's createdAt into a time of day for the timeline's workout row.
    private val zone: ZoneId = ZoneId.systemDefault(),
    // A saved cardio course makes a training day too (#85).
    private val cardioRepository: CardioRepository = FirestoreCardioRepository()
) : ViewModel() {
    private val _mealsError = MutableStateFlow<String?>(null)
    val mealsError: StateFlow<String?> = _mealsError

    // The day on screen, shared by both Today views: the checklist's day arrows and the timeline's
    // week strip and week arrows all move it.
    private val date = MutableStateFlow(today.toString())

    val mealSettings: StateFlow<MealSettings> = settingsRepository.observeMealSettings()
        .catch { e -> _mealsError.value = e.message }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MealSettings())

    /** The selected day's week (7 dates from the week-start setting) and which of them hold meals. */
    val week: StateFlow<MealsWeek> = combine(date, settingsRepository.observeWeekStart()) { dateKey, weekStart ->
        weekOf(LocalDate.parse(dateKey), weekStart).map { it.toString() }
    }
        .distinctUntilChanged()
        .flatMapLatest { days ->
            repository.observeMealDates(days.first(), days.last()).map { dates -> MealsWeek(days, dates) }
        }
        .catch { e -> _mealsError.value = e.message }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MealsWeek())

    fun selectDate(dateKey: String) {
        date.value = dateKey
    }

    fun showPreviousWeek() = shiftDay(-7)

    fun showNextWeek() = shiftDay(7)

    /** Today's key, so the screen can label the day ("Today", "Tomorrow", ...). */
    val todayKey: String = today.toString()

    fun showPreviousDay() = shiftDay(-1)

    fun showNextDay() = shiftDay(1)

    fun showToday() {
        date.value = todayKey
    }

    private fun shiftDay(delta: Long) {
        date.value = LocalDate.parse(date.value).plusDays(delta).toString()
    }

    val day: StateFlow<MealsDay> = date.flatMapLatest { dateKey ->
        combine(
            repository.observeMeals(dateKey),
            repository.observeWaterGlasses(dateKey),
            settingsRepository.observeMealSettings(),
            loggedWorkouts(strengthRepository, cardioRepository),
            repository.observeRestDayChoice(dateKey)
        ) { meals, water, settings, workouts, restDayChoice ->
            val workout = workouts.firstOrNull { it.date == dateKey }
            buildMealsDay(
                date = dateKey,
                meals = meals,
                settings = settings,
                workoutName = workout?.name,
                waterGlasses = water,
                workoutMinutes = workout?.let {
                    val time = Instant.ofEpochMilli(it.createdAt).atZone(zone).toLocalTime()
                    time.hour * 60 + time.minute
                },
                restDayChoice = restDayChoice
            )
        }
    }
        .catch { e -> _mealsError.value = e.message }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MealsDay(date = today.toString()))

    val favourites: StateFlow<List<FavouriteMeal>> = repository.observeFavourites()
        .catch { e -> _mealsError.value = e.message }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun clearMealsError() {
        _mealsError.value = null
    }

    /**
     * Adds picks from the Add sheet's Favourites and Recipes tabs to [slot] as planned (not eaten), in
     * one write. A recipe adds its [servings] (default 1, #88) and keeps its id, so the shopping list can use its
     * ingredients. Picked [foods] come with their amount (#89).
     */
    fun addPicks(
        slot: MealSlot,
        favourites: List<FavouriteMeal>,
        recipes: List<Recipe>,
        servings: Map<String, Double> = emptyMap(),
        foods: List<FoodPortion> = emptyList()
    ) {
        val dateKey = date.value
        val meals = favourites.map {
            PlannedMeal(
                date = dateKey,
                slot = slot.name,
                name = it.name,
                kcal = it.kcal,
                proteinG = it.proteinG,
                carbsG = it.carbsG,
                fatG = it.fatG
            )
        } + recipes.map { it.toPlannedMeal(dateKey, slot, servings[it.id] ?: DEFAULT_SERVINGS) } +
            foods.map { it.toPlannedMeal(dateKey, slot) }
        if (meals.isEmpty()) return
        launchCatching { repository.addMeals(meals) }
    }

    /** Adds the picked favourites to [slot] as planned (not eaten). */
    fun addFavourites(slot: MealSlot, picks: List<FavouriteMeal>) {
        if (picks.isEmpty()) return
        val dateKey = date.value
        launchCatching {
            repository.addMeals(
                picks.map {
                    PlannedMeal(
                        date = dateKey,
                        slot = slot.name,
                        name = it.name,
                        kcal = it.kcal,
                        proteinG = it.proteinG,
                        carbsG = it.carbsG,
                        fatG = it.fatG
                    )
                }
            )
        }
    }

    /** The Add sheet's Add as new, for a whole meal: adds it to [slot] and, when asked, saves it as a favourite too. */
    fun addNewMeal(
        slot: MealSlot,
        name: String,
        kcal: Int,
        proteinG: Int,
        carbsG: Int,
        fatG: Int,
        saveToFavourites: Boolean
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val meal = PlannedMeal(
            date = date.value,
            slot = slot.name,
            name = trimmed,
            kcal = kcal,
            proteinG = proteinG,
            carbsG = carbsG,
            fatG = fatG
        )
        val favourite = if (saveToFavourites) {
            FavouriteMeal(name = trimmed, kcal = kcal, proteinG = proteinG, carbsG = carbsG, fatG = fatG)
        } else {
            null
        }
        launchCatching { repository.addMeals(listOf(meal), favourite) }
    }

    fun setEaten(meal: PlannedMeal, eaten: Boolean) {
        launchCatching { repository.setEaten(meal.id, eaten) }
    }

    fun removeMeal(meal: PlannedMeal) {
        launchCatching { repository.deleteMeal(meal.id) }
    }

    /** Water card: tapping glass [n] fills up to it, or empties it when it's the last full glass. */
    fun tapWaterGlass(n: Int) {
        val current = day.value.waterGlasses
        val next = tapWaterGlass(current, n).coerceIn(0, MAX_WATER_GLASSES)
        val dateKey = date.value
        launchCatching { repository.setWaterGlasses(dateKey, next) }
    }

    /**
     * The Rest day switch for the shown day. Ignored on a day with a logged workout - that's always a
     * training day. Otherwise "rest" is the default (no stored choice) and "not rest" plans a training day.
     */
    fun setRestDay(rest: Boolean) {
        if (day.value.restDaySwitchLocked) return
        val dateKey = date.value
        launchCatching { repository.setRestDayChoice(dateKey, if (rest) null else false) }
    }

    private fun launchCatching(block: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { block() }.onFailure { _mealsError.value = it.message }
        }
    }
}
