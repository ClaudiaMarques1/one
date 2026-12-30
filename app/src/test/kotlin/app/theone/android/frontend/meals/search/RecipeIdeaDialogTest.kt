package app.theone.android.frontend.meals.search

import android.content.ActivityNotFoundException
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.theone.android.backend.database.meals.dto.RecipeIdea
import app.theone.android.frontend.shared.theme.NeutralTheme
import app.theone.android.frontend.shared.theme.OneTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The source link of a recipe idea (#156). */
@RunWith(RobolectricTestRunner::class)
class RecipeIdeaDialogTest {
    @get:Rule
    val compose = createComposeRule()

    private fun show(sourceUrl: String, onOpen: (String) -> Unit) {
        val handler = object : UriHandler {
            override fun openUri(uri: String) = onOpen(uri)
        }
        val idea = RecipeIdea(id = "1", name = "Soup", sourceUrl = sourceUrl)
        compose.setContent {
            CompositionLocalProvider(LocalUriHandler provides handler) {
                OneTheme(darkTheme = false) {
                    NeutralTheme { RecipeIdeaDialog(idea, onSave = {}, onDismiss = {}) }
                }
            }
        }
    }

    @Test
    fun `a web address opens`() {
        val opened = mutableListOf<String>()
        show("https://example.com/soup") { opened += it }

        compose.onNodeWithText("View original recipe").performScrollTo().performClick()

        compose.runOnIdle { assertEquals(listOf("https://example.com/soup"), opened) }
    }

    @Test
    fun `another kind of address shows no link`() {
        show("intent://scan/#Intent;end") {}

        compose.onNodeWithText("Soup").assertExists()
        compose.onNodeWithText("View original recipe").assertDoesNotExist()
    }

    @Test
    fun `a link no app can open says so instead of crashing`() {
        show("https://example.com/soup") { throw ActivityNotFoundException() }

        compose.onNodeWithText("View original recipe").performScrollTo().performClick()

        compose.onNodeWithText("Couldn't open the link.").assertExists()
    }
}
