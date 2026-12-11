package app.theone.android.workout.cardio.backend

import app.theone.android.settings.backend.FakeSettingsRepository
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
    fun `lists all seven courses for the saved activity`() = runTest {
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { viewModel.list.collect {} }
        val state = viewModel.list.value
        assertEquals(7, state.rows.size)
        assertEquals("TREADMILL · 7", state.heading)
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
}
