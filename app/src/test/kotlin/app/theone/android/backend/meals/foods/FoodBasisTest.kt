package app.theone.android.backend.meals.foods

import app.theone.android.backend.meals.foods.FoodBasis.HUNDRED
import app.theone.android.backend.meals.foods.FoodBasis.MEAL
import app.theone.android.backend.meals.foods.FoodBasis.ONE
import app.theone.android.backend.meals.foods.FoodBasis.PACK
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodBasisTest {
    @Test
    fun `switching converts between 1, 100 and the pack`() {
        val kcal = FoodNumber("350")
        assertEquals("3.5", kcal.converted(HUNDRED, ONE, null).text)
        assertEquals("1750", kcal.converted(HUNDRED, PACK, 500.0).text)
        assertEquals("350", FoodNumber("1750").converted(PACK, HUNDRED, 500.0).text)
    }

    @Test
    fun `switching there and back loses nothing`() {
        val fat = FoodNumber("1.13")
        val back = fat.converted(HUNDRED, ONE, null).converted(ONE, PACK, 330.0).converted(PACK, HUNDRED, 330.0)
        assertEquals("1.13", back.text)
        assertEquals(1.13, back.per100(HUNDRED, 330.0)!!, 0.0)
    }

    @Test
    fun `values are stored per 100`() {
        assertEquals(350.0, FoodNumber("3,5").per100(ONE, null)!!, 0.0)
        assertEquals(8.9, FoodNumber("44.5").per100(PACK, 500.0)!!, 0.0)
        assertEquals(66.666667, FoodNumber("220").per100(PACK, 330.0)!!, 0.0)
        assertNull(FoodNumber("44.5").per100(PACK, null))
        assertNull(FoodNumber("700").per100(MEAL, 500.0))
        assertNull(FoodNumber("abc").per100(HUNDRED, null))
    }

    @Test
    fun `a whole meal keeps its numbers as typed`() {
        assertEquals("700", FoodNumber("700").converted(MEAL, HUNDRED, 500.0).text)
        assertEquals("700", FoodNumber("700").converted(HUNDRED, MEAL, 500.0).text)
    }

    @Test
    fun `typed values need the pack size before a pack`() {
        assertFalse(canSwitchBasis(HUNDRED, PACK, null, hasValues = true))
        assertFalse(canSwitchBasis(PACK, HUNDRED, 0.0, hasValues = true))
        assertTrue(canSwitchBasis(HUNDRED, PACK, 500.0, hasValues = true))
        assertTrue(canSwitchBasis(HUNDRED, PACK, null, hasValues = false))
        assertTrue(canSwitchBasis(HUNDRED, ONE, null, hasValues = true))
        assertTrue(canSwitchBasis(PACK, MEAL, null, hasValues = true))
    }

    @Test
    fun `an amount matches its quick choice`() {
        assertEquals(ONE, basisOf(1.0, 500.0))
        assertEquals(PACK, basisOf(500.0, 500.0))
        assertNull(basisOf(150.0, 500.0))
        assertNull(basisOf(null, 0.0))
    }
}
