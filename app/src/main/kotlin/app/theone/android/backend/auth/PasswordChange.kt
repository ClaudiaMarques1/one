package app.theone.android.backend.auth

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

const val CURRENT_PASSWORD_MISSING = "Enter your current password."
const val CURRENT_PASSWORD_WRONG = "Your current password is incorrect."
const val NEW_PASSWORD_SAME = "The new password is the same as the current one."
const val NEW_PASSWORDS_DIFFER = "The new passwords don't match."

data class PasswordChangeState(val saving: Boolean = false, val error: String? = null, val changed: Boolean = false)

/**
 * Changing the password in Account details (#154). [confirmCurrent] signs in again with the current password, so someone
 * holding an unlocked phone can't take over the account; it is also the recent sign-in Firebase asks for. [update] saves the
 * new one. No password is kept in [state].
 */
class PasswordChange(private val confirmCurrent: suspend (String) -> Unit, private val update: suspend (String) -> Unit) {
    private val _state = MutableStateFlow(PasswordChangeState())
    val state: StateFlow<PasswordChangeState> = _state

    suspend fun change(current: String, new: String, repeated: String) {
        if (_state.value.saving) return
        val problem = passwordProblem(current, new, repeated)
        if (problem != null) {
            _state.value = PasswordChangeState(error = problem)
            return
        }
        _state.value = PasswordChangeState(saving = true)
        val error = runCatching { confirmCurrent(current) }.fold(
            onSuccess = { runCatching { update(new) }.exceptionOrNull()?.let(::otherErrorMessage) },
            onFailure = { if (isAccountError(it)) CURRENT_PASSWORD_WRONG else otherErrorMessage(it) }
        )
        currentCoroutineContext().ensureActive()
        _state.value = PasswordChangeState(error = error, changed = error == null)
    }

    /** The dialog was closed: the next one starts clean. */
    fun reset() {
        if (!_state.value.saving) _state.value = PasswordChangeState()
    }
}

/** What is wrong with the typed passwords, or null when they can be sent. */
fun passwordProblem(current: String, new: String, repeated: String): String? = when {
    current.isEmpty() -> CURRENT_PASSWORD_MISSING
    new == current -> NEW_PASSWORD_SAME
    missingInPassword(new).isNotEmpty() -> passwordRulesProblem(new, "The new password")
    new != repeated -> NEW_PASSWORDS_DIFFER
    else -> null
}
