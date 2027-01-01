package app.theone.android.frontend.utils

import androidx.compose.runtime.staticCompositionLocalOf
import app.theone.android.backend.auth.SignInMethod

/** How the user signed in: a Google account gets the calendar app, others an `.ics` file (#101). */
val LocalSignInMethod = staticCompositionLocalOf { SignInMethod.OTHER }
