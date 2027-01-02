package app.theone.android.backend.auth

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.theone.android.backend.database.FirebaseModule
import app.theone.android.backend.database.settings.dao.DataStoreSettingsRepository
import app.theone.android.backend.database.workout.dao.AndroidCalendarRepository
import app.theone.android.backend.diary.goals.restoreReminders
import app.theone.android.backend.workout.planner.CalendarSync
import app.theone.android.notifications.HabitReminderScheduler
import app.theone.android.notifications.WorkoutDoNotDisturb
import app.theone.android.notifications.WorkoutReminderScheduler
import com.google.firebase.auth.EmailAuthProvider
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
import java.time.LocalDate

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    private val googleAuthClient = GoogleAuthClient(application)

    private val signOut = SignOut(waitForSaves = FirebaseModule::waitForSaves, endSession = { FirebaseModule.auth.signOut() })
    val signOutState: StateFlow<SignOutState> = signOut.state

    private val passwordChange = PasswordChange(
        confirmCurrent = { password ->
            val user = checkNotNull(FirebaseModule.auth.currentUser)
            user.reauthenticate(EmailAuthProvider.getCredential(user.email.orEmpty(), password)).await()
        },
        update = { password -> checkNotNull(FirebaseModule.auth.currentUser).updatePassword(password).await() }
    )
    val passwordChangeState: StateFlow<PasswordChangeState> = passwordChange.state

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

    /** "Forgot password?" was handled: the sign-in screen says a link is on its way (#154). */
    private val _resetSent = MutableStateFlow(false)
    val resetSent: StateFlow<Boolean> = _resetSent

    fun signInWithGoogle(activityContext: Context) {
        viewModelScope.launch {
            clearMessages()
            googleAuthClient.signIn(activityContext)
                .onFailure { _authError.value = it.message }
        }
    }

    fun signInWithEmail(email: String, password: String) {
        viewModelScope.launch {
            clearMessages()
            runCatching {
                FirebaseModule.auth.signInWithEmailAndPassword(email, password).await()
            }.onFailure { _authError.value = signInErrorMessage(it) }
        }
    }

    fun signUpWithEmail(email: String, password: String) {
        viewModelScope.launch {
            clearMessages()
            passwordRulesProblem(password)?.let {
                _authError.value = it
                return@launch
            }
            runCatching {
                FirebaseModule.auth.createUserWithEmailAndPassword(email, password).await()
            }.onFailure { _authError.value = otherErrorMessage(it) }
        }
    }

    fun resetPassword(email: String) {
        viewModelScope.launch {
            clearMessages()
            val error = requestPasswordReset(email) { FirebaseModule.auth.sendPasswordResetEmail(it).await() }
            _authError.value = error
            _resetSent.value = error == null
        }
    }

    private fun clearMessages() {
        _authError.value = null
        _resetSent.value = false
    }

    fun changePassword(current: String, new: String, repeated: String) {
        viewModelScope.launch { passwordChange.change(current, new, repeated) }
    }

    fun closePasswordChange() = passwordChange.reset()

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

    private suspend fun removeCalendarEvents(context: Context) =
        CalendarSync(AndroidCalendarRepository(context), DataStoreSettingsRepository(context)).sync(emptyList(), LocalDate.now())

    // Theme, week start and units stay: they belong to the phone (user, #155).
    private suspend fun removeUserData() {
        val context = getApplication<Application>()
        runCleanUp(
            listOf(
                { HabitReminderScheduler.removeAll(context) },
                { WorkoutReminderScheduler.removeAll(context) },
                // Before the settings are cleared: they say which calendar events are the app's.
                { removeCalendarEvents(context) },
                { HabitReminderScheduler.eraseDeleted(context) },
                { WorkoutDoNotDisturb(context).restore() },
                { DataStoreSettingsRepository(context).clearPersonal() },
                { googleAuthClient.clearSavedAccount() },
                { FirebaseModule.clearOfflineData() }
            )
        )
    }
}
