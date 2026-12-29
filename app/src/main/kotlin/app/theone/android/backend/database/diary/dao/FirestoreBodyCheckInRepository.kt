package app.theone.android.backend.database.diary.dao

import app.theone.android.backend.database.FirebaseModule
import app.theone.android.backend.database.diary.BodyCheckInRepository
import app.theone.android.backend.database.diary.dto.BodyCheckIn
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestoreBodyCheckInRepository : BodyCheckInRepository {
    private fun collection(): CollectionReference? = FirebaseModule.userCollection("bodyMeasurements")

    override fun observeCheckIns(): Flow<List<BodyCheckIn>> = callbackFlow {
        val collection = collection()
        if (collection == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val registration = collection
            .orderBy("date", Query.Direction.DESCENDING)
            .limit(365) // bounds re-read cost, like diary entries
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snapshot?.documents?.mapNotNull { it.toObject(BodyCheckIn::class.java)?.copy(id = it.id) }.orEmpty())
            }
        awaitClose { registration.remove() }
    }

    override suspend fun save(checkIn: BodyCheckIn) {
        if (checkIn.date.isEmpty()) return
        collection()?.document(checkIn.date)?.set(checkIn.copy(id = checkIn.date))?.await()
    }

    override suspend fun delete(id: String) {
        if (id.isEmpty()) return
        collection()?.document(id)?.delete()?.await()
    }
}
