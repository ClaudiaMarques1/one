package app.theone.android.backend.workout.cardio

import app.theone.android.backend.database.workout.dto.CardioActivity
import app.theone.android.backend.database.workout.dto.CardioSession
import app.theone.android.backend.database.workout.dto.DEFAULT_LENGTH_MINUTES
import app.theone.android.backend.database.workout.dto.Intensity
import app.theone.android.backend.database.workout.dto.isValidStepGoal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Step courses (#108): 5,000 - 25,000 steps, estimated from pace. */
class StepCourseTest {
    private fun run(goal: Int = 10_000, activity: CardioActivity = CardioActivity.TREADMILL) =
        CourseRun(STEPS_COURSE.forGoal(goal), activity, DEFAULT_LENGTH_MINUTES)

    private fun CourseRun.ticks(n: Int): CourseRun = (1..n).fold(this) { r, _ -> r.tick() }

    private fun CourseRun.untilCoolDown(): CourseRun {
        var r = this
        while (r.coolDownAt == null && !r.finished) r = r.tick()
        return r
    }

    @Test
    fun `cadence rises with speed, walking then running`() {
        assertEquals(100.0, stepsPerMinute(4.0), 1e-9)
        assertEquals(109.0, stepsPerMinute(5.5), 1e-9)
        assertEquals(150.0, stepsPerMinute(8.0), 1e-9)
        assertEquals(153.75, stepsPerMinute(9.5), 1e-9)
        assertTrue(stepsPerMinute(13.0) > stepsPerMinute(9.5))
        assertEquals(0.0, stepsPerMinute(0.0), 1e-9)
        assertEquals("10,000", formatSteps(10_000))
    }

    @Test
    fun `one Steps course follows 10K on walking, running, treadmill and cross trainer only`() {
        val withSteps = listOf(CardioActivity.WALKING, CardioActivity.RUNNING, CardioActivity.TREADMILL, CardioActivity.CROSS_TRAINER)
        withSteps.forEach { activity -> assertEquals(listOf("k10", "steps"), activity.courses.map { it.id }.takeLast(2)) }
        listOf(CardioActivity.CYCLING, CardioActivity.ROWING, CardioActivity.JUMPING).forEach { activity ->
            assertTrue(activity.courses.none { it.steps != null })
        }
        assertEquals("5k - 25k steps", STEPS_COURSE.meta(CardioActivity.WALKING, 30))
    }

    @Test
    fun `the goal stays within 5,000 - 25,000 and names the course`() {
        assertTrue(isValidStepGoal(5_000))
        assertTrue(isValidStepGoal(25_000))
        assertFalse(isValidStepGoal(4_999))
        assertFalse(isValidStepGoal(25_001))
        assertEquals(11_000, nextStepGoal(10_000))
        assertEquals(25_000, nextStepGoal(25_000))
        assertEquals(5_000, previousStepGoal(5_000))
        val course = STEPS_COURSE.forGoal(12_500)
        assertEquals(12_500, course.steps)
        assertEquals("12,500 steps", course.name)
        assertEquals(cardioCourse("k5"), cardioCourse("k5")!!.forGoal(12_500))
    }

    @Test
    fun `the plan covers the steps left after warm-up and cool-down at the moderate cadence`() {
        // Treadmill: warm-up 5.5 km/h = 109 /min -> 1,090 steps over the 10 min of warm-up and cool-down;
        // moderate 9.5 km/h = 153.75 /min -> 8,910 steps take 3,478 s.
        val course = STEPS_COURSE.forGoal(10_000)
        val plan = course.plan(CardioActivity.TREADMILL, lengthMinutes = 20)
        assertEquals(3478, plan.mainSeconds)
        assertEquals("Moderate until 10,000 steps", course.steps(CardioActivity.TREADMILL, plan)[1].title)
        assertEquals(CourseStats(formatClock(plan.totalSeconds), "–", "–"), course.stats(plan))
    }

    @Test
    fun `steps count down and the cool-down starts when the rest fits in it`() {
        val start = run()
        assertEquals(10_000, start.stepsLeft)
        assertNull(start.kmLeft)
        assertFalse(start.canAddFiveMinutes)

        val main = start.ticks(600)
        assertTrue(main.stepsLeft!! < 10_000 - 1_000)

        val cooling = start.untilCoolDown()
        assertNotNull(cooling.coolDownAt)
        assertNull(cooling.stepsLeft)
        val coolSteps = COOL_DOWN_SECONDS * stepsPerMinute(5.5) / 60
        assertEquals(10_000.0, cooling.steps + coolSteps, stepsPerMinute(9.5) / 60 + 1e-6)

        val done = cooling.ticks(COOL_DOWN_SECONDS)
        assertTrue(done.finished)
        assertEquals(10_000.0, done.steps, 3.0)
    }

    @Test
    fun `a faster pace reaches the steps sooner`() {
        val steady = run().untilCoolDown()
        val faster = run().withSpeed(Intensity.MODERATE, 13.0).untilCoolDown()
        assertTrue(faster.coolDownAt!! < steady.coolDownAt!!)
    }

    @Test
    fun `skip in the main part cools down`() {
        val r = run().ticks(400).skip()
        assertEquals(400, r.coolDownAt)
        assertTrue(r.isCoolDown)
    }

    @Test
    fun `a saved step course shows its steps`() {
        val session = CardioSession(activity = "WALKING", courseId = "steps", durationSeconds = 3000, distanceKm = 4.0, steps = 5012)
        assertEquals("Walking · 50 min · 4.00 km · 5,012 steps", session.summary())
        assertEquals("Walking · 50 min · 4.00 km", session.copy(steps = 0).summary())
    }

    @Test
    fun `the goal field groups digits with commas and keeps the cursor in step`() {
        assertEquals("12,500", groupDigits("12500"))
        assertEquals("5,000", groupDigits("5000"))
        assertEquals("250,000", groupDigits("250000"))
        assertEquals("300", groupDigits("300"))
        assertEquals("", groupDigits(""))
        assertEquals(6, groupedOffset("12500", 5))
        assertEquals(2, groupedOffset("12500", 2))
        assertEquals(4, groupedOffset("12500", 3))
        assertEquals(0, groupedOffset("12500", 0))
    }
}
