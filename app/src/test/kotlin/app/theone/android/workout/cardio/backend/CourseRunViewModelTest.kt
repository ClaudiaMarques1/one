package app.theone.android.workout.cardio.backend

import app.theone.android.backend.database.workout.FakeCardioRepository
import app.theone.android.backend.database.workout.dto.CardioActivity
import app.theone.android.backend.database.workout.dto.CardioPrefs
import app.theone.android.backend.database.workout.dto.Intensity
import app.theone.android.testing.MainDispatcherRule
import kotlinx.coroutines.flow.MutableSharedFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class CourseRunViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeCardioRepository()
    private val ticks = MutableSharedFlow<Unit>()
    private val viewModel by lazy {
        CourseRunViewModel(
            repository = repository,
            ticks = ticks,
            clock = { 1_000L },
            today = { LocalDate.of(2026, 12, 11) }
        )
    }

    private suspend fun tick(n: Int) = repeat(n) { ticks.emit(Unit) }

    private fun startI11() = viewModel.start("i11", CardioPrefs(CardioActivity.TREADMILL, 30))

    @Test
    fun `ticks advance the run`() = kotlinx.coroutines.test.runTest {
        startI11()
        tick(5)
        assertEquals(5, viewModel.run.value!!.elapsedSeconds)
    }

    @Test
    fun `end dialog pauses and No restores running`() = kotlinx.coroutines.test.runTest {
        startI11()
        viewModel.openEndDialog()
        assertTrue(viewModel.endDialogOpen.value)
        tick(3)
        assertEquals(0, viewModel.run.value!!.elapsedSeconds)
        viewModel.dismissEndDialog()
        assertFalse(viewModel.run.value!!.paused)
        tick(2)
        assertEquals(2, viewModel.run.value!!.elapsedSeconds)
    }

    @Test
    fun `No keeps a run paused if it was paused`() {
        startI11()
        viewModel.togglePause()
        viewModel.openEndDialog()
        viewModel.dismissEndDialog()
        assertTrue(viewModel.run.value!!.paused)
    }

    @Test
    fun `yes end with save writes a session for today`() = kotlinx.coroutines.test.runTest {
        startI11()
        tick(600)
        viewModel.openEndDialog()
        viewModel.end(save = true)
        assertNull(viewModel.run.value)
        assertEquals(SAVED_MESSAGE, viewModel.endMessage.value)
        val saved = repository.stored.single()
        assertEquals("2026-12-11", saved.date)
        assertEquals("Interval 1-1", saved.courseName)
        assertEquals("TREADMILL", saved.activity)
        assertEquals(600, saved.durationSeconds)
        assertTrue(saved.distanceKm > 0)
        assertTrue(saved.kcal > 0)
    }

    @Test
    fun `yes end without save writes nothing`() {
        startI11()
        viewModel.end(save = false)
        assertTrue(repository.stored.isEmpty())
        assertEquals(NOT_SAVED_MESSAGE, viewModel.endMessage.value)
    }

    @Test
    fun `a failed save surfaces the error`() {
        repository.failNext = IllegalStateException("offline")
        startI11()
        viewModel.end(save = true)
        assertEquals("offline", viewModel.cardioError.value)
        assertNull(viewModel.endMessage.value)
    }

    @Test
    fun `finishing the course opens the end dialog`() = kotlinx.coroutines.test.runTest {
        viewModel.start("i11", CardioPrefs(CardioActivity.TREADMILL, 20))
        tick(1200)
        assertTrue(viewModel.run.value!!.finished)
        assertTrue(viewModel.endDialogOpen.value)
        viewModel.dismissEndDialog()
        assertTrue(viewModel.run.value!!.paused)
    }

    @Test
    fun `speed buttons change the current step's speed`() = kotlinx.coroutines.test.runTest {
        startI11()
        tick(300) // into the first Hard step: 13.0 km/h
        viewModel.adjustSpeed(faster = true)
        assertEquals(13.5, viewModel.run.value!!.speed(Intensity.HARD), 1e-9)
        assertEquals("13.5 km/h · 1%", CardioActivity.TREADMILL.targetText(Intensity.HARD, 13.5))
    }
}
