package app.theone.android.workout.backend

import app.theone.android.backend.database.workout.dto.CardioSession
import app.theone.android.backend.database.workout.dto.StrengthSession
import app.theone.android.workout.cardio.backend.summary
import org.junit.Assert.assertEquals
import org.junit.Test

class RecentEntryTest {
    @Test
    fun `strength and cardio mix, newest date then newest saved, three at most`() {
        val strength = listOf(
            StrengthSession(id = "s1", date = "2026-12-08", createdAt = 1),
            StrengthSession(id = "s2", date = "2026-12-10", createdAt = 5)
        )
        val cardio = listOf(
            CardioSession(id = "c1", date = "2026-12-10", createdAt = 9),
            CardioSession(id = "c2", date = "2026-12-01", createdAt = 2)
        )
        val ids = recentEntries(strength, cardio).map {
            when (it) {
                is RecentEntry.Strength -> it.session.id
                is RecentEntry.Cardio -> it.session.id
            }
        }
        assertEquals(listOf("c1", "s2", "s1"), ids)
    }

    @Test
    fun `cardio summary`() {
        val session = CardioSession(activity = "TREADMILL", durationSeconds = 1919, distanceKm = 4.2149)
        assertEquals("Treadmill · 32 min · 4.21 km", session.summary())
    }

    @Test
    fun `jumping summary has no distance`() {
        assertEquals("Jumping · 20 min", CardioSession(activity = "JUMPING", durationSeconds = 1200).summary())
    }

    @Test
    fun `this week's count adds cardio to strength`() {
        // Week Mon 7 - Sun 13 Dec, today Fri 11.
        val today = java.time.LocalDate.of(2026, 12, 11)
        val strength = listOf(StrengthSession(date = "2026-12-08"), StrengthSession(date = "2026-12-01"))
        val cardio = listOf(CardioSession(date = "2026-12-11"), CardioSession(date = "2026-12-06"))
        assertEquals(2, workoutsThisWeek(strength, cardio, today, java.time.DayOfWeek.MONDAY))
    }
}
