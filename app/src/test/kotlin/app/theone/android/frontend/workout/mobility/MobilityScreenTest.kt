package app.theone.android.frontend.workout.mobility

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import app.theone.android.backend.database.workout.dao.MobilityContentLoader
import app.theone.android.backend.workout.mobility.MobilityViewModel
import app.theone.android.frontend.shared.theme.OneTheme
import app.theone.android.frontend.shared.theme.SectionAccent
import app.theone.android.frontend.shared.theme.SectionTheme
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The Mobility tab and routine page (#111) over the bundled routines. */
@RunWith(RobolectricTestRunner::class)
class MobilityScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val routines = MobilityContentLoader.load(ApplicationProvider.getApplicationContext())
    private var opened: String? = null

    private fun openTab() {
        val viewModel = MobilityViewModel(flowOf(routines))
        compose.setContent {
            OneTheme(darkTheme = false) {
                SectionTheme(SectionAccent.Workout) {
                    val state by viewModel.list.collectAsState()
                    MobilityListContent(state, viewModel::selectCategory, viewModel::setQuery, onOpenRoutine = { opened = it })
                }
            }
        }
    }

    @Test
    fun `the rail switches category and a row opens its routine`() {
        openTab()
        compose.onNodeWithText("YOGA · 5").assertIsDisplayed()

        compose.onNodeWithText("Stretching").performClick()
        compose.onNodeWithText("AFTER CARDIO").assertIsDisplayed()
        compose.onNodeWithText("After running").performClick()

        assertEquals("srun", opened)
    }

    @Test
    fun `search finds routines in every category and says when there are none`() {
        openTab()

        compose.onNode(hasSetTextAction()).performTextReplacement("core")
        compose.onNodeWithText("Core basics").assertIsDisplayed()

        compose.onNode(hasSetTextAction()).performTextReplacement("zzz")
        compose.onNodeWithText("No matches").assertIsDisplayed()
    }

    @Test
    fun `the routine page shows its tags and moves, with no start button yet`() {
        compose.setContent {
            OneTheme(darkTheme = false) {
                MobilityRoutineScreen(routine = routines.first { it.id == "srun" }, onBack = {})
            }
        }

        compose.onNodeWithText("6 stretches").assertIsDisplayed()
        compose.onNodeWithText("Standing calf stretch").assertIsDisplayed()
        compose.onNodeWithText("Start routine").assertDoesNotExist()
    }
}
