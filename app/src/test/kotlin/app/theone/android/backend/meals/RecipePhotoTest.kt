package app.theone.android.backend.meals

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipePhotoTest {
    private val mealDb = "https://www.themealdb.com/images/media/meals/abc.jpg"

    @Test
    fun `TheMealDB's photos load in the size that is shown`() {
        assertEquals("$mealDb/small", photoAddress(mealDb, PhotoSize.ROW))
        assertEquals("$mealDb/large", photoAddress(mealDb, PhotoSize.LARGE))
        assertTrue(isMealDbPhoto(mealDb))
    }

    @Test
    fun `other https photos load as they are, without the credit`() {
        assertEquals("https://example.com/a.jpg", photoAddress("https://example.com/a.jpg", PhotoSize.ROW))
        assertFalse(isMealDbPhoto("https://example.com/a.jpg"))
    }

    @Test
    fun `anything else is no photo`() {
        listOf("", "http://example.com/a.jpg", "file:///data/a.jpg", "content://media/1").forEach {
            assertNull(it, photoAddress(it, PhotoSize.LARGE))
        }
    }
}
