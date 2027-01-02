package app.theone.android.backend.database.settings

import app.theone.android.backend.database.diary.dto.CycleSettings
import app.theone.android.backend.database.meals.dto.MealSettings
import app.theone.android.backend.database.settings.dao.DEFAULT_MUSIC_APP
import app.theone.android.backend.database.settings.dao.DEFAULT_VIBRATE_ON_REST_END
import app.theone.android.backend.database.settings.dto.DEFAULT_THEME_MODE
import app.theone.android.backend.database.settings.dto.ThemeMode
import app.theone.android.backend.database.settings.dto.Units
import app.theone.android.backend.database.settings.dto.WeekStart
import app.theone.android.backend.database.workout.dto.CardioPrefs
import app.theone.android.backend.database.workout.dto.DEFAULT_REST_SECONDS
import app.theone.android.backend.database.workout.dto.SyncedEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * In-memory [SettingsRepository] for tests, starting from the same defaults as the DataStore one.
 * Set [failNext] to make the next write throw it, to exercise a ViewModel's error path.
 */
class FakeSettingsRepository(
    vibrateOnRestEnd: Boolean = DEFAULT_VIBRATE_ON_REST_END,
    themeMode: ThemeMode = DEFAULT_THEME_MODE,
    mealSettings: MealSettings = MealSettings(),
    weekStart: WeekStart = WeekStart.MONDAY,
    dndDuringWorkout: Boolean = false
) : SettingsRepository {
    private val vibrate = MutableStateFlow(vibrateOnRestEnd)
    private val theme = MutableStateFlow(themeMode)

    var failNext: Throwable? = null

    val storedVibrateOnRestEnd: Boolean get() = vibrate.value
    val storedThemeMode: ThemeMode get() = theme.value

    override fun observeVibrateOnRestEnd(): Flow<Boolean> = vibrate

    override suspend fun setVibrateOnRestEnd(enabled: Boolean) {
        throwIfFailing()
        vibrate.value = enabled
    }

    private val dnd = MutableStateFlow(dndDuringWorkout)

    val storedDndDuringWorkout: Boolean get() = dnd.value

    override fun observeDndDuringWorkout(): Flow<Boolean> = dnd

    override suspend fun setDndDuringWorkout(enabled: Boolean) {
        throwIfFailing()
        dnd.value = enabled
    }

    /** No ViewModel calls this; the real one is tested in DataStoreSettingsRepositoryTest. */
    override suspend fun clearPersonal() = Unit

    private val started = MutableStateFlow("")

    override fun observeWorkoutStartedDate(): Flow<String> = started

    override suspend fun setWorkoutStartedDate(date: String) {
        throwIfFailing()
        started.value = date
    }

    private val synced = MutableStateFlow(emptyMap<String, SyncedEvent>())

    override fun observeSyncedEvents(): Flow<Map<String, SyncedEvent>> = synced

    override suspend fun setSyncedEvents(events: Map<String, SyncedEvent>) {
        synced.value = events
    }

    private val added = MutableStateFlow(emptySet<String>())

    override fun observeAddedToCalendar(): Flow<Set<String>> = added

    override suspend fun addToAddedToCalendar(key: String) {
        added.value = added.value + key
    }

    private val tour = MutableStateFlow(false)

    override fun observeTourSeen(): Flow<Boolean> = tour

    override suspend fun setTourSeen() {
        throwIfFailing()
        tour.value = true
    }

    override fun observeThemeMode(): Flow<ThemeMode> = theme

    override suspend fun setThemeMode(mode: ThemeMode) {
        throwIfFailing()
        theme.value = mode
    }

    private val meals = MutableStateFlow(mealSettings)

    val storedMealSettings: MealSettings get() = meals.value

    private val week = MutableStateFlow(weekStart)

    val storedWeekStart: WeekStart get() = week.value

    override fun observeWeekStart(): Flow<WeekStart> = week

    override suspend fun setWeekStart(weekStart: WeekStart) {
        throwIfFailing()
        week.value = weekStart
    }

    override fun observeMealSettings(): Flow<MealSettings> = meals

    override suspend fun setMealSettings(settings: MealSettings) {
        throwIfFailing()
        meals.value = settings
    }

    private val trainingWeekExpanded = MutableStateFlow(false)

    val storedTrainingWeekExpanded: Boolean get() = trainingWeekExpanded.value

    override fun observeTrainingWeekExpanded(): Flow<Boolean> = trainingWeekExpanded

    override suspend fun setTrainingWeekExpanded(expanded: Boolean) {
        throwIfFailing()
        trainingWeekExpanded.value = expanded
    }

    private val defaultRest = MutableStateFlow(DEFAULT_REST_SECONDS)

    val storedDefaultRestSeconds: Int get() = defaultRest.value

    override fun observeDefaultRestSeconds(): Flow<Int> = defaultRest

    override suspend fun setDefaultRestSeconds(seconds: Int) {
        throwIfFailing()
        defaultRest.value = seconds
    }

    private val music = MutableStateFlow(DEFAULT_MUSIC_APP)

    val storedMusicApp: String get() = music.value

    override fun observeMusicApp(): Flow<String> = music

    override suspend fun setMusicApp(packageName: String) {
        throwIfFailing()
        music.value = packageName
    }

    private val units = MutableStateFlow(Units())

    val storedUnits: Units get() = units.value

    override fun observeUnits(): Flow<Units> = units

    override suspend fun setUnits(units: Units) {
        throwIfFailing()
        this.units.value = units
    }

    private val cardio = MutableStateFlow(CardioPrefs())

    val storedCardioPrefs: CardioPrefs get() = cardio.value

    override fun observeCardioPrefs(): Flow<CardioPrefs> = cardio

    override suspend fun setCardioPrefs(prefs: CardioPrefs) {
        throwIfFailing()
        cardio.value = prefs
    }

    private val cycle = MutableStateFlow(CycleSettings())

    val storedCycleSettings: CycleSettings get() = cycle.value

    override fun observeCycleSettings(): Flow<CycleSettings> = cycle

    override suspend fun setCycleSettings(settings: CycleSettings) {
        throwIfFailing()
        cycle.value = settings
    }

    private val savedTips = MutableStateFlow<Set<String>>(emptySet())

    val storedSavedTipIds: Set<String> get() = savedTips.value

    override fun observeSavedTipIds(): Flow<Set<String>> = savedTips

    override suspend fun setSavedTipIds(ids: Set<String>) {
        throwIfFailing()
        savedTips.value = ids
    }

    private val savedGuides = MutableStateFlow<Set<String>>(emptySet())

    val storedSavedGuideIds: Set<String> get() = savedGuides.value

    override fun observeSavedGuideIds(): Flow<Set<String>> = savedGuides

    override suspend fun setSavedGuideIds(ids: Set<String>) {
        throwIfFailing()
        savedGuides.value = ids
    }

    private fun throwIfFailing() {
        failNext?.let {
            failNext = null
            throw it
        }
    }
}
