package app.theone.android.frontend.settings

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.theone.android.frontend.shared.theme.NeutralTheme
import app.theone.android.frontend.shared.theme.OneTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AboutCardTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the recipe source opens TheMealDB`() {
        val opened = mutableListOf<String>()
        val browser = object : UriHandler {
            override fun openUri(uri: String) {
                opened += uri
            }
        }
        compose.setContent {
            CompositionLocalProvider(LocalUriHandler provides browser) {
                OneTheme(darkTheme = false) { NeutralTheme { AboutCard(onOpenTerms = {}, onOpenPrivacy = {}) } }
            }
        }

        compose.onNodeWithText("Recipes and photos from TheMealDB").performClick()
        assertEquals(listOf("https://www.themealdb.com/"), opened)
    }
}
