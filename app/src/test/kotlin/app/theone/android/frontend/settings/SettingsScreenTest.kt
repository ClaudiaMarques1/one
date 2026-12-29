package app.theone.android.frontend.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.theone.android.backend.database.diary.FakeCycleRepository
import app.theone.android.backend.database.settings.FakeSettingsRepository
import app.theone.android.backend.database.settings.dto.EnergyUnit
import app.theone.android.backend.database.settings.dto.ThemeMode
import app.theone.android.backend.diary.cycle.CycleViewModel
import app.theone.android.backend.settings.SettingsViewModel
import app.theone.android.frontend.shared.theme.NeutralTheme
import app.theone.android.frontend.shared.theme.OneTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Settings on its own (#146): a choice is stored and shown as selected, and a section opens. */
@RunWith(RobolectricTestRunner::class)
class SettingsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val settings = FakeSettingsRepository()
    private val viewModel = SettingsViewModel(settings)
    private val cycleViewModel = CycleViewModel(settings, FakeCycleRepository())

    private fun show(content: @Composable () -> Unit) {
        compose.setContent {
            OneTheme(darkTheme = false) { NeutralTheme { content() } }
        }
    }

    @Test
    fun `the theme is stored and a section opens`() {
        var opened: SettingsSection? = null
        show { SettingsScreen(onBack = {}, onOpenSection = { opened = it }, viewModel = viewModel, cycleViewModel = cycleViewModel) }

        compose.onNodeWithText("Dark").performClick()
        compose.onNodeWithText("Dark").assertIsSelected()
        assertEquals(ThemeMode.DARK, settings.storedThemeMode)

        compose.onNodeWithText("Meals").performScrollTo().performClick()
        assertEquals(SettingsSection.MEALS, opened)
    }

    @Test
    fun `the energy unit is stored`() {
        show { SettingsSectionScreen(SettingsSection.MEALS, onBack = {}, viewModel = viewModel, cycleViewModel = cycleViewModel) }

        compose.onNodeWithText("kJ").performScrollTo().performClick()

        // The calorie targets below now end in "kJ" too; only the choice can be selected.
        compose.onNode(hasText("kJ") and isSelectable()).assertIsSelected()
        assertEquals(EnergyUnit.KJ, settings.storedUnits.energy)
    }
}
