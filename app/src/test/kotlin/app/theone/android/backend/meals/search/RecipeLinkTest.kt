package app.theone.android.backend.meals.search

import app.theone.android.backend.database.meals.dto.RecipeIdea
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecipeLinkTest {
    private fun source(url: String) = RecipeIdea(id = "1", name = "Soup", sourceUrl = url).webSource

    @Test
    fun `web addresses are kept`() {
        assertEquals("https://example.com/recipe?id=1", source("https://example.com/recipe?id=1"))
        assertEquals("http://example.com", source(" http://example.com "))
    }

    @Test
    fun `anything else is not a link`() {
        listOf(
            "",
            "example.com/recipe",
            "https://",
            "https:///recipe",
            "tel:123456",
            "javascript:alert(1)",
            "file:///sdcard/a.html",
            "content://contacts/people",
            "intent://scan/#Intent;scheme=zxing;end",
            "market://details?id=com.example",
            "see https://example.com",
            "https://example.com and more"
        ).forEach { assertNull(it, source(it)) }
    }
}
