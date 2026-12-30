package app.theone.android.backend.database.workout

import app.theone.android.backend.database.workout.dto.CardioSession
import kotlinx.coroutines.flow.Flow

/**
 * Cardio session storage. The app uses [FirestoreCardioRepository]; tests use an in-memory fake.
 */
interface CardioRepository {
    /** Sessions for the signed-in user, newest first; emits an empty list when signed out. */
    fun observeSessions(): Flow<List<CardioSession>>

    suspend fun addSession(session: CardioSession)
}
