package app.theone.android.backend.database.workout

import app.theone.android.backend.database.workout.dto.StrengthSession
import app.theone.android.backend.database.workout.dto.TemplateExercise
import kotlinx.coroutines.flow.Flow

/**
 * Strength session storage. The app uses [FirestoreStrengthRepository]; tests use an in-memory
 * fake, so ViewModel logic is unit-testable without Firebase.
 */
interface StrengthRepository {
    /** Sessions for the signed-in user, newest first; emits an empty list when signed out. */
    fun observeSessions(): Flow<List<StrengthSession>>

    suspend fun addSession(session: StrengthSession)

    /** Overwrites the session with the same id (session detail's Edit sets, #48). */
    suspend fun updateSession(session: StrengthSession)

    suspend fun deleteSession(id: String)

    /**
     * Saves [session] and, when [templateId] and [templateExercises] are both given, carries the
     * logged exercises back onto that template - atomically, so neither write lands without the other.
     */
    suspend fun addSessionAndUpdateTemplate(
        session: StrengthSession,
        templateId: String?,
        templateExercises: List<TemplateExercise>?
    )
}
