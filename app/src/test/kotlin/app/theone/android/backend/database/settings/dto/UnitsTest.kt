package app.theone.android.backend.database.settings.dto

import org.junit.Assert.assertEquals
import org.junit.Test

class UnitsTest {
    @Test
    fun `kg shows as before the setting`() {
        assertEquals("60", WeightUnit.KG.format(60.0))
        assertEquals("62.5", WeightUnit.KG.format(62.5))
        assertEquals("0", WeightUnit.KG.format(0.0))
        assertEquals("61.23", WeightUnit.KG.format(WeightUnit.LB.toKg(135.0)))
    }

    @Test
    fun `every weight typed in lb reads back the same after being stored in kg`() {
        for (quarters in 0..4000) {
            val lb = quarters / 4.0
            val typed = if (lb % 1.0 == 0.0) lb.toInt().toString() else lb.toString()
            assertEquals(typed, WeightUnit.LB.format(WeightUnit.LB.toKg(lb)))
        }
        assertEquals("132.3", WeightUnit.LB.format(60.0))
    }

    @Test
    fun `distance, length and energy convert`() {
        assertEquals(3.107, DistanceUnit.MILES.fromKm(5.0), 0.001)
        assertEquals("31.5", LengthUnit.INCHES.format(80.0))
        assertEquals("80", LengthUnit.CM.format(80.0))
        assertEquals(10460, EnergyUnit.KJ.fromKcal(2500))
        assertEquals(2500, EnergyUnit.KCAL.fromKcal(2500))
    }

    @Test
    fun `kcal survive being shown and saved again in kJ`() {
        for (kcal in 0..6000) assertEquals(kcal, EnergyUnit.KJ.toKcal(EnergyUnit.KJ.fromKcal(kcal)))
    }

    @Test
    fun `water in litres or UK fluid ounces`() {
        assertEquals("1.25", WaterUnit.LITRES.ofGlasses(5))
        assertEquals("44", WaterUnit.FL_OZ.ofGlasses(5))
        assertEquals("8.8 fl oz", WaterUnit.FL_OZ.perGlass)
    }
}
