package app.theone.android.exercise.backend

import app.theone.android.backend.database.exercise.dto.Exercise
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExerciseMediaTest {
    private fun exercise(name: String, gifUrl: String) =
        Exercise("id-$name", name, "chest", "barbell", "pectorals", emptyList(), emptyList(), imageUrl = "", gifUrl = gifUrl)

    private val urls = listOf(
        exercise("barbell bench press", "https://cdn/bench.gif"),
        exercise("push-up", "https://cdn/pushup.gif"),
        exercise("no media", "")
    ).gifUrlsByName()

    @Test
    fun `finds the gif by the stored catalog name`() {
        assertEquals("https://cdn/bench.gif", urls.gifUrlFor("barbell bench press"))
    }

    @Test
    fun `ignores case and surrounding spaces`() {
        assertEquals("https://cdn/pushup.gif", urls.gifUrlFor("  Push-Up "))
    }

    @Test
    fun `no gif for a name outside the catalog`() {
        assertNull(urls.gifUrlFor("my own exercise"))
    }

    @Test
    fun `no gif for a catalog exercise without media`() {
        assertNull(urls.gifUrlFor("no media"))
    }
}
