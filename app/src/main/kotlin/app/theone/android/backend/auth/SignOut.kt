package app.theone.android.backend.auth

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withTimeoutOrNull

/** CHECKING while waiting for changes to reach the server; UNSAVED shows the warning. */
enum class SignOutState { IDLE, CHECKING, UNSAVED }

/**
 * Sign-out that doesn't lose changes silently (#155). [waitForSaves] returns once every change has reached the
 * server, which offline is never; after [timeoutMillis] the user decides. [endSession] signs out.
 */
class SignOut(
    private val waitForSaves: suspend () -> Unit,
    private val endSession: () -> Unit,
    private val timeoutMillis: Long = 3_000
) {
    private val _state = MutableStateFlow(SignOutState.IDLE)
    val state: StateFlow<SignOutState> = _state

    suspend fun start() {
        if (_state.value != SignOutState.IDLE) return
        _state.value = SignOutState.CHECKING
        val saved = runCatching { withTimeoutOrNull(timeoutMillis) { waitForSaves() } != null }.getOrDefault(false)
        currentCoroutineContext().ensureActive()
        if (saved) finish() else _state.value = SignOutState.UNSAVED
    }

    /** "Sign out anyway". */
    fun confirm() {
        if (_state.value == SignOutState.UNSAVED) finish()
    }

    /** "Stay signed in". */
    fun cancel() {
        if (_state.value == SignOutState.UNSAVED) _state.value = SignOutState.IDLE
    }

    private fun finish() {
        _state.value = SignOutState.IDLE
        endSession()
    }
}

/** Runs every step in order. One that fails or hangs doesn't stop the ones after it. */
suspend fun runCleanUp(steps: List<suspend () -> Unit>, stepTimeoutMillis: Long = 5_000) {
    steps.forEach { step ->
        runCatching { withTimeoutOrNull(stepTimeoutMillis) { step() } }
        currentCoroutineContext().ensureActive()
    }
}
