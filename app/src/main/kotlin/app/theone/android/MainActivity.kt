package app.theone.android

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import app.theone.android.backend.auth.AuthViewModel
import app.theone.android.backend.database.E2eMode
import app.theone.android.backend.database.FirebaseModule
import app.theone.android.backend.database.settings.dto.isDark
import app.theone.android.frontend.auth.SignInScreen
import app.theone.android.frontend.navigation.OneNavHost
import app.theone.android.frontend.settings.settingsViewModel
import app.theone.android.frontend.shared.theme.OneTheme
import app.theone.android.frontend.utils.LocalUnits
import app.theone.android.frontend.utils.LocalWeekStart
import app.theone.android.notifications.WorkoutDoNotDisturb
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val authViewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Splash (#105): before super.onCreate, so the launch theme hands over to Theme.One. It stays up
        // until the first frame - Sign-in vs Home is already known then (AuthViewModel reads the cached user).
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        // E2E (#80): a debug build started by Maestro with e2e=true uses the local Firebase emulators. This
        // has to happen before Firebase is first used, so it sits here rather than in a repository.
        val debuggable = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        if (E2eMode.useEmulators(debuggable, intent.getStringExtra(E2eMode.EXTRA))) FirebaseModule.useEmulators()
        // A fresh launch can't have a running workout (it lives in saved state), so if the app was killed
        // mid-workout, put Do Not Disturb back to how it was before it (#65).
        if (savedInstanceState == null) lifecycleScope.launch { WorkoutDoNotDisturb(applicationContext).restore() }
        // While the last user's data is being removed (#155) there's nothing to show yet.
        splash.setKeepOnScreenCondition { authViewModel.cleaningUp.value }
        lifecycleScope.launch {
            authViewModel.sessionEnded.first { it }
            restart()
        }
        enableEdgeToEdge()
        setContent {
            // Settings -> Appearance -> Theme; System follows the phone, as before the setting existed.
            val settings = settingsViewModel()
            val themeMode by settings.themeMode.collectAsState()
            // Settings -> General -> Week starts on, for every screen that draws a week (#62).
            val weekStart by settings.weekStart.collectAsState()
            // Settings -> units of measure (#83), for every screen that shows one.
            val units by settings.units.collectAsState()
            val darkTheme = themeMode.isDark(systemDark = isSystemInDarkTheme())
            // enableEdgeToEdge() alone picks status-bar icon colours from the phone's mode, which would
            // leave white icons on a light screen when the app is set to Light on a dark phone.
            LaunchedEffect(darkTheme) {
                val style = if (darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            CompositionLocalProvider(LocalWeekStart provides weekStart, LocalUnits provides units) {
                OneTheme(darkTheme = darkTheme) {
                    val currentUser by authViewModel.currentUser.collectAsState()
                    val cleaningUp by authViewModel.cleaningUp.collectAsState()
                    if (currentUser == null && cleaningUp) {
                        Surface(modifier = Modifier.fillMaxSize()) {}
                    } else if (currentUser == null) {
                        SignInScreen(viewModel = authViewModel)
                    } else {
                        OneNavHost(authViewModel = authViewModel)
                    }
                }
            }
        }
    }

    /**
     * A new activity after sign-out (#155). ViewModels and saved state live as long as the activity, so the next user could
     * otherwise see the last one's data or running workout. The extras keep an E2E run on the emulators.
     */
    private fun restart() {
        startActivity(
            Intent(this, MainActivity::class.java)
                .putExtras(intent)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
    }
}
