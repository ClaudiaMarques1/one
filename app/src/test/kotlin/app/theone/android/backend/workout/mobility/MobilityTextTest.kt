package app.theone.android.backend.workout.mobility

import app.theone.android.backend.database.workout.dto.MobilityCategory
import app.theone.android.backend.database.workout.dto.MobilityMove
import app.theone.android.backend.database.workout.dto.MobilityRoutine
import app.theone.android.backend.database.workout.dto.StretchGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MobilityTextTest {
    private fun routine(name: String, category: MobilityCategory, group: StretchGroup? = null) =
        MobilityRoutine(id = name, category = category, group = group, name = name, minutes = 8, level = "Cool-down")

    private val flow = routine("Morning flow", MobilityCategory.YOGA)
    private val core = routine("Core basics", MobilityCategory.PILATES)
    private val bed = routine("Before bed", MobilityCategory.STRETCHING, StretchGroup.ANYTIME)
    private val running = routine("After running", MobilityCategory.STRETCHING, StretchGroup.AFTER_CARDIO)
    private val all = listOf(flow, core, bed, running)

    @Test
    fun `a category shows its own routines under its name and count`() {
        val state = mobilityList(all, MobilityCategory.YOGA, "")

        assertEquals("YOGA · 1", state.heading)
        assertEquals(listOf(MobilityGroup(null, listOf(flow))), state.groups)
    }

    @Test
    fun `stretching is grouped in the handover's order, without empty groups`() {
        val state = mobilityList(all, MobilityCategory.STRETCHING, "")

        assertEquals("STRETCHING · 2", state.heading)
        assertEquals(listOf("AFTER CARDIO", "ANYTIME"), state.groups.map { it.title })
    }

    @Test
    fun `search looks at names in all three categories and drops the groups`() {
        val state = mobilityList(all, MobilityCategory.PILATES, " FLOW ")

        assertEquals("1 RESULT", state.heading)
        assertEquals(listOf(MobilityGroup(null, listOf(flow))), state.groups)
        assertEquals("2 RESULTS", mobilityList(all, MobilityCategory.YOGA, "re").heading)
    }

    @Test
    fun `a search without matches has no rows`() {
        val state = mobilityList(all, MobilityCategory.YOGA, "zzz")

        assertEquals("0 RESULTS", state.heading)
        assertTrue(state.groups.isEmpty())
    }

    @Test
    fun `the row names the moves after the category`() {
        val moves = listOf(MobilityMove("a"), MobilityMove("b"))

        assertEquals("8 min · 2 poses · Cool-down", flow.copy(moves = moves).meta())
        assertEquals("8 min · 2 moves · Cool-down", core.copy(moves = moves).meta())
        assertEquals("8 min · 2 stretches · Cool-down", bed.copy(moves = moves).meta())
    }
}
