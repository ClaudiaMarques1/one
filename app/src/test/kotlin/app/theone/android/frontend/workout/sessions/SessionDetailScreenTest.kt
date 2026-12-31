package app.theone.android.frontend.workout.sessions

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.SavedStateHandle
import app.theone.android.backend.database.workout.FakeStrengthRepository
import app.theone.android.backend.database.workout.FakeWorkoutTemplateRepository
import app.theone.android.backend.database.workout.dto.StrengthSession
import app.theone.android.backend.workout.sessions.SessionDetailViewModel
import app.theone.android.frontend.shared.theme.OneTheme
import app.theone.android.frontend.shared.theme.SectionAccent
import app.theone.android.frontend.shared.theme.SectionTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Session detail leaves once when its session goes (#189): a second step back would skip the Workout tab. */
@RunWith(RobolectricTestRunner::class)
class SessionDetailScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val sessions = FakeStrengthRepository(listOf(StrengthSession(id = "s1", date = "2026-10-08", templateName = "Push day")))
    private var backs = 0

    private fun openSession() {
        val viewModel = SessionDetailViewModel(
            savedStateHandle = SavedStateHandle(mapOf(SessionDetailViewModel.ARG_SESSION_ID to "s1")),
            repository = sessions,
            templateRepository = FakeWorkoutTemplateRepository(emptyList())
        )
        compose.setContent {
            OneTheme(darkTheme = false) {
                SectionTheme(SectionAccent.Workout) {
                    SessionDetailScreen(onBack = { backs++ }, onRepeat = { _, _ -> }, viewModel = viewModel)
                }
            }
        }
    }

    @Test
    fun `deleting the workout goes back once`() {
        openSession()

        compose.onNodeWithContentDescription("More options").performClick()
        compose.onNodeWithText("Delete").performClick()
        // The dialog's button: the menu is closed by now.
        compose.onNodeWithText("Delete").performClick()
        compose.waitForIdle()

        assertEquals(emptyList<StrengthSession>(), sessions.stored)
        assertEquals(1, backs)
    }

    @Test
    fun `a workout deleted elsewhere goes back once`() {
        openSession()
        compose.waitForIdle()

        runBlocking { sessions.deleteSession("s1") }
        compose.waitForIdle()

        assertEquals(1, backs)
    }
}
