package app.theone.android.dashboard.guides.backend

import app.theone.android.backend.database.dashboard.dto.Guide
import app.theone.android.backend.database.dashboard.dto.GuideAccent
import app.theone.android.backend.database.dashboard.dto.NutritionContent
import app.theone.android.backend.database.dashboard.dto.Tip
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class NutritionTextTest {
    private val tips = listOf(
        Tip("protein", "Protein", "Spread protein."),
        Tip("pre", "Training day", "Carbs before."),
        Tip("water", "Hydration", "Water with meals."),
        Tip("post", "Recovery", "Protein and carbs after."),
        Tip("fibre", "Fibre", "Half a plate of veg.")
    )

    // epochDay % 5: 2026-12-18 -> 0, the next day -> 1.
    private val dayZero = LocalDate.of(2026, 12, 18)

    @Test
    fun `the first tip changes from one day to the next`() {
        assertEquals(0L, Math.floorMod(dayZero.toEpochDay(), 5L))
        assertEquals("protein", NutritionText.tipOrder(tips, dayZero, trainingDay = false).first().id)
        assertEquals("pre", NutritionText.tipOrder(tips, dayZero.plusDays(1), trainingDay = false).first().id)
        assertEquals(
            listOf("water", "post", "fibre", "protein", "pre"),
            NutritionText.tipOrder(tips, dayZero.plusDays(2), trainingDay = false).map { it.id }
        )
    }

    @Test
    fun `on a training day Training day and Recovery tips come first, in the day's order`() {
        val order = NutritionText.tipOrder(tips, dayZero.plusDays(2), trainingDay = true).map { it.id }
        assertEquals(listOf("post", "pre", "water", "fibre", "protein"), order)
    }

    @Test
    fun `the card numbers the tip and loops after the last one`() {
        val first = NutritionText.tipCard(tips, dayZero, false, index = 0, savedIds = emptySet())!!
        assertEquals("Tip · Protein", first.label)
        assertEquals("1 of 5", first.position)

        assertEquals("5 of 5", NutritionText.tipCard(tips, dayZero, false, index = 4, savedIds = emptySet())!!.position)
        val looped = NutritionText.tipCard(tips, dayZero, false, index = 5, savedIds = emptySet())!!
        assertEquals("1 of 5", looped.position)
        assertEquals("protein", looped.id)
    }

    @Test
    fun `the card shows Saved for a saved tip`() {
        assertTrue(NutritionText.tipCard(tips, dayZero, false, 0, setOf("protein"))!!.saved)
        assertFalse(NutritionText.tipCard(tips, dayZero, false, 1, setOf("protein"))!!.saved)
    }

    @Test
    fun `no tips means no card`() {
        assertNull(NutritionText.tipCard(emptyList(), dayZero, true, 0, emptySet()))
    }

    @Test
    fun `guide cards carry the read time`() {
        val guide = Guide("g", "Protein basics", 4, GuideAccent.MEALS, "restaurant", "Intro", emptyList())
        assertEquals(
            listOf(GuideCardUi("g", "Protein basics", "4 min read", GuideAccent.MEALS, "restaurant")),
            NutritionText.guideCards(listOf(guide))
        )
        assertEquals("Guide · 5 min read", NutritionText.tagLine(5))
    }

    @Test
    fun `the Today line follows training and rest days`() {
        assertEquals(
            "Today is a training day, so your targets are raised to 2,500\u00A0kcal and 160\u00A0g protein.",
            NutritionText.todayLine(isTrainingDay = true, kcal = 2500, proteinG = 160)
        )
        assertEquals(
            "Today is a rest day. Your targets are 2,300\u00A0kcal and 150\u00A0g protein.",
            NutritionText.todayLine(isTrainingDay = false, kcal = 2300, proteinG = 150)
        )
    }

    @Test
    fun `toggle adds and removes an id`() {
        assertEquals(setOf("a", "b"), NutritionText.toggle(setOf("a"), "b"))
        assertEquals(setOf("a"), NutritionText.toggle(setOf("a", "b"), "b"))
    }

    @Test
    fun `content finds a guide by id`() {
        val guide = Guide("g", "T", 3, GuideAccent.WORKOUT, "water_drop", "I", emptyList())
        assertEquals(guide, NutritionContent(guides = listOf(guide)).guide("g"))
        assertNull(NutritionContent(guides = listOf(guide)).guide("missing"))
        assertNull(NutritionContent(guides = listOf(guide)).guide(null))
    }
}
