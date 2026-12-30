package app.theone.android.backend.auth

const val RESET_EMAIL_MISSING = "Type your email above first."

/**
 * "Forgot password?" (#154): [send] emails a link to choose a new password. Returns what went wrong, or null when the screen can
 * say the link is on its way - also for an email without an account, so this doesn't reveal who has one (as sign-in, #156).
 */
suspend fun requestPasswordReset(email: String, send: suspend (String) -> Unit): String? {
    val address = email.trim()
    if (address.isEmpty()) return RESET_EMAIL_MISSING
    val error = runCatching { send(address) }.exceptionOrNull() ?: return null
    return if (isAccountError(error)) null else error.message ?: SOMETHING_WRONG
}
