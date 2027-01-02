package app.theone.android.backend.database.settings.dao

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.theone.android.backend.database.diary.dto.CycleSettings
import app.theone.android.backend.database.meals.dto.MacroSplit
import app.theone.android.backend.database.meals.dto.MealSettings
import app.theone.android.backend.database.meals.dto.MealSlot
import app.theone.android.backend.database.meals.dto.MealTargets
import app.theone.android.backend.database.settings.SettingsRepository
import app.theone.android.backend.database.settings.dto.DistanceUnit
import app.theone.android.backend.database.settings.dto.EnergyUnit
import app.theone.android.backend.database.settings.dto.LengthUnit
import app.theone.android.backend.database.settings.dto.ThemeMode
import app.theone.android.backend.database.settings.dto.Units
import app.theone.android.backend.database.settings.dto.WaterUnit
import app.theone.android.backend.database.settings.dto.WeekStart
import app.theone.android.backend.database.settings.dto.WeightUnit
import app.theone.android.backend.database.settings.dto.themeModeFromStored
import app.theone.android.backend.database.workout.dto.CardioActivity
import app.theone.android.backend.database.workout.dto.CardioPrefs
import app.theone.android.backend.database.workout.dto.DEFAULT_REST_SECONDS
import app.theone.android.backend.database.workout.dto.Scene
import app.theone.android.backend.database.workout.dto.SyncedEvent
import app.theone.android.backend.database.workout.dto.isValidStepGoal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// One DataStore per file per process - a second instance on "settings" throws - so the delegate is
// top-level, like FirebaseModule is the one Firebase entry point.
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** [SettingsRepository] on DataStore Preferences: local, no network. */
class DataStoreSettingsRepository(context: Context) : SettingsRepository {
    private val dataStore = context.applicationContext.settingsDataStore

    override fun observeVibrateOnRestEnd(): Flow<Boolean> =
        dataStore.data.map { it[KEY_VIBRATE_ON_REST_END] ?: DEFAULT_VIBRATE_ON_REST_END }

    override suspend fun setVibrateOnRestEnd(enabled: Boolean) {
        dataStore.edit { it[KEY_VIBRATE_ON_REST_END] = enabled }
    }

    override fun observeDefaultRestSeconds(): Flow<Int> =
        dataStore.data.map { it[KEY_DEFAULT_REST_SECONDS] ?: DEFAULT_REST_SECONDS }

    override suspend fun setDefaultRestSeconds(seconds: Int) {
        dataStore.edit { it[KEY_DEFAULT_REST_SECONDS] = seconds }
    }

    override fun observeMusicApp(): Flow<String> = dataStore.data.map { it[KEY_MUSIC_APP] ?: DEFAULT_MUSIC_APP }

    override suspend fun setMusicApp(packageName: String) {
        dataStore.edit { it[KEY_MUSIC_APP] = packageName }
    }

    override fun observeDndDuringWorkout(): Flow<Boolean> =
        dataStore.data.map { it[KEY_DND_DURING_WORKOUT] ?: false }

    override suspend fun setDndDuringWorkout(enabled: Boolean) {
        dataStore.edit { it[KEY_DND_DURING_WORKOUT] = enabled }
    }

    override fun observeUnits(): Flow<Units> = dataStore.data.map { prefs ->
        val defaults = Units()
        Units(
            weight = WeightUnit.entries.firstOrNull { it.name == prefs[KEY_WEIGHT_UNIT] } ?: defaults.weight,
            distance = DistanceUnit.entries.firstOrNull { it.name == prefs[KEY_DISTANCE_UNIT] } ?: defaults.distance,
            water = WaterUnit.entries.firstOrNull { it.name == prefs[KEY_WATER_UNIT] } ?: defaults.water,
            energy = EnergyUnit.entries.firstOrNull { it.name == prefs[KEY_ENERGY_UNIT] } ?: defaults.energy,
            length = LengthUnit.entries.firstOrNull { it.name == prefs[KEY_LENGTH_UNIT] } ?: defaults.length
        )
    }

