package app.theone.android.frontend.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import app.theone.android.frontend.shared.theme.MonochromeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The sign-in form on its own: which errors show, and that an error leaves the form open to try again. */
@RunWith(RobolectricTestRunner::class)
class SignInScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private var error by mutableStateOf<String?>(null)
    private var isSignUpMode by mutableStateOf(false)
    private var submitted = 0
    private var resetSent by mutableStateOf(false)

    private fun show() {
        compose.setContent {
            MonochromeTheme {
                SignInScreenContent(
                    email = "user@one.test",
                    password = "pass-123",
                    isSignUpMode = isSignUpMode,
                    error = error,
                    onEmailChange = {},
                    onPasswordChange = {},
                    onToggleMode = { isSignUpMode = !isSignUpMode },
                    onSubmit = { submitted++ },
                    onGoogleClick = {},
                    resetSent = resetSent,
                    onForgotPassword = { resetSent = true }
                )
            }
        }
    }

    @Test
    fun `an error shows and signing in can be tried again`() {
        show()
        compose.onNodeWithText("Email or password is incorrect.").assertDoesNotExist()

        error = "Email or password is incorrect."

        compose.onNodeWithText("Email or password is incorrect.").assertIsDisplayed()
        compose.onNodeWithText("Sign in").performClick()
        compose.runOnIdle { assertEquals(1, submitted) }
    }

    @Test
    fun `a forgotten password can be reset from sign in only`() {
        show()
        compose.onNodeWithText("Forgot password?").performClick()
        compose.onNodeWithText("If there's an account for this email", substring = true).assertIsDisplayed()

        compose.onNodeWithText("Don't have an account? Sign up").performClick()
        compose.onNodeWithText("Forgot password?").assertDoesNotExist()
        compose.onNodeWithText("If there's an account for this email", substring = true).assertDoesNotExist()
    }

    @Test
    fun `the password rules show at sign up only`() {
        show()
        compose.onNodeWithText("At least 8 characters", substring = true).assertDoesNotExist()

        compose.onNodeWithText("Don't have an account? Sign up").performClick()
        compose.onNodeWithText("At least 8 characters", substring = true).assertIsDisplayed()
    }

    @Test
    fun `an error at sign up keeps the sign up form open`() {
        show()
        compose.onNodeWithText("Don't have an account? Sign up").performClick()

        error = "The email address is already in use by another account."

        compose.onNodeWithText("The email address is already in use by another account.").assertIsDisplayed()
        compose.onNodeWithText("Create account").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp-land")
    fun `the lowest button can be scrolled to in landscape`() {
        show()

        compose.onNodeWithText("Continue with Google").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `a rotation keeps the email and mode but not the password`() {
        val rotation = StateRestorationTester(compose)
        var sent: Pair<String, String>? = null
        rotation.setContent {
            MonochromeTheme {
                SignInForm(
                    error = null,
                    resetSent = false,
                    onSignIn = { _, _ -> },
                    onSignUp = { email, password -> sent = email to password },
                    onGoogleClick = {},
                    onForgotPassword = {}
                )
            }
        }
        compose.onNodeWithText("Don't have an account? Sign up").performClick()
        compose.onNodeWithText("Email").performTextInput("user@one.test")
        compose.onNodeWithText("Password").performTextInput("Secret-123")

        rotation.emulateSavedInstanceStateRestore()

        compose.onNodeWithText("Email").assertTextContains("user@one.test")
        compose.onNodeWithText("Create account").performClick()
        compose.runOnIdle { assertEquals("user@one.test" to "", sent) }
    }
}
