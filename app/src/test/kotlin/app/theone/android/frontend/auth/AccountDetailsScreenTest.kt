package app.theone.android.frontend.auth

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import app.theone.android.backend.auth.PasswordChange
import app.theone.android.backend.auth.SignInMethod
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

    private val sent = mutableListOf<String>()
    private val passwordChange = PasswordChange(confirmCurrent = { sent += it }, update = { sent += it })

    private fun show(signOut: SignOut = SignOut({}, {}), method: SignInMethod = SignInMethod.EMAIL_PASSWORD) {
        compose.setContent {
            val state by signOut.state.collectAsState()
            val passwordState by passwordChange.state.collectAsState()
            val scope = rememberCoroutineScope()
            OneTheme(darkTheme = false) {
                NeutralTheme {
                    AccountDetailsScreen(
                        profile = UserProfile(name = "Test User", email = "user@one.test", signInMethod = method),
                        onBack = {},
                        signOutState = state,
                        onSignOut = { scope.launch { signOut.start() } },
                        onSignOutAnyway = signOut::confirm,
                        onStaySignedIn = signOut::cancel,
                        passwordState = passwordState,
                        onChangePassword = { current, new, repeated -> scope.launch { passwordChange.change(current, new, repeated) } },
                        onPasswordClosed = passwordChange::reset
                    )
                }
            }
        }
    }

    private fun type(label: String, text: String) = compose.onNodeWithText(label).performTextReplacement(text)

    @Test
    fun `the password can be changed, after a mistake too`() {
        show()
        compose.onNodeWithText("Change password").performClick()
        type("Current password", "old-pass")
        type("New password", "New-pass1")
        type("New password again", "other")
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("The new passwords don't match.").assertExists()

        type("New password again", "New-pass1")
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("Password changed").assertExists()
        compose.runOnIdle { assertEquals(listOf("old-pass", "New-pass1"), sent) }

        compose.onNodeWithText("OK").performClick()
        compose.onNodeWithText("Password changed").assertDoesNotExist()
        compose.onNodeWithText("Current password").assertDoesNotExist()
    }

    @Test
    fun `closing the dialog clears its error`() {
        show()
        compose.onNodeWithText("Change password").performClick()
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("Enter your current password.").assertExists()
        compose.onNodeWithContentDescription("Close").performClick()

        compose.onNodeWithText("Change password").performClick()
        compose.onNodeWithText("Enter your current password.").assertDoesNotExist()
    }

    @Test
    fun `a Google account has no password to change`() {
        show(method = SignInMethod.GOOGLE)
        compose.onNodeWithText("Google").assertExists()
        compose.onNodeWithText("Change password").assertDoesNotExist()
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
