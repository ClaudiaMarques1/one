package app.theone.android.backend.auth

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class PasswordChangeTest {
    private val calls = mutableListOf<String>()
    private val change = PasswordChange(confirmCurrent = { calls += "confirm $it" }, update = { calls += "update $it" })

    private fun failing(error: Throwable) = PasswordChange(confirmCurrent = { throw error }, update = { calls += "update $it" })

    @Test
    fun `the current password is confirmed before the new one is saved`() = runTest {
        change.change("old-pass", "new-pass", "new-pass")

        assertEquals(listOf("confirm old-pass", "update new-pass"), calls)
        assertEquals(PasswordChangeState(changed = true), change.state.value)

        change.reset()
        assertEquals(PasswordChangeState(), change.state.value)
    }

    @Test
    fun `typing mistakes are caught before anything is sent`() = runTest {
        val mistakes = mapOf(
            Triple("", "new-pass", "new-pass") to CURRENT_PASSWORD_MISSING,
            Triple("old-pass", "7-chars", "7-chars") to NEW_PASSWORD_SHORT,
            Triple("old-pass", "old-pass", "old-pass") to NEW_PASSWORD_SAME,
            Triple("old-pass", "new-pass", "new-pasS") to NEW_PASSWORDS_DIFFER
        )
        mistakes.forEach { (typed, problem) ->
            change.change(typed.first, typed.second, typed.third)
            assertEquals(problem, change.state.value.error)
        }
        assertTrue(calls.isEmpty())
    }

    @Test
    fun `a wrong current password changes nothing`() = runTest {
        val wrong = failing(FirebaseAuthInvalidCredentialsException("ERROR_INVALID_CREDENTIAL", "The credential is incorrect."))
        wrong.change("wrong", "new-pass", "new-pass")

        assertEquals(PasswordChangeState(error = CURRENT_PASSWORD_WRONG), wrong.state.value)
        assertTrue(calls.isEmpty())
    }

    @Test
    fun `no connection says so, and a failed save is not reported as changed`() = runTest {
        val offline = failing(FirebaseNetworkException("A network error has occurred."))
        offline.change("old-pass", "new-pass", "new-pass")
        assertEquals("A network error has occurred.", offline.state.value.error)

        val notSaved = PasswordChange(confirmCurrent = {}, update = { error("not saved") })
        notSaved.change("old-pass", "new-pass", "new-pass")
        assertEquals(PasswordChangeState(error = "not saved"), notSaved.state.value)
    }

    @Test
    fun `a new account needs 8 characters`() {
        assertEquals("The password needs at least 8 characters.", signUpPasswordProblem("7-chars"))
        assertNull(signUpPasswordProblem("8--chars"))
    }

    @Test
    fun `an older, shorter password can still be changed`() = runTest {
        change.change("abc123", "new-pass", "new-pass")

        assertEquals(PasswordChangeState(changed = true), change.state.value)
    }

    @Test
    fun `too many tries says to wait`() = runTest {
        val blocked = FirebaseTooManyRequestsException("Blocked due to unusual activity.")
        val change = failing(blocked)
        change.change("wrong", "new-pass", "new-pass")

        assertEquals(TOO_MANY_TRIES, change.state.value.error)
        assertEquals(TOO_MANY_RESETS, requestPasswordReset("user@one.test") { throw blocked })
    }

    @Test
    fun `a second tap while saving does nothing`() = runTest {
        val answer = CompletableDeferred<Unit>()
        val slow = PasswordChange(
            confirmCurrent = {
                calls += "confirm"
                answer.await()
            },
            update = {}
        )
        launch { slow.change("old-pass", "new-pass", "new-pass") }
        runCurrent()
        assertTrue(slow.state.value.saving)

        slow.change("old-pass", "new-pass", "new-pass")
        slow.reset()
        assertTrue(slow.state.value.saving)
        answer.complete(Unit)
        runCurrent()

        assertEquals(listOf("confirm"), calls)
        assertTrue(slow.state.value.changed)
    }

    @Test
    fun `a reset link goes to the typed email, and an unknown one reads the same`() = runTest {
        assertNull(requestPasswordReset(" user@one.test ") { calls += it })
        assertEquals(listOf("user@one.test"), calls)

        val unknown = FirebaseAuthInvalidUserException("ERROR_USER_NOT_FOUND", "There is no user record.")
        assertNull(requestPasswordReset("nobody@one.test") { throw unknown })
    }

    @Test
    fun `a reset needs an email, and other problems keep their own text`() = runTest {
        assertEquals(RESET_EMAIL_MISSING, requestPasswordReset("  ") { calls += it })
        assertTrue(calls.isEmpty())

        val badEmail = FirebaseAuthInvalidCredentialsException("ERROR_INVALID_EMAIL", "The email address is badly formatted.")
        assertEquals("The email address is badly formatted.", requestPasswordReset("user") { throw badEmail })
    }
}
