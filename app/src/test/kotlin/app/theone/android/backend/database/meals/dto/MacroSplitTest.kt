package app.theone.android.backend.database.meals.dto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MacroSplitTest {
    @Test
    fun `targetsFor works out grams from calories - the issue's example`() {
        val targets = MacroSplit(carbsPct = 40, fatPct = 25, proteinPct = 35).targetsFor(kcal = 1500)

        assertEquals(MealTargets(1500, 131, 150, 42, carbsPct = 40, fatPct = 25, proteinPct = 35), targets)
    }

    @Test
    fun `defaults are the 45-30-25 split of 2,500 and 2,300 kcal`() {
        // MealTargets(kcal, proteinG, carbsG, fatG, carbsPct, fatPct, proteinPct)
        assertEquals(MealTargets(2500, 156, 281, 83, 45, 30, 25), DEFAULT_TRAINING_TARGETS)
        assertEquals(MealTargets(2300, 144, 259, 77, 45, 30, 25), DEFAULT_REST_TARGETS)
    }

    @Test
    fun `total line says what's left or over`() {
        assertEquals("Total 100%", MacroSplit(40, 25, 35).totalLine())
        assertEquals("Total 95% · add 5%", MacroSplit(40, 20, 35).totalLine())
        assertEquals("Total 105% · remove 5%", MacroSplit(45, 25, 35).totalLine())
        assertTrue(MacroSplit(40, 25, 35).isComplete)
        assertFalse(MacroSplit(45, 25, 35).isComplete)
    }

    @Test
    fun `steps are clamped to 0 to 100`() {
        val split = MacroSplit(0, 100, 0)

        assertEquals(0, split.withCarbs(-5).carbsPct)
        assertEquals(100, split.withFat(105).fatPct)
        assertEquals(35, split.withProtein(35).proteinPct)
    }

    @Test
    fun `of keeps a stored split that adds up to 100`() {
        val targets = MacroSplit(50, 20, 30).targetsFor(2000)

        assertEquals(MacroSplit(50, 20, 30), MacroSplit.of(targets))
    }

    @Test
    fun `of converts old gram targets to the nearest 5 percent split adding up to 100`() {
        // Old defaults: 2,500 kcal 160 P / 280 C / 80 F and 2,300 kcal 150 P / 250 C / 75 F.
        assertEquals(MacroSplit(45, 30, 25), MacroSplit.of(MealTargets(2500, proteinG = 160, carbsG = 280, fatG = 80)))
        assertEquals(MacroSplit(45, 30, 25), MacroSplit.of(MealTargets(2300, proteinG = 150, carbsG = 250, fatG = 75)))
        // 1/3 each by calories: the rounding still adds up to 100.
        val thirds = MacroSplit.of(MealTargets(1800, proteinG = 150, carbsG = 150, fatG = 67))
        assertEquals(100, thirds.total)
        assertTrue(listOf(thirds.carbsPct, thirds.fatPct, thirds.proteinPct).all { it % MacroSplit.STEP == 0 })
    }

    @Test
    fun `of falls back to the default split when there are no grams`() {
        assertEquals(MacroSplit.DEFAULT, MacroSplit.of(MealTargets(kcal = 2000)))
    }

    @Test
    fun `normalized recalculates old gram targets from their split`() {
        val old = MealTargets(2300, proteinG = 150, carbsG = 250, fatG = 75)

        assertEquals(DEFAULT_REST_TARGETS, MacroSplit.normalized(old))
    }
}
