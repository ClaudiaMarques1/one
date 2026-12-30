package app.theone.android.backend.database.workout.dao

import app.theone.android.backend.database.FirebaseModule
import app.theone.android.backend.database.workout.CardioRepository
import app.theone.android.backend.database.workout.dto.CardioSession
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestoreCardioRepository : CardioRepository {
    private fun sessionsCollection(): CollectionReference? = FirebaseModule.userCollection("cardioSessions")

    override fun observeSessions(): Flow<List<CardioSession>> = callbackFlow {
        val collection = sessionsCollection()
        if (collection == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val registration = collection
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(365) // same bound as strength sessions
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val sessions = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(CardioSession::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(sessions)
            }
        awaitClose { registration.remove() }
    }

    override suspend fun addSession(session: CardioSession) {
        sessionsCollection()?.add(session)?.await()
    }
}
