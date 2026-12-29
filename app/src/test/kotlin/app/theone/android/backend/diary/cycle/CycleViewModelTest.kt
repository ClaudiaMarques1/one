package app.theone.android.backend.diary.cycle

import app.theone.android.backend.database.diary.FakeCycleRepository
import app.theone.android.backend.database.diary.dto.PeriodLog
import app.theone.android.backend.database.settings.FakeSettingsRepository
import app.theone.android.testing.MainDispatcherRule
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class CycleViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val today = LocalDate.of(2026, 10, 10)
    private val settings = FakeSettingsRepository()

    private fun viewModel(repository: FakeCycleRepository = FakeCycleRepository()) =
        CycleViewModel(settings, repository, today = { today }, clock = { 42L })

    private fun TestScope.collect(viewModel: CycleViewModel) {
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { viewModel.state.collect {} }
    }

    @Test
    fun `tracking is off by default and the switch turns it on`() = runTest {
        val viewModel = viewModel()
        collect(viewModel)
        assertFalse(viewModel.state.value.enabled)

        viewModel.setEnabled(true)

        assertTrue(viewModel.state.value.enabled)
        assertTrue(settings.storedCycleSettings.enabled)
    }

    @Test
    fun `the stepper goes down to one day and up without a limit`() = runTest {
        val viewModel = viewModel()
        collect(viewModel)

        viewModel.lengthenCycle()
        assertEquals(29, settings.storedCycleSettings.cycleLength)
        repeat(30) { viewModel.shortenCycle() }
        assertEquals(1, settings.storedCycleSettings.cycleLength)
        repeat(60) { viewModel.lengthenCycle() }
        assertEquals(61, settings.storedCycleSettings.cycleLength)
    }

    @Test
    fun `logging a start replaces starts in the next four days and ignores future days`() = runTest {
        val repository = FakeCycleRepository(listOf(PeriodLog(start = "2026-10-03")))
        val viewModel = viewModel(repository)
        collect(viewModel)

        viewModel.logStart(LocalDate.of(2026, 10, 1))
        viewModel.logStart(LocalDate.of(2026, 10, 11))

        assertEquals(listOf("2026-10-01"), repository.stored.map { it.start })
        assertEquals(42L, repository.stored.single().createdAt)
        assertEquals(LocalDate.of(2026, 10, 1), viewModel.state.value.calendar.lastStart)
    }

    @Test
    fun `period ended shortens the period, remove deletes it from its first day`() = runTest {
        val repository = FakeCycleRepository(listOf(PeriodLog(start = "2026-10-01")))
        val viewModel = viewModel(repository)
        collect(viewModel)

        viewModel.endPeriodOn(LocalDate.of(2026, 10, 3))
        assertEquals(3, repository.stored.single().lengthDays)

        viewModel.removePeriod(LocalDate.of(2026, 10, 2)) // not the first day: ignored
        assertEquals(1, repository.stored.size)
        viewModel.removePeriod(LocalDate.of(2026, 10, 1))
        assertTrue(repository.stored.isEmpty())
    }

    @Test
    fun `a failed write surfaces cycleError`() = runTest {
        val repository = FakeCycleRepository()
        val viewModel = viewModel(repository)
        collect(viewModel)
        repository.failNext = IllegalStateException("offline")

        viewModel.logStart(today)

        assertEquals("offline", viewModel.cycleError.value)
        viewModel.clearCycleError()
        assertNull(viewModel.cycleError.value)
    }
}
