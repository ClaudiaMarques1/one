package app.theone.android.backend.dashboard.tour

import app.theone.android.backend.database.settings.FakeSettingsRepository
import app.theone.android.testing.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class TourViewModelTest {
    @get:Rule
    val mainDispatcher = MainDispatcherRule()

    private val settings = FakeSettingsRepository()

    private fun TestScope.viewModel() = TourViewModel(settings).also { viewModel ->
        backgroundScope.launch { viewModel.step.collect {} }
        advanceUntilIdle()
    }

    @Test
    fun `it starts on Home and stops at both ends`() = runTest {
        val viewModel = viewModel()
        viewModel.back()
        advanceUntilIdle()
        assertEquals(TourStep.HOME, viewModel.step.value)

        repeat(TourStep.entries.size + 2) { viewModel.next() }
        advanceUntilIdle()

        assertEquals(TourStep.DIARY, viewModel.step.value)
    }

    @Test
    fun `closing it is stored, and replay starts it over`() = runTest {
        val viewModel = viewModel()
        viewModel.next()
        viewModel.close()
        advanceUntilIdle()
        assertNull(viewModel.step.value)
        assertEquals(true, settings.observeTourSeen().first())

        viewModel.replay()
        advanceUntilIdle()

        assertEquals(TourStep.HOME, viewModel.step.value)
    }

    @Test
    fun `a failed save still closes it`() = runTest {
        val viewModel = viewModel()
        settings.failNext = IllegalStateException("disk full")

        viewModel.close()
        advanceUntilIdle()

        assertNull(viewModel.step.value)
    }
}
