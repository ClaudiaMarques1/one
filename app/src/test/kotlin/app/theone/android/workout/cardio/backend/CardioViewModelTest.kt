package app.theone.android.workout.cardio.backend

import app.theone.android.backend.database.settings.FakeSettingsRepository
import app.theone.android.backend.database.workout.FakeCardioRepository
import app.theone.android.backend.database.workout.dto.CardioActivity
import app.theone.android.backend.database.workout.dto.CardioPrefs
import app.theone.android.backend.database.workout.dto.Scene
import app.theone.android.testing.MainDispatcherRule
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class CardioViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val settings = FakeSettingsRepository()
    private val viewModel by lazy { CardioViewModel(settings, FakeCardioRepository()) }

    @Test
    fun `lists the seven courses and the Steps course for the saved activity`() = runTest {
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { viewModel.list.collect {} }
        val state = viewModel.list.value
        assertEquals(8, state.rows.size)
        assertEquals("TREADMILL · 8", state.heading)
        assertEquals("30 min · 10 × 1 min hard", state.rows.first { it.course.id == "i11" }.meta)
    }

    @Test
    fun `search filters names and changes the heading`() = runTest {
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { viewModel.list.collect {} }
        viewModel.setQuery("interval")
        assertEquals("3 RESULTS", viewModel.list.value.heading)
        viewModel.setQuery("zzz")
        assertEquals(0, viewModel.list.value.rows.size)
    }

    @Test
    fun `changing activity clears the search and is saved`() = runTest {
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { viewModel.list.collect {} }
        viewModel.setQuery("5K")
        viewModel.selectActivity(CardioActivity.ROWING)
        assertEquals("", viewModel.list.value.query)
        assertEquals(CardioActivity.ROWING, settings.storedCardioPrefs.activity)
        assertEquals("ROWING · 7", viewModel.list.value.heading)
    }

    @Test
    fun `length stepper saves and stops at the limits`() = runTest {
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { viewModel.list.collect {} }
        repeat(10) { viewModel.lengthen() }
        assertEquals(60, settings.storedCardioPrefs.lengthMinutes)
        assertFalse(viewModel.list.value.canLengthen)
        repeat(10) { viewModel.shorten() }
        assertEquals(20, settings.storedCardioPrefs.lengthMinutes)
        assertFalse(viewModel.list.value.canShorten)
    }

    @Test
    fun `scene is saved`() {
        viewModel.selectScene(Scene.DESERT)
        assertEquals(Scene.DESERT, settings.storedCardioPrefs.scene)
    }

    @Test
    fun `detail builds stats and steps at the saved length`() {
        val detail = viewModel.detail("i14", CardioPrefs(CardioActivity.RUNNING, 45))!!
        // 35 min of main / 5 min cycle = 7 reps.
        assertEquals("7", detail.stats.intervals)
        assertEquals("45:00", detail.stats.duration)
        assertEquals("Fast · 4:45 /km", detail.steps[1].parts[0].target)
    }

    @Test
    fun `jumping offers only the intervals`() = runTest {
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { viewModel.list.collect {} }
        viewModel.selectActivity(CardioActivity.JUMPING)
        assertEquals(listOf("i11", "i12", "i14"), viewModel.list.value.rows.map { it.course.id })
        assertEquals("JUMPING · 3", viewModel.list.value.heading)
    }

    @Test
    fun `the Steps detail uses the saved goal, which the field and buttons change within range`() = runTest {
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { viewModel.list.collect {} }

        val detail = viewModel.detail("steps", settings.storedCardioPrefs)!!
        assertEquals(10_000, detail.stepGoal)
        assertEquals("10,000 steps", detail.course.name)
        assertEquals(null, viewModel.detail("k5", settings.storedCardioPrefs)!!.stepGoal)

        viewModel.setStepGoal(12_500)
        assertEquals(12_500, settings.storedCardioPrefs.stepGoal)
        viewModel.setStepGoal(30_000) // out of range: not saved
        viewModel.setStepGoal(800)
        assertEquals(12_500, settings.storedCardioPrefs.stepGoal)

        viewModel.raiseStepGoal()
        assertEquals(13_500, settings.storedCardioPrefs.stepGoal)
        repeat(20) { viewModel.lowerStepGoal() }
        assertEquals(5_000, settings.storedCardioPrefs.stepGoal)
        assertEquals("5,000 steps", viewModel.detail("steps", settings.storedCardioPrefs)!!.course.name)
    }
}
