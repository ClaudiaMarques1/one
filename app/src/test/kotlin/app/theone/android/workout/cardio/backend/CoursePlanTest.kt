package app.theone.android.workout.cardio.backend

import app.theone.android.backend.database.workout.dto.CardioActivity
import app.theone.android.backend.database.workout.dto.Intensity
import org.junit.Assert.assertEquals
import org.junit.Test

class CoursePlanTest {
    private fun course(id: String) = cardioCourse(id)!!

    private val treadmill = CardioActivity.TREADMILL

    @Test
    fun `timed course fills length minus warm-up and cool-down with whole cycles`() {
        val plan = course("i11").plan(treadmill, 30)
        assertEquals(10, plan.reps)
        assertEquals(1800, plan.totalSeconds)
        assertEquals(600, plan.hardSeconds)
        assertEquals(Segment(300, Intensity.WARM), plan.segments.first())
        assertEquals(Segment(300, Intensity.WARM), plan.segments.last())
    }

    @Test
    fun `cycles that don't divide the main part are floored`() {
        // 20 min of main, 3 min cycle -> 6 reps (18 min).
        assertEquals(6, course("i12").plan(treadmill, 30).reps)
        assertEquals(4, course("i14").plan(treadmill, 30).reps)
        assertEquals(1680, course("i12").plan(treadmill, 30).totalSeconds)
    }

    @Test
    fun `extra minutes add repeats`() {
        assertEquals(12, course("i11").plan(treadmill, 30, extraMinutes = 5).reps)
    }

    @Test
    fun `steady course is one main block`() {
        val plan = course("fit").plan(treadmill, 45)
        assertEquals(0, plan.reps)
        assertEquals(listOf(300, 2100, 300), plan.segments.map { it.seconds })
        assertEquals(Intensity.MODERATE, plan.segments[1].intensity)
    }

    @Test
    fun `distance course ignores length and uses the activity's moderate speed`() {
        // 5 km at 9.5 km/h = 1894.7 s.
        val plan = course("k5").plan(treadmill, 60)
        assertEquals(1895, plan.mainSeconds)
        assertEquals(course("k5").plan(treadmill, 20), plan)
        // Running is faster: 5 km at 10 km/h = 30 min.
        assertEquals(1800, course("k5").plan(CardioActivity.RUNNING, 30).mainSeconds)
    }

    @Test
    fun `meta labels match the handover`() {
        assertEquals("30 min · steady", course("fit").meta(treadmill, 30))
        assertEquals("30 min · mostly easy", course("burn").meta(treadmill, 30))
        assertEquals("30 min · 10 × 1 min hard", course("i11").meta(treadmill, 30))
        assertEquals("5 km · about 42 min", course("k5").meta(treadmill, 30))
    }

    @Test
    fun `stats show a dash for no intervals or no hard time`() {
        val i11 = course("i11")
        assertEquals(CourseStats("30:00", "10", "10:00"), i11.stats(i11.plan(treadmill, 30)))
        val burn = course("burn")
        assertEquals(CourseStats("30:00", "–", "–"), burn.stats(burn.plan(treadmill, 30)))
        val k10 = course("k10")
        assertEquals("–", k10.stats(k10.plan(treadmill, 30)).intervals)
    }

    @Test
    fun `steps are warm-up, main and cool-down`() {
        val i11 = course("i11")
        val steps = i11.steps(treadmill, i11.plan(treadmill, 30))
        assertEquals(listOf("Warm-up", "Repeat 10×", "Cool-down"), steps.map { it.title })
        assertEquals("20:00", steps[1].time)
        assertEquals(listOf("Hard", "Easy"), steps[1].parts.map { it.title })
        assertEquals("13.0 km/h · 1%", steps[1].parts[0].target)
        assertEquals("5.5 km/h · 1%", steps[0].target)

        val k5 = course("k5")
        assertEquals("5 km at moderate effort", k5.steps(treadmill, k5.plan(treadmill, 30))[1].title)
        val fit = course("fit")
        assertEquals("Moderate", fit.steps(treadmill, fit.plan(treadmill, 30))[1].title)
    }

    @Test
    fun `length stepper clamps to 20-60`() {
        assertEquals(35, nextLength(30))
        assertEquals(60, nextLength(60))
        assertEquals(20, previousLength(20))
        assertEquals(25, previousLength(30))
    }

    @Test
    fun `clock format`() {
        assertEquals("0:00", formatClock(0))
        assertEquals("1:05", formatClock(65))
        assertEquals("40:00", formatClock(2400))
        assertEquals("1:00:00", formatClock(3600))
        assertEquals("1:30:06", formatClock(5406))
    }
}
