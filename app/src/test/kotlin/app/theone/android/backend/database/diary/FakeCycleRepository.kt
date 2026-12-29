package app.theone.android.backend.database.diary

import app.theone.android.backend.database.diary.dto.PeriodLog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** In-memory [CycleRepository] for tests: one period per start, newest first. Set [failNext] to make the next write throw. */
class FakeCycleRepository(initial: List<PeriodLog> = emptyList()) : CycleRepository {
    private val periods = MutableStateFlow(initial.map { it.copy(id = it.start) })

    var failNext: Throwable? = null

    val stored: List<PeriodLog> get() = periods.value.sortedBy { it.start }

    override fun observePeriods(): Flow<List<PeriodLog>> = periods.map { list -> list.sortedByDescending { it.start } }

    override suspend fun logStart(period: PeriodLog, replacing: List<String>) {
        throwIfFailing()
        val kept = periods.value.filter { it.start != period.start && it.start !in replacing }
        periods.value = kept + period.copy(id = period.start)
    }

    override suspend fun setLength(start: String, lengthDays: Int) {
        throwIfFailing()
        periods.value = periods.value.map { if (it.start == start) it.copy(lengthDays = lengthDays) else it }
    }

    override suspend fun deletePeriod(start: String) {
        throwIfFailing()
        periods.value = periods.value.filter { it.start != start }
    }

    private fun throwIfFailing() {
        failNext?.let {
            failNext = null
            throw it
        }
    }
}
