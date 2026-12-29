package app.theone.android.dashboard.guides.backend

import app.theone.android.backend.database.dashboard.dto.NutritionContent
import app.theone.android.backend.database.settings.FakeSettingsRepository
import app.theone.android.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class NutritionViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val settings = FakeSettingsRepository()
    private val viewModel by lazy { NutritionViewModel(settings, NutritionContent()) }

    @Test
    fun `next tip counts up`() {
        assertEquals(0, viewModel.tipIndex.value)
        viewModel.nextTip()
        viewModel.nextTip()
        assertEquals(2, viewModel.tipIndex.value)
    }

    @Test
    fun `saving a tip twice saves then unsaves it`() {
        viewModel.toggleTipSaved("protein")
        assertEquals(setOf("protein"), settings.storedSavedTipIds)

        viewModel.toggleTipSaved("water")
        assertEquals(setOf("protein", "water"), settings.storedSavedTipIds)

        viewModel.toggleTipSaved("protein")
        assertEquals(setOf("water"), settings.storedSavedTipIds)
    }

    @Test
    fun `bookmarking a guide twice saves then unsaves it`() {
        viewModel.toggleGuideSaved("eating-around-training")
        assertEquals(setOf("eating-around-training"), settings.storedSavedGuideIds)

        viewModel.toggleGuideSaved("eating-around-training")
        assertEquals(emptySet<String>(), settings.storedSavedGuideIds)
    }

    @Test
    fun `a failed save shows the error and keeps what was saved`() {
        viewModel.toggleTipSaved("protein")
        settings.failNext = IOException("Disk full")

        viewModel.toggleTipSaved("water")

        assertEquals("Disk full", viewModel.nutritionError.value)
        assertEquals(setOf("protein"), settings.storedSavedTipIds)
        viewModel.clearNutritionError()
        assertNull(viewModel.nutritionError.value)
    }
}
