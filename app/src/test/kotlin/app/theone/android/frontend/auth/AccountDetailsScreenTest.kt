package app.theone.android.frontend.auth

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.theone.android.backend.auth.SignOut
import app.theone.android.backend.auth.UserProfile
import app.theone.android.frontend.shared.theme.NeutralTheme
import app.theone.android.frontend.shared.theme.OneTheme
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Account details on its own (#155): sign-out asks only when changes aren't saved. */
@RunWith(RobolectricTestRunner::class)
class AccountDetailsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private var signedOut = 0

    private fun show(signOut: SignOut) {
        compose.setContent {
            val state by signOut.state.collectAsState()
            val scope = rememberCoroutineScope()
            OneTheme(darkTheme = false) {
                NeutralTheme {
                    AccountDetailsScreen(
                        profile = UserProfile(name = "Test User", email = "user@one.test"),
                        onBack = {},
                        signOutState = state,
                        onSignOut = { scope.launch { signOut.start() } },
                        onSignOutAnyway = signOut::confirm,
                        onStaySignedIn = signOut::cancel
                    )
                }
            }
        }
    }

    @Test
    fun `everything saved signs out at once`() {
        show(SignOut(waitForSaves = {}, endSession = { signedOut++ }))

        compose.onNodeWithText("Sign out").performClick()

        compose.onNodeWithText("Some changes aren't saved yet").assertDoesNotExist()
        compose.runOnIdle { assertEquals(1, signedOut) }
    }

    @Test
    fun `unsaved changes ask, and both answers work`() {
        show(SignOut(waitForSaves = { error("offline") }, endSession = { signedOut++ }))

        compose.onNodeWithText("Sign out").performClick()
        compose.onNodeWithText("Some changes aren't saved yet").assertExists()
        compose.onNodeWithText("Stay signed in").performClick()
        compose.onNodeWithText("Some changes aren't saved yet").assertDoesNotExist()
        compose.onNodeWithText("Sign out").assertIsEnabled()
        compose.runOnIdle { assertEquals(0, signedOut) }

        compose.onNodeWithText("Sign out").performClick()
        compose.onNodeWithText("Sign out anyway").performClick()
        compose.runOnIdle { assertEquals(1, signedOut) }
    }
}
