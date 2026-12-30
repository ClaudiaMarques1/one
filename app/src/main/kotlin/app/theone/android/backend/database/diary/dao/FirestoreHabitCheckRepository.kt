package app.theone.android.backend.database.diary.dao

import app.theone.android.backend.database.FirebaseModule
import app.theone.android.backend.database.diary.HabitCheckRepository
import app.theone.android.backend.database.diary.dto.HabitChecks
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestoreHabitCheckRepository : HabitCheckRepository {
    private fun checks(): CollectionReference? = FirebaseModule.userCollection("habitChecks")

    override fun observeChecks(date: String): Flow<Set<String>> = callbackFlow {
        val collection = checks()
        if (collection == null) {
            trySend(emptySet())
            close()
            return@callbackFlow
        }

        val registration = collection.document(date).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(snapshot?.toObject(HabitChecks::class.java)?.done.orEmpty().toSet())
        }
        awaitClose { registration.remove() }
    }

    // Adds or removes just this key, so quick taps and a second phone don't undo each other.
    override suspend fun setChecked(date: String, key: String, checked: Boolean) {
        val change = if (checked) FieldValue.arrayUnion(key) else FieldValue.arrayRemove(key)
        checks()?.document(date)?.set(mapOf("done" to change), SetOptions.merge())?.await()
    }
}
