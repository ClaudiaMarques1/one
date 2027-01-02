package app.theone.android.backend.database.settings

import app.theone.android.backend.database.diary.dto.CycleSettings
import app.theone.android.backend.database.meals.dto.MealSettings
import app.theone.android.backend.database.settings.dto.ThemeMode
import app.theone.android.backend.database.settings.dto.Units
import app.theone.android.backend.database.settings.dto.WeekStart
import app.theone.android.backend.database.workout.dto.CardioPrefs
import app.theone.android.backend.database.workout.dto.SyncedEvent
import kotlinx.coroutines.flow.Flow

/** The user's app settings, kept on the device - they work offline and before sign-in. */
interface SettingsRepository {
    /** Whether the workout rest bar vibrates when the rest ends. Defaults to true. */
    fun observeVibrateOnRestEnd(): Flow<Boolean>

    suspend fun setVibrateOnRestEnd(enabled: Boolean)

    /** Settings -> Workout -> Default rest timer (#93): rest for newly added exercises, 0 = Off. Defaults to 90 s. */
    fun observeDefaultRestSeconds(): Flow<Int>

    suspend fun setDefaultRestSeconds(seconds: Int)

    /** Settings -> Workout -> Music app (#124): the chosen player's package name, "" = the phone's default. */
    fun observeMusicApp(): Flow<String>

    suspend fun setMusicApp(packageName: String)

    /** Whether a workout turns on Do Not Disturb (Priority only) while it runs (#65). Defaults to false. */
    fun observeDndDuringWorkout(): Flow<Boolean>

    suspend fun setDndDuringWorkout(enabled: Boolean)

    /** Units of measure (#83). Defaults to metric. */
    fun observeUnits(): Flow<Units>

    suspend fun setUnits(units: Units)

    /** Light, dark, or follow the phone. Defaults to [ThemeMode.SYSTEM]. */
    fun observeThemeMode(): Flow<ThemeMode>

    suspend fun setThemeMode(mode: ThemeMode)

    /** Settings -> Week starts on: the first day of every week the app shows. Defaults to the locale's. */
    fun observeWeekStart(): Flow<WeekStart>

    suspend fun setWeekStart(weekStart: WeekStart)

    /** Settings -> Meals: slots, training / rest-day targets, water target. Defaults from the meals handoff. */
    fun observeMealSettings(): Flow<MealSettings>

    suspend fun setMealSettings(settings: MealSettings)

    /** Whether Calendar's "Training this week" card is expanded (#76). Defaults to false (collapsed). */
    fun observeTrainingWeekExpanded(): Flow<Boolean>

    suspend fun setTrainingWeekExpanded(expanded: Boolean)

    /** Cardio tab's last activity, course length and scene (#85). Defaults: Treadmill, 30 min, Coast. */
    fun observeCardioPrefs(): Flow<CardioPrefs>

    suspend fun setCardioPrefs(prefs: CardioPrefs)

    /** Settings > Diary: cycle tracking (#91). Defaults: off, 28-day cycle, 5-day period. */
    fun observeCycleSettings(): Flow<CycleSettings>

    suspend fun setCycleSettings(settings: CycleSettings)

    /** Home tips the user saved (#94). Defaults to none. */
    fun observeSavedTipIds(): Flow<Set<String>>

    suspend fun setSavedTipIds(ids: Set<String>)

    /** Nutrition guides the user bookmarked (#94). Defaults to none. */
    fun observeSavedGuideIds(): Flow<Set<String>>

    suspend fun setSavedGuideIds(ids: Set<String>)

    /** Whether the first-time app tour (#167) has been closed on this phone. */
    fun observeTourSeen(): Flow<Boolean>

    suspend fun setTourSeen()

    /** The ISO date a workout was last started on this phone, blank if never: no nudge that day (#101). */
    fun observeWorkoutStartedDate(): Flow<String>

    suspend fun setWorkoutStartedDate(date: String)

    /** The events calendar sync has made (#101), keyed by the session's routine date. */
    fun observeSyncedEvents(): Flow<Map<String, SyncedEvent>>

    suspend fun setSyncedEvents(events: Map<String, SyncedEvent>)

    /** Sessions added to the calendar one at a time (#101), so the button can say so. */
    fun observeAddedToCalendar(): Flow<Set<String>>

    suspend fun addToAddedToCalendar(key: String)

    /** Puts everything back to its default except theme, week start, units and the seen tour (#155). */
    suspend fun clearPersonal()
}
