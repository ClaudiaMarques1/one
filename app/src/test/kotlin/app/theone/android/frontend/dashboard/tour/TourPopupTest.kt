package app.theone.android.frontend.dashboard.tour

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.theone.android.backend.dashboard.tour.TourStep
import app.theone.android.frontend.shared.theme.OneTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The tour popup on its own (#167): which buttons each end has, and what they call. */
@RunWith(RobolectricTestRunner::class)
class TourPopupTest {
    @get:Rule
    val compose = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun show(step: TourStep) {
        compose.setContent {
            OneTheme(darkTheme = false) {
                TourPopup(step, onBack = { calls += "back" }, onNext = { calls += "next" }, onClose = { calls += "close" })
            }
        }
    }

    @Test
    fun `the first page has no back arrow`() {
        show(TourStep.HOME)

        compose.onNodeWithContentDescription("Previous").assertDoesNotExist()
        compose.onNodeWithContentDescription("Next").performClick()
        compose.onNodeWithText("Skip").performClick()

        assertEquals(listOf("next", "close"), calls)
    }

    @Test
    fun `the last page ends with get started`() {
        show(TourStep.DIARY)

        compose.onNodeWithContentDescription("Next").assertDoesNotExist()
        compose.onNodeWithContentDescription("Previous").performClick()
        compose.onNodeWithText("Get started").performClick()

        assertEquals(listOf("back", "close"), calls)
    }
}
