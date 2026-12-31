package app.theone.android.frontend.meals

import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import app.theone.android.backend.database.meals.dto.Recipe
import app.theone.android.frontend.shared.theme.NeutralTheme
import app.theone.android.frontend.shared.theme.OneTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Recipe photos (#125), apart from the loading itself: that needs the network. */
@RunWith(RobolectricTestRunner::class)
class RecipePhotoScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val photo = "https://www.themealdb.com/images/media/meals/a.jpg"
    private val soup = Recipe(id = "1", name = "Soup", portions = 2, kcal = 300, imageUrl = photo)

    @Test
    fun `editing a recipe keeps its photo`() {
        var saved: Recipe? = null
        compose.setContent {
            OneTheme(darkTheme = false) { NeutralTheme { RecipeEditorDialog(soup, onSave = { saved = it }, onDismiss = {}) } }
        }

        compose.onNode(hasSetTextAction() and hasText("Soup")).performTextReplacement("Tomato soup")
        compose.onNodeWithText("Save").performClick()

        compose.runOnIdle { assertEquals("Tomato soup" to soup.imageUrl, saved?.name to saved?.imageUrl) }
    }

    @Test
    fun `the photo credit can't be tapped`() {
        compose.setContent { OneTheme(darkTheme = false) { NeutralTheme { PhotoCredit() } } }

        compose.onNodeWithText("Photo from TheMealDB").assertIsDisplayed().assertHasNoClickAction()
    }

    @Test
    fun `a recipe without a photo shows no empty space or credit`() {
        compose.setContent {
            OneTheme(darkTheme = false) {
                NeutralTheme { RecipeDetailDialog(soup.copy(imageUrl = ""), onEdit = {}, onDelete = {}, onDismiss = {}) }
            }
        }

        compose.onNodeWithText("Soup").assertExists()
        compose.onNodeWithContentDescription("Photo of Soup").assertDoesNotExist()
        compose.onNodeWithText("Photo from TheMealDB").assertDoesNotExist()
    }
}
