package app.theone.android.backend.auth

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SignInErrorTest {
    @Test
    fun `a wrong password, an unknown email and a disabled account read the same`() {
        val errors = listOf(
            FirebaseAuthInvalidCredentialsException("ERROR_WRONG_PASSWORD", "The password is invalid."),
            FirebaseAuthInvalidCredentialsException("ERROR_INVALID_CREDENTIAL", "The credential is incorrect."),
            FirebaseAuthInvalidUserException("ERROR_USER_NOT_FOUND", "There is no user record."),
            FirebaseAuthInvalidUserException("ERROR_USER_DISABLED", "The account has been disabled.")
        )

        assertEquals(setOf<String?>(WRONG_SIGN_IN), errors.map(::signInErrorMessage).toSet())
    }

    @Test
    fun `a blocked sign-in says what to do`() {
        val blocked = FirebaseTooManyRequestsException("We have blocked all requests from this device due to unusual activity.")

        assertEquals("Too many tries. Wait a few minutes, or reset your password.", signInErrorMessage(blocked))
    }

    @Test
    fun `other problems keep their own text`() {
        val badEmail = FirebaseAuthInvalidCredentialsException("ERROR_INVALID_EMAIL", "The email address is badly formatted.")

        assertEquals("The email address is badly formatted.", signInErrorMessage(badEmail))
        assertEquals("A network error has occurred.", signInErrorMessage(FirebaseNetworkException("A network error has occurred.")))
    }
}
