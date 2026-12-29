package app.theone.android.backend.database.settings.dao

import app.theone.android.backend.database.diary.dto.CycleSettings
import app.theone.android.backend.database.meals.dto.MealSettings
import app.theone.android.backend.database.settings.dto.DistanceUnit
import app.theone.android.backend.database.settings.dto.EnergyUnit
import app.theone.android.backend.database.settings.dto.LengthUnit
import app.theone.android.backend.database.settings.dto.ThemeMode
import app.theone.android.backend.database.settings.dto.Units
import app.theone.android.backend.database.settings.dto.WaterUnit
import app.theone.android.backend.database.settings.dto.WeekStart
import app.theone.android.backend.database.settings.dto.WeightUnit
import app.theone.android.backend.database.workout.dto.CardioPrefs
import app.theone.android.backend.database.workout.dto.DEFAULT_REST_SECONDS
import app.theone.android.backend.database.workout.dto.Scene
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class DataStoreSettingsRepositoryTest {
    private val settings = DataStoreSettingsRepository(RuntimeEnvironment.getApplication())

    @Test
    fun `signing out keeps theme, week start and units and resets the rest`() = runBlocking {
        val units = Units(WeightUnit.LB, DistanceUnit.MILES, WaterUnit.FL_OZ, EnergyUnit.KJ, LengthUnit.INCHES)
        settings.setThemeMode(ThemeMode.DARK)
        settings.setWeekStart(WeekStart.SUNDAY)
        settings.setUnits(units)
        settings.setVibrateOnRestEnd(false)
        settings.setDefaultRestSeconds(30)
        settings.setMusicApp("com.example.music")
        settings.setDndDuringWorkout(true)
        settings.setTrainingWeekExpanded(true)
        settings.setCardioPrefs(CardioPrefs(lengthMinutes = 45, scene = Scene.DESERT))
        settings.setCycleSettings(CycleSettings(enabled = true, cycleLength = 31, periodLength = 6))
        settings.setMealSettings(MealSettings(waterGlasses = 3))
        settings.setSavedTipIds(setOf("tip"))
        settings.setSavedGuideIds(setOf("guide"))

        settings.clearPersonal()

        assertEquals(ThemeMode.DARK, settings.observeThemeMode().first())
        assertEquals(WeekStart.SUNDAY, settings.observeWeekStart().first())
        assertEquals(units, settings.observeUnits().first())
        assertEquals(DEFAULT_VIBRATE_ON_REST_END, settings.observeVibrateOnRestEnd().first())
        assertEquals(DEFAULT_REST_SECONDS, settings.observeDefaultRestSeconds().first())
        assertEquals(DEFAULT_MUSIC_APP, settings.observeMusicApp().first())
        assertEquals(false, settings.observeDndDuringWorkout().first())
        assertEquals(false, settings.observeTrainingWeekExpanded().first())
        assertEquals(CardioPrefs(), settings.observeCardioPrefs().first())
        assertEquals(CycleSettings(), settings.observeCycleSettings().first())
        assertEquals(MealSettings().waterGlasses, settings.observeMealSettings().first().waterGlasses)
        assertEquals(emptySet<String>(), settings.observeSavedTipIds().first())
        assertEquals(emptySet<String>(), settings.observeSavedGuideIds().first())
    }
}
