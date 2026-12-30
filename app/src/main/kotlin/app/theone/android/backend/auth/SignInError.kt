package app.theone.android.backend.auth

import com.google.firebase.auth.FirebaseAuthException

/** One text for a wrong password and an unknown email, so sign-in doesn't reveal who has an account (#156). */
const val WRONG_SIGN_IN = "Email or password is incorrect."

/** For the rare error without a text of its own. */
const val SOMETHING_WRONG = "Something went wrong. Please try again."

private val ACCOUNT_ERRORS = setOf(
    "ERROR_WRONG_PASSWORD",
    "ERROR_USER_NOT_FOUND",
    "ERROR_USER_DISABLED",
    // What Firebase sends for both when email enumeration protection is on.
    "ERROR_INVALID_CREDENTIAL",
    "ERROR_INVALID_LOGIN_CREDENTIALS"
)

/** The password is wrong, or the account doesn't exist or is disabled. */
fun isAccountError(error: Throwable): Boolean = (error as? FirebaseAuthException)?.errorCode in ACCOUNT_ERRORS

/** What the sign-in screen shows for [error]. Anything that isn't about the account, such as no connection, keeps its own text. */
fun signInErrorMessage(error: Throwable): String? =
    if (isAccountError(error)) WRONG_SIGN_IN else error.message
