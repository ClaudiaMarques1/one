package app.theone.android.backend.database

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

object FirebaseModule {
    val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    private var currentFirestore: FirebaseFirestore? = null
    private var emulator: Pair<String, Int>? = null

    /** Not a `lazy` val: after [clearOfflineData] the old instance can't be used again, so the next read makes a new one. */
    val firestore: FirebaseFirestore
        @Synchronized get() = currentFirestore ?: FirebaseFirestore.getInstance().also { instance ->
            emulator?.let { (host, port) -> instance.useEmulator(host, port) }
            currentFirestore = instance
        }

    /**
     * E2E runs only (#80, see [E2eMode]): point Auth and Firestore at the Firebase emulators on the host
     * (10.0.2.2 from an Android emulator). Must run before anything touches [auth] or [firestore]; a second
     * call (activity recreated) is a no-op.
     */
    fun useEmulators(host: String = "10.0.2.2", authPort: Int = 9099, firestorePort: Int = 8080) {
        if (emulator != null) return
        auth.useEmulator(host, authPort)
        emulator = host to firestorePort
    }

    /** Returns once every change made on this phone has reached the server - at once if there are none, never while offline. */
    suspend fun waitForSaves() {
        firestore.waitForPendingWrites().await()
    }

    /** Deletes Firestore's offline copy, with any change that wasn't saved yet (#155). Only call when signed out. */
    suspend fun clearOfflineData() {
        val old = firestore
        try {
            old.terminate().await()
            old.clearPersistence().await()
        } finally {
            forget(old)
        }
    }

    @Synchronized
    private fun forget(instance: FirebaseFirestore) {
        if (currentFirestore === instance) currentFirestore = null
    }

    // Every per-user collection lives at users/{uid}/<name> - see .claude/rules/architecture.md.
    // Returns null when signed out, matching each repository's previous null-safe uid lookup.
    fun userCollection(name: String): CollectionReference? {
        val uid = auth.currentUser?.uid ?: return null
        return firestore.collection("users").document(uid).collection(name)
    }
}
