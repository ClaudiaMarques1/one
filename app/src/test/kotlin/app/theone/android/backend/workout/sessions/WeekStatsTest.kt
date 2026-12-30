package app.theone.android.backend.workout.sessions

import app.theone.android.backend.database.workout.dto.StrengthExercise
import app.theone.android.backend.database.workout.dto.StrengthSession
import app.theone.android.backend.database.workout.dto.StrengthSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class WeekStatsTest {
    private fun d(day: Int): LocalDate = LocalDate.of(2026, 10, day)

    private fun session(
        id: String,
        day: Int,
        vararg sets: Pair<Double, Int>,
        exercise: String = "Bench press",
        template: String = "Push day",
        startedAt: Long? = null,
        createdAt: Long = day * 1000L
    ) = StrengthSession(
        id = id,
        date = d(day).toString(),
        templateName = template,
        exercises = listOf(StrengthExercise(exercise, sets.map { (kg, reps) -> StrengthSet(reps, kg) })),
        createdAt = createdAt,
        startedAt = startedAt
    )

    // Week Sun 11 - Sat 17.
    private val from = d(11)
    private val to = d(17)

    @Test
    fun `counts PR sets in the week, judged against everything before`() {
        val sessions = listOf(
            session("old", 5, 60.0 to 5),
            // 65x5 beats 60x5; 62.5x5 doesn't beat 65x5
            session("mon", 12, 65.0 to 5, 62.5 to 5),
            // beats 65x5
            session("wed", 14, 70.0 to 5)
        )
        val prs = weekPrs(sessions, from, to)
        assertEquals(2, prs.count)
        assertEquals(PersonalBest("Bench press", 70.0, 5, d(14)), prs.latest)
    }

    @Test
    fun `a first-ever session sets no PRs`() {
        assertEquals(WeekPrs(), weekPrs(listOf(session("first", 12, 60.0 to 5)), from, to))
    }

    @Test
    fun `sessions outside the week don't count`() {
        val sessions = listOf(session("old", 5, 60.0 to 5), session("prev", 9, 65.0 to 5), session("next", 18, 70.0 to 5))
        assertEquals(0, weekPrs(sessions, from, to).count)
    }

    @Test
    fun `latest is the most recent PR in the week`() {
        val sessions = listOf(
            session("old", 5, 60.0 to 5),
            session("tue", 13, 62.5 to 5),
            session("mon", 12, 61.0 to 5)
        )
        assertEquals(d(13), weekPrs(sessions, from, to).latest?.date)
    }

    @Test
    fun `last duration comes from the template's most recent session`() {
        val sessions = listOf(
            session("a", 5, startedAt = 0, createdAt = 50 * 60_000L),
            session("b", 12, startedAt = 0, createdAt = 55 * 60_000L),
            session("c", 13, template = "Pull day", startedAt = 0, createdAt = 40 * 60_000L)
        )
        assertEquals(55L, lastDurationMinutes(sessions, "Push day"))
    }

    @Test
    fun `no duration when never done or start not recorded`() {
        assertNull(lastDurationMinutes(emptyList(), "Push day"))
        assertNull(lastDurationMinutes(listOf(session("a", 12)), "Push day"))
    }
}
