package app.theone.android.backend.database.workout

import androidx.test.core.app.ApplicationProvider
import app.theone.android.backend.database.workout.dao.MobilityContentLoader
import app.theone.android.backend.database.workout.dto.MobilityCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The bundled assets/mobility.json (#111): complete, and grouped the way the tab expects. */
@RunWith(RobolectricTestRunner::class)
class MobilityContentTest {
    private val routines = MobilityContentLoader.load(ApplicationProvider.getApplicationContext())

    @Test
    fun `has the handover's routines in each category`() {
        val counts = routines.groupingBy { it.category }.eachCount()

        assertEquals(5, counts[MobilityCategory.YOGA])
        assertEquals(4, counts[MobilityCategory.PILATES])
        assertEquals(8, counts[MobilityCategory.STRETCHING])
        assertEquals(routines.size, routines.map { it.id }.toSet().size)
    }

    @Test
    fun `every routine is filled in, and only stretching has a group`() {
        routines.forEach { routine ->
            assertTrue(routine.name, routine.minutes > 0 && routine.level.isNotBlank() && routine.description.isNotBlank())
            assertTrue(routine.name, routine.moves.all { it.name.isNotBlank() && it.hold.isNotBlank() && it.cue.isNotBlank() })
            assertEquals(routine.name, routine.category == MobilityCategory.STRETCHING, routine.group != null)
        }
    }
}
