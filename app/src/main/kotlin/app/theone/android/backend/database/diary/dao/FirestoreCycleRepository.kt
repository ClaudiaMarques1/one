package app.theone.android.backend.database.diary.dao

import app.theone.android.backend.database.FirebaseModule
import app.theone.android.backend.database.diary.CycleRepository
import app.theone.android.backend.database.diary.dto.PeriodLog
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** Periods at `users/{uid}/periods`, one document per start date (owner-only, like every user collection). */
class FirestoreCycleRepository : CycleRepository {
    private fun periods(): CollectionReference? = FirebaseModule.userCollection("periods")

    override fun observePeriods(): Flow<List<PeriodLog>> = callbackFlow {
        val collection = periods()
        if (collection == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val registration = collection
            .orderBy("start", Query.Direction.DESCENDING)
            .limit(60) // ~5 years of monthly periods; predictions only need the latest
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val logs = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(PeriodLog::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(logs)
            }
        awaitClose { registration.remove() }
    }

    override suspend fun logStart(period: PeriodLog, replacing: List<String>) {
        val collection = periods() ?: return
        val batch = FirebaseModule.firestore.batch()
        replacing.filter { it.isNotEmpty() && it != period.start }.forEach { batch.delete(collection.document(it)) }
        batch.set(collection.document(period.start), period.copy(id = ""))
        batch.commit().await()
    }

    override suspend fun setLength(start: String, lengthDays: Int) {
        if (start.isEmpty()) return
        periods()?.document(start)?.update("lengthDays", lengthDays)?.await()
    }

    override suspend fun deletePeriod(start: String) {
        if (start.isEmpty()) return
        periods()?.document(start)?.delete()?.await()
    }
}
