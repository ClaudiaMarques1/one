package app.theone.android.backend.diary.measurements

import app.theone.android.backend.database.diary.BodyCheckInRepository
import app.theone.android.backend.database.diary.dto.BodyCheckIn
import app.theone.android.backend.database.settings.dto.LengthUnit
import app.theone.android.backend.database.settings.dto.Units
import app.theone.android.backend.database.settings.dto.WeightUnit
import app.theone.android.testing.MainDispatcherRule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class FakeBodyCheckInRepository : BodyCheckInRepository {
    val stored = MutableStateFlow<Map<String, BodyCheckIn>>(emptyMap())
    var failNext: Throwable? = null

    override fun observeCheckIns(): Flow<List<BodyCheckIn>> = stored.map { all -> all.values.sortedByDescending { it.date } }

    override suspend fun save(checkIn: BodyCheckIn) {
        failNext?.let {
            failNext = null
            throw it
        }
        stored.value += checkIn.date to checkIn.copy(id = checkIn.date)
    }

    override suspend fun delete(id: String) {
        stored.value -= id
    }
}

class BodyCheckInTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val metric = Units()
    private val imperial = Units(weight = WeightUnit.LB, length = LengthUnit.INCHES)
    private val today = BodyCheckIn(date = "2026-12-28")

    @Test
    fun `typed values are stored in metric`() {
        val typed = mapOf(BodyMeasure.WEIGHT to "160", BodyMeasure.WAIST to "31,5")
        val checkIn = today.withTyped(typed, imperial)!!
        assertEquals(72.57, checkIn.weightKg!!, 0.01)
        assertEquals(80.01, checkIn.waistCm!!, 0.001)
        assertNull(checkIn.hipsCm)
        assertEquals("160 lb · Waist 31.5 in", checkIn.summary(imperial))
    }

    @Test
    fun `nothing filled in or not a number can't be saved`() {
        assertNull(today.withTyped(emptyMap(), metric))
        assertNull(today.withTyped(mapOf(BodyMeasure.WEIGHT to "72", BodyMeasure.WAIST to "abc"), metric))
        assertNull(today.withTyped(mapOf(BodyMeasure.WEIGHT to "0"), metric))
    }

    @Test
    fun `editing one field in other units keeps the rest exact`() {
        val stored = today.copy(weightKg = 72.4, waistCm = 80.0)
        val edited = stored.withTyped(stored.toTyped(imperial) + (BodyMeasure.WAIST to ""), imperial)!!
        assertEquals(72.4, edited.weightKg!!, 0.0)
        assertNull(edited.waistCm)
    }

    @Test
    fun `weight change skips check-ins without a weight`() {
        val list = listOf(
            BodyCheckIn(date = "2026-12-28", weightKg = 72.4),
            BodyCheckIn(date = "2026-12-14", waistCm = 80.0),
            BodyCheckIn(date = "2026-12-01", weightKg = 73.0)
        )
        assertEquals("−0.6 kg since 01-12-2026", weightChange(list, metric))
        assertNull(weightChange(list.take(2), metric))
    }

    @Test
    fun `a day has one check-in, and errors are shown`() = runTest {
        val repository = FakeBodyCheckInRepository()
        val viewModel = BodyCheckInViewModel(repository)
        backgroundScope.launch(mainDispatcherRule.testDispatcher) { viewModel.checkIns.collect {} }

        viewModel.save(today.copy(weightKg = 72.0))
        viewModel.save(today.copy(weightKg = 71.5))
        assertEquals(listOf(71.5), viewModel.checkIns.value.map { it.weightKg })

        repository.failNext = IllegalStateException("offline")
        viewModel.save(today.copy(weightKg = 70.0))
        assertEquals("offline", viewModel.checkInError.value)

        viewModel.delete("2026-12-28")
        assertEquals(emptyList<BodyCheckIn>(), viewModel.checkIns.value)
    }
}
