package app.theone.android.backend.auth

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.theone.android.backend.database.FirebaseModule
import app.theone.android.backend.database.settings.dao.DataStoreSettingsRepository
import app.theone.android.backend.diary.goals.restoreReminders
import app.theone.android.notifications.HabitReminderScheduler
import app.theone.android.notifications.WorkoutDoNotDisturb
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    private val googleAuthClient = GoogleAuthClient(application)

    private val signOut = SignOut(waitForSaves = FirebaseModule::waitForSaves, endSession = { FirebaseModule.auth.signOut() })
    val signOutState: StateFlow<SignOutState> = signOut.state

    /** True while the previous user's data is being removed from the phone; signing in has to wait for it (#155). */
    private val _cleaningUp = MutableStateFlow(FirebaseModule.auth.currentUser == null)
    val cleaningUp: StateFlow<Boolean> = _cleaningUp

    /** Set once a session has ended and its data is gone: the activity restarts, so no screen keeps it in memory. */
    private val _sessionEnded = MutableStateFlow(false)
    val sessionEnded: StateFlow<Boolean> = _sessionEnded

    private var signedInUid: String? = null
    private var userJob: Job? = null

    val currentUser: StateFlow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            onUser(auth.currentUser?.uid)
            trySend(auth.currentUser)
        }
        FirebaseModule.auth.addAuthStateListener(listener)
        awaitClose { FirebaseModule.auth.removeAuthStateListener(listener) }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = FirebaseModule.auth.currentUser
    )

    /** [currentUser] as plain values for the profile screens; null when signed out. */
    val profile: StateFlow<UserProfile?> = currentUser
        .map { it?.toUserProfile() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, FirebaseModule.auth.currentUser?.toUserProfile())

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError

    fun signInWithGoogle(activityContext: Context) {
        viewModelScope.launch {
            _authError.value = null
            googleAuthClient.signIn(activityContext)
                .onFailure { _authError.value = it.message }
        }
    }

    fun signInWithEmail(email: String, password: String) {
        viewModelScope.launch {
            _authError.value = null
            runCatching {
                FirebaseModule.auth.signInWithEmailAndPassword(email, password).await()
            }.onFailure { _authError.value = signInErrorMessage(it) }
        }
    }

    fun signUpWithEmail(email: String, password: String) {
        viewModelScope.launch {
            _authError.value = null
            runCatching {
                FirebaseModule.auth.createUserWithEmailAndPassword(email, password).await()
            }.onFailure { _authError.value = it.message }
        }
    }

    fun signOut() {
        viewModelScope.launch { signOut.start() }
    }

    fun signOutAnyway() = signOut.confirm()

    fun staySignedIn() = signOut.cancel()

    /**
     * Follows every change of user, however it happened. Nobody signed in, also at app start: remove what the last user left,
     * which finishes a clean-up that was cut short and covers phones signed out before #155.
     */
    private fun onUser(uid: String?) {
        if (uid != null && uid == signedInUid) return
        val hadUser = signedInUid != null
        signedInUid = uid
        userJob?.cancel()
        if (uid == null) _cleaningUp.value = true
        userJob = viewModelScope.launch {
            if (uid != null) {
                restoreReminders(getApplication())
            } else {
                removeUserData()
                _cleaningUp.value = false
                if (hadUser) _sessionEnded.value = true
            }
        }
    }

    // Theme, week start and units stay: they belong to the phone (user, #155).
    private suspend fun removeUserData() {
        val context = getApplication<Application>()
        runCleanUp(
            listOf(
                { HabitReminderScheduler.removeAll(context) },
                { HabitReminderScheduler.eraseDeleted(context) },
                { WorkoutDoNotDisturb(context).restore() },
                { DataStoreSettingsRepository(context).clearPersonal() },
                { googleAuthClient.clearSavedAccount() },
                { FirebaseModule.clearOfflineData() }
            )
        )
    }
}
