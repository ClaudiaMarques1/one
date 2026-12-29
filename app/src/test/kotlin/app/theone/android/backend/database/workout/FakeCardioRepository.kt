package app.theone.android.backend.database.workout

import app.theone.android.backend.database.workout.dto.CardioSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * In-memory [CardioRepository] for tests: newest `createdAt` first, `addSession` assigns an id.
 * Set [failNext] to make the next write throw it.
 */
class FakeCardioRepository(initial: List<CardioSession> = emptyList()) : CardioRepository {
    private val sessions = MutableStateFlow(initial)
    private var nextId = 1

    var failNext: Throwable? = null

    val stored: List<CardioSession> get() = sessions.value

    override fun observeSessions(): Flow<List<CardioSession>> =
        sessions.map { list -> list.sortedByDescending { it.createdAt } }

    override suspend fun addSession(session: CardioSession) {
        failNext?.let {
            failNext = null
            throw it
        }
        sessions.value = sessions.value + session.copy(id = "cardio-${nextId++}")
    }
}
