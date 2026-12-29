package app.theone.android.backend.auth

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SignOutTest {
    private var sessionsEnded = 0

    private fun signOut(waitForSaves: suspend () -> Unit) = SignOut(waitForSaves, endSession = { sessionsEnded++ })

    @Test
    fun `everything saved signs out without asking`() = runTest {
        val signOut = signOut {}

        signOut.start()

        assertEquals(1, sessionsEnded)
        assertEquals(SignOutState.IDLE, signOut.state.value)
    }

    @Test
    fun `changes that don't get saved in time ask first`() = runTest {
        val signOut = signOut { awaitCancellation() }

        signOut.start()

        assertEquals(3_000, currentTime)
        assertEquals(SignOutState.UNSAVED, signOut.state.value)
        assertEquals(0, sessionsEnded)
    }

    @Test
    fun `a failed check asks first`() = runTest {
        val signOut = signOut { error("no connection") }

        signOut.start()

        assertEquals(SignOutState.UNSAVED, signOut.state.value)
        assertEquals(0, sessionsEnded)
    }

    @Test
    fun `staying signed in keeps the session and can be tried again`() = runTest {
        val signOut = signOut { awaitCancellation() }
        signOut.start()

        signOut.cancel()

        assertEquals(SignOutState.IDLE, signOut.state.value)
        assertEquals(0, sessionsEnded)
        signOut.start()
        assertEquals(SignOutState.UNSAVED, signOut.state.value)
    }

    @Test
    fun `sign out anyway ends the session once`() = runTest {
        val signOut = signOut { awaitCancellation() }
        signOut.start()

        signOut.confirm()
        signOut.confirm()

        assertEquals(1, sessionsEnded)
    }

    @Test
    fun `a second tap while checking does nothing`() = runTest {
        var checks = 0
        val signOut = signOut {
            checks++
            awaitCancellation()
        }
        val first = launch { signOut.start() }
        runCurrent()
        assertEquals(SignOutState.CHECKING, signOut.state.value)

        signOut.start()

        assertEquals(1, checks)
        first.cancel()
    }

    @Test
    fun `the clean-up goes on past a step that fails or hangs`() = runTest {
        val done = mutableListOf<String>()

        runCleanUp(
            listOf(
                { done += "reminders" },
                { error("broken") },
                { awaitCancellation() },
                { done += "offline data" }
            )
        )

        assertEquals(listOf("reminders", "offline data"), done)
    }
}
