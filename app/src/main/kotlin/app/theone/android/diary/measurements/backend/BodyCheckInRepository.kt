package app.theone.android.diary.measurements.backend

import kotlinx.coroutines.flow.Flow

/** Body check-in storage (#90); tests use an in-memory fake. */
interface BodyCheckInRepository {
    /** The signed-in user's check-ins, newest first; empty when signed out. */
    fun observeCheckIns(): Flow<List<BodyCheckIn>>

    /** Adds or replaces the check-in of its date. */
    suspend fun save(checkIn: BodyCheckIn)

    suspend fun delete(id: String)
}