    override suspend fun setUnits(units: Units) {
        dataStore.edit {
            it[KEY_WEIGHT_UNIT] = units.weight.name
            it[KEY_DISTANCE_UNIT] = units.distance.name
            it[KEY_WATER_UNIT] = units.water.name
            it[KEY_ENERGY_UNIT] = units.energy.name
            it[KEY_LENGTH_UNIT] = units.length.name
        }
    }

    override fun observeThemeMode(): Flow<ThemeMode> =
        dataStore.data.map { themeModeFromStored(it[KEY_THEME]) }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[KEY_THEME] = mode.name }
    }

    // Same "weekStart" key Meals used before it became an app-wide setting (#62), so the choice carries over.
    override fun observeWeekStart(): Flow<WeekStart> =
        dataStore.data.map { prefs -> WeekStart.entries.firstOrNull { it.name == prefs[KEY_WEEK_START] } ?: WeekStart.fromLocale() }

    override suspend fun setWeekStart(weekStart: WeekStart) {
        dataStore.edit { it[KEY_WEEK_START] = weekStart.name }
    }

    override fun observeTrainingWeekExpanded(): Flow<Boolean> =
        dataStore.data.map { it[KEY_TRAINING_WEEK_EXPANDED] ?: false }

    override suspend fun setTrainingWeekExpanded(expanded: Boolean) {
        dataStore.edit { it[KEY_TRAINING_WEEK_EXPANDED] = expanded }
    }

    override fun observeCardioPrefs(): Flow<CardioPrefs> = dataStore.data.map { prefs ->
        val defaults = CardioPrefs()
        CardioPrefs(
            activity = CardioActivity.entries.firstOrNull { it.name == prefs[KEY_CARDIO_ACTIVITY] } ?: defaults.activity,
            lengthMinutes = prefs[KEY_CARDIO_LENGTH] ?: defaults.lengthMinutes,
            scene = Scene.entries.firstOrNull { it.name == prefs[KEY_CARDIO_SCENE] } ?: defaults.scene,
            stepGoal = prefs[KEY_CARDIO_STEP_GOAL]?.takeIf(::isValidStepGoal) ?: defaults.stepGoal
        )
    }

    override suspend fun setCardioPrefs(prefs: CardioPrefs) {
        dataStore.edit {
            it[KEY_CARDIO_ACTIVITY] = prefs.activity.name
            it[KEY_CARDIO_LENGTH] = prefs.lengthMinutes
            it[KEY_CARDIO_SCENE] = prefs.scene.name
            it[KEY_CARDIO_STEP_GOAL] = prefs.stepGoal
        }
    }

    override fun observeCycleSettings(): Flow<CycleSettings> = dataStore.data.map { prefs ->
        val defaults = CycleSettings()
        CycleSettings(
            enabled = prefs[KEY_CYCLE_ENABLED] ?: defaults.enabled,
            cycleLength = prefs[KEY_CYCLE_LENGTH] ?: defaults.cycleLength,
            periodLength = prefs[KEY_PERIOD_LENGTH] ?: defaults.periodLength
        )
    }

    override suspend fun setCycleSettings(settings: CycleSettings) {
        dataStore.edit {
            it[KEY_CYCLE_ENABLED] = settings.enabled
            it[KEY_CYCLE_LENGTH] = settings.cycleLength
            it[KEY_PERIOD_LENGTH] = settings.periodLength
        }
    }

    override fun observeMealSettings(): Flow<MealSettings> = dataStore.data.map { prefs ->
        val defaults = MealSettings()
        MealSettings(
            enabledSlots = prefs[KEY_MEAL_SLOTS]?.mapNotNull(MealSlot::fromStored)?.toSet() ?: defaults.enabledSlots,
            trainingTargets = prefs.readTargets(TRAINING, defaults.trainingTargets),
            restTargets = prefs.readTargets(REST, defaults.restTargets),
            waterGlasses = prefs[KEY_WATER_GLASSES] ?: defaults.waterGlasses,
            slotTimes = MealSlot.entries.associateWith { slot -> prefs[slotTimeKey(slot)] ?: defaults.timeOf(slot) }
        )
    }

    override suspend fun setMealSettings(settings: MealSettings) {
        dataStore.edit { prefs ->
            prefs[KEY_MEAL_SLOTS] = settings.enabledSlots.map { it.name }.toSet()
            prefs.writeTargets(TRAINING, settings.trainingTargets)
            prefs.writeTargets(REST, settings.restTargets)
            prefs[KEY_WATER_GLASSES] = settings.waterGlasses
            MealSlot.entries.forEach { slot -> prefs[slotTimeKey(slot)] = settings.timeOf(slot) }
        }
    }

    override fun observeSavedTipIds(): Flow<Set<String>> = dataStore.data.map { it[KEY_SAVED_TIPS] ?: emptySet() }

    override suspend fun setSavedTipIds(ids: Set<String>) {
        dataStore.edit { it[KEY_SAVED_TIPS] = ids }
    }

    override fun observeSavedGuideIds(): Flow<Set<String>> = dataStore.data.map { it[KEY_SAVED_GUIDES] ?: emptySet() }

    override suspend fun setSavedGuideIds(ids: Set<String>) {
        dataStore.edit { it[KEY_SAVED_GUIDES] = ids }
    }

    override fun observeTourSeen(): Flow<Boolean> = dataStore.data.map { it[KEY_TOUR_SEEN] ?: false }

    override suspend fun setTourSeen() {
        dataStore.edit { it[KEY_TOUR_SEEN] = true }
    }

    override fun observeWorkoutStartedDate(): Flow<String> = dataStore.data.map { it[KEY_WORKOUT_STARTED] ?: "" }

    override suspend fun setWorkoutStartedDate(date: String) {
        dataStore.edit { it[KEY_WORKOUT_STARTED] = date }
    }

    // One "key|eventId|date|content" entry per event.
    override fun observeSyncedEvents(): Flow<Map<String, SyncedEvent>> = dataStore.data.map { prefs ->
        prefs[KEY_SYNCED_EVENTS].orEmpty().mapNotNull { entry ->
            val parts = entry.split('|')
            val eventId = parts.getOrNull(1)?.toLongOrNull()
            val content = parts.getOrNull(3)?.toIntOrNull()
            if (eventId == null || content == null) null else parts[0] to SyncedEvent(eventId, parts[2], content)
        }.toMap()
    }

    override suspend fun setSyncedEvents(events: Map<String, SyncedEvent>) {
        dataStore.edit { prefs ->
            prefs[KEY_SYNCED_EVENTS] = events.map { (key, event) -> "$key|${event.eventId}|${event.date}|${event.content}" }.toSet()
        }
    }

    override fun observeAddedToCalendar(): Flow<Set<String>> = dataStore.data.map { it[KEY_ADDED_TO_CALENDAR] ?: emptySet() }

    override suspend fun addToAddedToCalendar(key: String) {
        dataStore.edit { it[KEY_ADDED_TO_CALENDAR] = it[KEY_ADDED_TO_CALENDAR].orEmpty() + key }
    }

    override suspend fun clearPersonal() {
        dataStore.edit { prefs -> prefs.asMap().keys.filterNot { it in PHONE_KEYS }.forEach { prefs -= it } }
    }

    private fun slotTimeKey(slot: MealSlot) = intPreferencesKey("slotTime_${slot.name}")

    /** Targets saved before #121 have no % keys: [MacroSplit.normalized] turns their grams into a 5% split. */
    private fun Preferences.readTargets(prefix: String, defaults: MealTargets) = MacroSplit.normalized(
        MealTargets(
            kcal = this[intPreferencesKey("${prefix}Kcal")] ?: defaults.kcal,
            proteinG = this[intPreferencesKey("${prefix}ProteinG")] ?: defaults.proteinG,
            carbsG = this[intPreferencesKey("${prefix}CarbsG")] ?: defaults.carbsG,
            fatG = this[intPreferencesKey("${prefix}FatG")] ?: defaults.fatG,
            carbsPct = this[intPreferencesKey("${prefix}CarbsPct")] ?: 0,
            fatPct = this[intPreferencesKey("${prefix}FatPct")] ?: 0,
            proteinPct = this[intPreferencesKey("${prefix}ProteinPct")] ?: 0
        )
    )

    private fun MutablePreferences.writeTargets(prefix: String, targets: MealTargets) {
        this[intPreferencesKey("${prefix}Kcal")] = targets.kcal
        this[intPreferencesKey("${prefix}ProteinG")] = targets.proteinG
        this[intPreferencesKey("${prefix}CarbsG")] = targets.carbsG
        this[intPreferencesKey("${prefix}FatG")] = targets.fatG
        this[intPreferencesKey("${prefix}CarbsPct")] = targets.carbsPct
        this[intPreferencesKey("${prefix}FatPct")] = targets.fatPct
        this[intPreferencesKey("${prefix}ProteinPct")] = targets.proteinPct
    }

    private companion object {
        val KEY_VIBRATE_ON_REST_END = booleanPreferencesKey("vibrateOnRestEnd")
        val KEY_DND_DURING_WORKOUT = booleanPreferencesKey("dndDuringWorkout")
        val KEY_DEFAULT_REST_SECONDS = intPreferencesKey("defaultRestSeconds")
        val KEY_MUSIC_APP = stringPreferencesKey("musicApp")
        val KEY_WEIGHT_UNIT = stringPreferencesKey("weightUnit")
        val KEY_DISTANCE_UNIT = stringPreferencesKey("distanceUnit")
        val KEY_WATER_UNIT = stringPreferencesKey("waterUnit")
        val KEY_ENERGY_UNIT = stringPreferencesKey("energyUnit")
        val KEY_LENGTH_UNIT = stringPreferencesKey("lengthUnit")
        val KEY_THEME = stringPreferencesKey("theme")
        val KEY_MEAL_SLOTS = stringSetPreferencesKey("mealSlots")
        val KEY_WATER_GLASSES = intPreferencesKey("waterGlasses")
        val KEY_WEEK_START = stringPreferencesKey("weekStart")
        val KEY_TRAINING_WEEK_EXPANDED = booleanPreferencesKey("trainingWeekExpanded")
        val KEY_CARDIO_ACTIVITY = stringPreferencesKey("cardioActivity")
        val KEY_CARDIO_LENGTH = intPreferencesKey("cardioLengthMinutes")
        val KEY_CARDIO_SCENE = stringPreferencesKey("cardioScene")
        val KEY_CARDIO_STEP_GOAL = intPreferencesKey("cardioStepGoal")
        val KEY_CYCLE_ENABLED = booleanPreferencesKey("cycleTrackingEnabled")
        val KEY_CYCLE_LENGTH = intPreferencesKey("typicalCycleLength")
        val KEY_PERIOD_LENGTH = intPreferencesKey("typicalPeriodLength")
        val KEY_SAVED_TIPS = stringSetPreferencesKey("savedTipIds")
        val KEY_SAVED_GUIDES = stringSetPreferencesKey("savedGuideIds")
        val KEY_TOUR_SEEN = booleanPreferencesKey("tourSeen")
        val KEY_WORKOUT_STARTED = stringPreferencesKey("workoutStartedDate")
        val KEY_SYNCED_EVENTS = stringSetPreferencesKey("syncedCalendarEvents")
        val KEY_ADDED_TO_CALENDAR = stringSetPreferencesKey("addedToCalendar")

        /** What sign-out keeps. A list of what stays, so a setting added later is cleared unless it's added here. */
        val PHONE_KEYS = setOf<Preferences.Key<*>>(
            KEY_THEME,
            KEY_WEEK_START,
            KEY_WEIGHT_UNIT,
            KEY_DISTANCE_UNIT,
            KEY_WATER_UNIT,
            KEY_ENERGY_UNIT,
            KEY_LENGTH_UNIT,
            KEY_TOUR_SEEN
        )

        const val TRAINING = "trainingTarget"
        const val REST = "restTarget"
    }
}

/** Today's behaviour before the setting existed: the rest bar vibrates. */
const val DEFAULT_VIBRATE_ON_REST_END = true

/** Stored when no app is connected: the phone's default music app. */
const val DEFAULT_MUSIC_APP = ""
