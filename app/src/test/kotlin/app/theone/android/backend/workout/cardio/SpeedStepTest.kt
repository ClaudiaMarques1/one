package app.theone.android.backend.workout.cardio

import app.theone.android.backend.database.workout.dto.CardioActivity
import app.theone.android.backend.database.workout.dto.Intensity
import org.junit.Assert.assertEquals
import org.junit.Test

class SpeedStepTest {
    private fun CardioActivity.faster(intensity: Intensity) = stepSpeed(intensity, speed(intensity), faster = true)

    private fun CardioActivity.slower(intensity: Intensity) = stepSpeed(intensity, speed(intensity), faster = false)

    @Test
    fun `treadmill steps half a km per hour`() {
        val kmh = CardioActivity.TREADMILL.faster(Intensity.HARD)
        assertEquals(13.5, kmh, 1e-9)
        assertEquals("13.5 km/h · 1%", CardioActivity.TREADMILL.targetText(Intensity.HARD, kmh))
        assertEquals("13.5", CardioActivity.TREADMILL.metricValue(Intensity.HARD, kmh))
    }

    @Test
    fun `running steps pace by 5 s per km`() {
        val kmh = CardioActivity.RUNNING.faster(Intensity.MODERATE)
        assertEquals("5:55 /km", CardioActivity.RUNNING.targetText(Intensity.MODERATE, kmh))
        assertEquals("6:05", CardioActivity.RUNNING.metricValue(Intensity.MODERATE, CardioActivity.RUNNING.slower(Intensity.MODERATE)))
    }

    @Test
    fun `rowing steps the split by 5 s per 500 m`() {
        val kmh = CardioActivity.ROWING.faster(Intensity.MODERATE)
        assertEquals("2:05 /500m", CardioActivity.ROWING.targetText(Intensity.MODERATE, kmh))
    }

    @Test
    fun `cycling and cross trainer step one level`() {
        val bike = CardioActivity.CYCLING.faster(Intensity.MODERATE)
        assertEquals(26.0 * 10 / 9, bike, 1e-9)
        assertEquals("Level 10", CardioActivity.CYCLING.targetText(Intensity.MODERATE, bike))
        val cross = CardioActivity.CROSS_TRAINER.slower(Intensity.MODERATE)
        assertEquals("7", CardioActivity.CROSS_TRAINER.metricValue(Intensity.MODERATE, cross))
    }

    @Test
    fun `back at the target speed shows the handover's own text`() {
        val up = CardioActivity.RUNNING.faster(Intensity.HARD)
        val back = CardioActivity.RUNNING.stepSpeed(Intensity.HARD, up, faster = false)
        assertEquals("Fast · 4:45 /km", CardioActivity.RUNNING.targetText(Intensity.HARD, back))
    }

    @Test
    fun `walking steps pace and jumping steps 10 a minute`() {
        val walk = CardioActivity.WALKING.faster(Intensity.MODERATE)
        assertEquals("9:55 /km", CardioActivity.WALKING.targetText(Intensity.MODERATE, walk))
        val jump = CardioActivity.JUMPING.faster(Intensity.HARD)
        assertEquals(150.0, jump, 1e-9)
        assertEquals("150 /min", CardioActivity.JUMPING.targetText(Intensity.HARD, jump))
        assertEquals("150", CardioActivity.JUMPING.metricValue(Intensity.HARD, jump))
    }
}
