package app.theone.android.backend.database.dashboard.dao

import app.theone.android.backend.database.FirebaseModule
import app.theone.android.backend.database.dashboard.SupportRepository
import app.theone.android.backend.database.dashboard.dto.SupportMessage
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

class FirestoreSupportRepository : SupportRepository {
    override suspend fun send(message: SupportMessage) {
        val collection = FirebaseModule.userCollection("supportMessages") ?: error("Not signed in")
        val userId = FirebaseModule.auth.currentUser?.uid.orEmpty()
        val write = collection.add(message.copy(userId = userId))
        // Offline, Firestore keeps the write and sends it when the connection is back, but the task only
        // completes then. The handover allows queueing with the sent state shown, so stop waiting after a
        // few seconds; a quick rejection (rules, signed out) still throws through await().
        withTimeoutOrNull(SERVER_WAIT_MILLIS) { write.await() }
    }

    private companion object {
        const val SERVER_WAIT_MILLIS = 4_000L
    }
}
