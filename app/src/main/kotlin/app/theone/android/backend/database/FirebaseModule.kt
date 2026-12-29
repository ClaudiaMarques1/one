package app.theone.android.backend.database

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore

object FirebaseModule {
    val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    private var onEmulators = false

    /**
     * E2E runs only (#80, see [E2eMode]): point Auth and Firestore at the Firebase emulators on the host
     * (10.0.2.2 from an Android emulator). Must run before anything touches [auth] or [firestore]; a second
     * call (activity recreated) is a no-op.
     */
    fun useEmulators(host: String = "10.0.2.2", authPort: Int = 9099, firestorePort: Int = 8080) {
        if (onEmulators) return
        auth.useEmulator(host, authPort)
        firestore.useEmulator(host, firestorePort)
        onEmulators = true
    }

    // Every per-user collection lives at users/{uid}/<name> - see .claude/rules/architecture.md.
    // Returns null when signed out, matching each repository's previous null-safe uid lookup.
    fun userCollection(name: String): CollectionReference? {
        val uid = auth.currentUser?.uid ?: return null
        return firestore.collection("users").document(uid).collection(name)
    }
}
