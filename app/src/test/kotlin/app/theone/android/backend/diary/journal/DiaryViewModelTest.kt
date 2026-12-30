package app.theone.android.backend.diary.journal

import app.theone.android.backend.database.diary.FakeCycleRepository
import app.theone.android.backend.database.diary.FakeDiaryRepository
import app.theone.android.backend.database.diary.dto.DiaryEntry
import app.theone.android.backend.database.diary.dto.PeriodFlow
import app.theone.android.backend.database.diary.dto.PeriodLog
import app.theone.android.backend.database.diary.dto.flow
import app.theone.android.backend.diary.cycle.CycleEntry
import app.theone.android.testing.MainDispatcherRule
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class DiaryViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeDiaryRepository()

    private val cycleRepository = FakeCycleRepository()

    // Lazy: the ViewModel must be built after MainDispatcherRule has replaced Dispatchers.Main.
    private val viewModel by lazy { DiaryViewModel(repository, cycleRepository, clock = { 7L }) }

    @Test
    fun `addEntry saves today's entry with soreness levels and flat part ids`() {
        viewModel.addEntry(
            mood = "🙂",
            energyLevel = 7,
            sleepHours = 8,
            soreness = mapOf("quads" to 3),
            reflection = "Leg day"
        )

        val saved = repository.stored.single()
        assertEquals(DiaryDateKeys.todayKey(), saved.date)
        assertEquals(mapOf("quads" to 3), saved.soreness)
        assertEquals(listOf("quads"), saved.sorePartIds)
        assertEquals("Leg day", saved.reflection)
    }

    @Test
    fun `entries exposes the repository's entries newest first`() = runTest {
        repository.updateEntry(DiaryEntry(id = "a", date = "2026-10-01"))
        repository.updateEntry(DiaryEntry(id = "b", date = "2026-10-05"))
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { viewModel.entries.collect {} }

        assertEquals(listOf("b", "a"), viewModel.entries.value.map { it.id })
    }

    @Test
    fun `updateEntry replaces the entry with the same id`() {
        viewModel.addEntry("🙂", 5, 7, emptyMap(), "before")
        val original = repository.stored.single()

        viewModel.updateEntry(
            id = original.id,
            date = original.date,
            mood = "💪",
            energyLevel = 9,
            sleepHours = 8,
            soreness = emptyMap(),
            reflection = "after",
            createdAt = original.createdAt
        )

        val updated = repository.stored.single()
        assertEquals(original.id, updated.id)
        assertEquals("after", updated.reflection)
        assertEquals(original.createdAt, updated.createdAt)
    }

    @Test
    fun `delete then restore brings the entry back with its original id`() {
        viewModel.addEntry("🙂", 5, 7, mapOf("back" to 2), "keep me")
        val original = repository.stored.single()

        viewModel.deleteEntry(original.id)
        assertTrue(repository.stored.isEmpty())

        viewModel.restoreEntry(original)
        assertEquals(listOf(original), repository.stored)
    }

    @Test
    fun `a failed write surfaces in diaryError and can be cleared`() {
        repository.failNext = IllegalStateException("offline")

        viewModel.addEntry("🙂", 5, 7, emptyMap(), "")

        assertEquals("offline", viewModel.diaryError.value)
        assertTrue(repository.stored.isEmpty())
        viewModel.clearDiaryError()
        assertNull(viewModel.diaryError.value)
    }

    @Test
    fun `a flow with none the day before saves the cycle fields and starts a period`() {
        val today = DiaryDateKeys.todayKey()

        viewModel.addEntry("🙂", 5, 7, emptyMap(), "", CycleEntry(PeriodFlow.MEDIUM, listOf("Cramps")))

        val saved = repository.stored.single()
        assertEquals("MEDIUM", saved.periodFlow)
        assertEquals(PeriodFlow.MEDIUM, saved.flow)
        assertEquals(listOf("Cramps"), saved.cycleSymptoms)
        assertEquals(listOf(PeriodLog(id = today, start = today, createdAt = 7L)), cycleRepository.stored)
    }

    @Test
    fun `a flow the day after another flow continues the period`() = runTest {
        val today = LocalDate.parse(DiaryDateKeys.todayKey())
        repository.updateEntry(DiaryEntry(id = "y", date = today.minusDays(1).toString(), periodFlow = "LIGHT"))

        viewModel.addEntry("🙂", 5, 7, emptyMap(), "", CycleEntry(PeriodFlow.HEAVY))

        assertTrue(cycleRepository.stored.isEmpty())
    }

    @Test
    fun `no flow, or None, never starts a period`() {
        viewModel.addEntry("🙂", 5, 7, emptyMap(), "")
        viewModel.addEntry("🙂", 5, 7, emptyMap(), "", CycleEntry(PeriodFlow.NONE))

        assertTrue(cycleRepository.stored.isEmpty())
        assertEquals(listOf("", "NONE"), repository.stored.map { it.periodFlow }.sorted())
    }
}
