package app.theone.android.backend.workout.cardio

import app.theone.android.backend.database.workout.dto.CardioActivity
import app.theone.android.backend.database.workout.dto.Intensity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CourseRunTest {
    private fun run(id: String, minutes: Int = 30, activity: CardioActivity = CardioActivity.TREADMILL) =
        CourseRun(cardioCourse(id)!!, activity, minutes)

    private fun CourseRun.ticks(n: Int): CourseRun = (1..n).fold(this) { r, _ -> r.tick() }

    @Test
    fun `starts in the warm-up`() {
        val r = run("i11")
        assertEquals("Warm-up", r.stepName)
        assertEquals(300, r.stepSecondsLeft)
        assertEquals(1800, r.secondsLeft)
        assertNull(r.interval)
    }

    @Test
    fun `ticks move through the steps and count intervals`() {
        val r = run("i11").ticks(300)
        assertEquals("Hard", r.stepName)
        assertEquals(1 to 10, r.interval)
        assertEquals(Intensity.EASY, r.nextStep?.intensity)
        val later = r.ticks(120 * 3 + 30)
        assertEquals(4 to 10, later.interval)
        assertEquals(30, later.stepSecondsLeft)
    }

    @Test
    fun `paused run doesn't move`() {
        val r = run("i11").ticks(10).togglePause()
        assertEquals(r, r.tick())
        assertEquals(11, r.togglePause().tick().elapsedSeconds)
    }

    @Test
    fun `distance and kcal are estimated from speed, MET and weight`() {
        val r = run("i11").ticks(60)
        assertEquals(5.5 / 60, r.distanceKm, 1e-9)
        assertEquals(3.5 * 70 / 60, r.kcal, 1e-9)
        assertEquals(0.0, r.mainKm, 1e-9)
    }

    @Test
    fun `skip jumps to the next step's start`() {
        val r = run("i11").ticks(10).skip()
        assertEquals(300, r.elapsedSeconds)
        assertEquals("Hard", r.stepName)
    }

    @Test
    fun `skip in the cool-down finishes`() {
        val r = run("i11").ticks(1600).skip()
        assertTrue(r.finished)
        assertEquals(r.totalSeconds, r.elapsedSeconds)
    }

    @Test
    fun `ticking to the end finishes`() {
        val r = run("i11", 20).ticks(2000)
        assertTrue(r.finished)
        assertEquals(1200, r.elapsedSeconds)
    }

    @Test
    fun `plus five minutes adds repeats, up to 30`() {
        val r = run("i11").addFiveMinutes()
        // 25 min of main fits 12 whole 2-min cycles: 300 + 1440 + 300.
        assertEquals(2040, r.totalSeconds)
        assertEquals("+5 min added", r.addedLabel)
        val capped = (1..8).fold(run("i11")) { acc, _ -> acc.addFiveMinutes() }
        assertEquals(30, capped.extraMinutes)
        assertFalse(capped.canAddFiveMinutes)
    }

    @Test
    fun `cool down now cuts the main part and adds a fresh cool-down`() {
        val r = run("i11").ticks(400).coolDownNow()
        assertEquals(700, r.totalSeconds)
        assertTrue(r.isCoolDown)
        assertFalse(r.canCoolDownNow)
        assertFalse(r.canAddFiveMinutes)
        // The step being run when cut (Easy 6:00-7:00 here, 40 s in) keeps only what was done.
        assertEquals(listOf(300, 60, 40, 300), r.segments.map { it.seconds })
    }

    @Test
    fun `cool-down can be extended by 2 min, up to 10`() {
        val cool = run("i11").ticks(1550)
        assertTrue(cool.isCoolDown)
        val r = (1..6).fold(cool) { acc, _ -> acc.addCoolDownMinutes() }
        assertEquals(10, r.coolDownExtraMinutes)
        assertEquals(1800 + 600, r.totalSeconds)
        assertEquals("+10 min cool-down", r.addedLabel)
        assertFalse(run("i11").canAddCoolDownMinutes)
    }

    @Test
    fun `distance course counts km down and ends its main part when covered`() {
        val start = run("k5")
        assertFalse(start.canAddFiveMinutes)
        assertEquals(5.0, start.kmLeft!!, 1e-9)
        val main = start.ticks(300 + 600)
        assertEquals(5.0 - 9.5 / 6, main.kmLeft!!, 1e-6)
        val done = main.ticks(1300)
        assertTrue(done.isCoolDown)
        assertNull(done.kmLeft)
        assertTrue(done.mainKm >= 5.0)
        assertEquals(300 + 1895 + 300, done.totalSeconds)
    }

    @Test
    fun `a faster speed finishes a distance course sooner`() {
        val base = run("k5")
        val faster = base.withSpeed(Intensity.MODERATE, 12.0)
        // 5 km at 12 km/h = 25 min.
        assertEquals(300 + 1500 + 300, faster.totalSeconds)
        // Speeding up halfway: 10 min at 9.5 + rest at 12.
        val switched = base.ticks(300 + 600).withSpeed(Intensity.MODERATE, 12.0).ticks(2000)
        assertTrue(switched.isCoolDown)
        assertTrue(switched.segments[1].seconds < 1895)
    }

    @Test
    fun `skip on a distance course's main part cools down there`() {
        val r = run("k10").ticks(400).skip()
        assertEquals(400, r.coolDownAt)
        assertTrue(r.isCoolDown)
        assertEquals(400 + 300, r.totalSeconds)
    }

    @Test
    fun `skip in a distance course's warm-up starts the main part`() {
        val r = run("k5").ticks(10).skip()
        assertEquals(300, r.elapsedSeconds)
        assertNull(r.coolDownAt)
        assertEquals("Moderate", r.stepName)
    }

    @Test
    fun `jumping covers no distance but burns more`() {
        val r = run("i11", activity = CardioActivity.JUMPING).ticks(60)
        assertEquals(0.0, r.distanceKm, 1e-9)
        assertEquals(4.0 * 70 / 60, r.kcal, 1e-9)
    }

    @Test
    fun `walking uses its own speeds and burn`() {
        val r = run("fit", activity = CardioActivity.WALKING).ticks(60)
        assertEquals(4.5 / 60, r.distanceKm, 1e-9)
        assertEquals(2.8 * 70 / 60, r.kcal, 1e-9)
    }
}
