package app.theone.android.backend.database.diary

import app.theone.android.backend.database.diary.dto.PeriodLog
import kotlinx.coroutines.flow.Flow

/** Logged periods (#91). The app uses [FirestoreCycleRepository]; tests use an in-memory fake. */
interface CycleRepository {
    /** The signed-in user's periods, newest start first; an empty list when signed out. */
    fun observePeriods(): Flow<List<PeriodLog>>

    /** Logs a period starting on [period]'s start and removes the starts in [replacing], in one write. */
    suspend fun logStart(period: PeriodLog, replacing: List<String> = emptyList())

    /** "Period ended this day": the period that started on [start] now lasts [lengthDays]. */
    suspend fun setLength(start: String, lengthDays: Int)

    suspend fun deletePeriod(start: String)
}
