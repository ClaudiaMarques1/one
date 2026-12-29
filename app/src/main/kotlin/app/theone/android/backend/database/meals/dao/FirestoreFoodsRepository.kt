package app.theone.android.backend.database.meals.dao

import app.theone.android.backend.database.FirebaseModule
import app.theone.android.backend.database.meals.FoodsRepository
import app.theone.android.backend.database.meals.dto.SavedFood
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirestoreFoodsRepository : FoodsRepository {
    private fun collection(): CollectionReference? = FirebaseModule.userCollection("foods")

    override fun observeFoods(): Flow<List<SavedFood>> = callbackFlow {
        val collection = collection()
        if (collection == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val registration = collection
            .orderBy("name", Query.Direction.ASCENDING)
            .limit(500)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snapshot?.documents?.mapNotNull { it.toObject(SavedFood::class.java)?.copy(id = it.id) }.orEmpty())
            }
        awaitClose { registration.remove() }
    }

    override suspend fun saveFood(food: SavedFood) {
        if (food.id.isEmpty()) return
        collection()?.document(food.id)?.set(food)?.await()
    }

    override suspend fun deleteFood(id: String) {
        if (id.isEmpty()) return
        collection()?.document(id)?.delete()?.await()
    }
}
