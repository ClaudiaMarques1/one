package app.theone.android.backend.workout.sessions

import app.theone.android.backend.database.settings.dto.DistanceUnit
import app.theone.android.backend.database.settings.dto.WeightUnit
import app.theone.android.backend.database.workout.dto.CardioActivity
import app.theone.android.backend.database.workout.dto.CardioSession
import app.theone.android.backend.database.workout.dto.Intensity
import app.theone.android.backend.database.workout.dto.StrengthSet
import app.theone.android.backend.workout.cardio.stepSpeed
import app.theone.android.backend.workout.cardio.summary
import app.theone.android.backend.workout.cardio.target
import app.theone.android.backend.workout.cardio.targetText
import app.theone.android.frontend.workout.sessions.previousLabel
import org.junit.Assert.assertEquals
import org.junit.Test

/** Units in a workout (#83): stored in kg / km, shown and typed in the chosen unit. */
class WeightUnitTest {
    private val lb135 = WeightUnit.LB.toKg(135.0)

    private fun saved(set: ActiveSet, previousKg: Double? = null): Double {
        val previous = previousKg?.let { listOf(StrengthSet(reps = 5, weightKg = it)) }.orEmpty()
        return ActiveExercise(sets = listOf(set), previousSets = previous).setsToSave(FinishMode.ALL_SETS).single().weightKg
    }

    @Test
    fun `a weight typed in lb is saved in kg`() {
        assertEquals(lb135, saved(ActiveSet("5", "135", weightUnit = WeightUnit.LB)), 0.0)
        assertEquals(60.0, saved(ActiveSet("5", "60")), 0.0)
    }

    @Test
    fun `switching units mid-workout converts what was typed`() {
        val set = ActiveSet("5", "135", weightUnit = WeightUnit.LB)
        assertEquals("135", set.weightTextIn(WeightUnit.LB, null))
        assertEquals("61.23", set.weightTextIn(WeightUnit.KG, null))
        assertEquals("", ActiveSet().weightTextIn(WeightUnit.LB, 60.0))
    }

    @Test
    fun `ticking an empty set keeps last time's exact weight`() {
        val exercise = ActiveExercise(sets = listOf(ActiveSet()), previousSets = listOf(StrengthSet(reps = 5, weightKg = lb135)))
        val ticked = exercise.toggleSetDone(0)
        assertEquals("135", ticked.sets[0].weightTextIn(WeightUnit.LB, lb135))
        assertEquals(lb135, ticked.setsToSave(FinishMode.DONE_SETS_ONLY).single().weightKg, 0.0)
    }

    @Test
    fun `an added set copies the weight with its unit`() {
        val added = ActiveExercise(sets = listOf(ActiveSet("5", "135", done = true, weightUnit = WeightUnit.LB))).withAddedSet().sets[1]
        assertEquals(ActiveSet("5", "135", done = false, weightUnit = WeightUnit.LB), added)
    }

    @Test
    fun `labels use the unit`() {
        assertEquals("135 lb × 5", previousLabel(StrengthSet(reps = 5, weightKg = lb135), WeightUnit.LB))
        val run = CardioSession(activity = "RUNNING", durationSeconds = 1800, distanceKm = 5.0)
        assertEquals("Running · 30 min · 3.11 mi", run.summary(DistanceUnit.MILES))
    }

    @Test
    fun `cardio targets in miles`() {
        val run = CardioActivity.RUNNING
        val treadmill = CardioActivity.TREADMILL
        assertEquals("Steady · 9:39 /mi", run.target(Intensity.MODERATE, DistanceUnit.MILES))
        assertEquals("Brisk walk", run.target(Intensity.WARM, DistanceUnit.MILES))
        assertEquals("5.0 mph · 1%", treadmill.target(Intensity.EASY, DistanceUnit.MILES))
        assertEquals("2:10 /500m · 24 spm", CardioActivity.ROWING.target(Intensity.MODERATE, DistanceUnit.MILES))

        val faster = run.stepSpeed(Intensity.MODERATE, run.speed(Intensity.MODERATE), faster = true, DistanceUnit.MILES)
        assertEquals("9:34 /mi", run.targetText(Intensity.MODERATE, faster, DistanceUnit.MILES))
        val quicker = treadmill.stepSpeed(Intensity.EASY, 8.0, faster = true, DistanceUnit.MILES)
        assertEquals("5.5 mph · 1%", treadmill.targetText(Intensity.EASY, quicker, DistanceUnit.MILES))
    }
}
