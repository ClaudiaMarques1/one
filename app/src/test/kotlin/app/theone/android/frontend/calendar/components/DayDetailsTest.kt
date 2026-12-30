package app.theone.android.frontend.calendar.components

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.theone.android.backend.calendar.DayActivity
import app.theone.android.frontend.shared.theme.OneTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DayDetailsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `an empty day offers a workout, a meal on that date and a diary entry`() {
        val opened = mutableListOf<String>()
        compose.setContent {
            OneTheme(darkTheme = false) {
                Column {
                    DayDetailsSection(
                        selectedDate = "2026-10-14",
                        todayKey = "2026-10-13",
                        activity = DayActivity(),
                        onOpenWorkoutSession = {},
                        onOpenMeals = { opened += it },
                        onLogWorkout = { opened += "workout" },
                        onAddDiaryEntry = { opened += "diary" }
                    )
                }
            }
        }
        compose.onNodeWithText("Nothing planned for this day yet").assertIsDisplayed()
        listOf("Log workout", "Log meal", "Diary entry").forEach { compose.onNodeWithText(it).assertIsDisplayed().performClick() }
        assertEquals(listOf("workout", "2026-10-14", "diary"), opened)
    }
}
