package app.theone.android.ui

import app.theone.android.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SectionGuidesTest {
    @Test
    fun `support lists the five sections in order`() {
        assertEquals(
            listOf(GuideSection.CALENDAR, GuideSection.WORKOUT, GuideSection.MEALS, GuideSection.DIARY, GuideSection.GOALS),
            sectionGuides.map { it.section }
        )
    }

    @Test
    fun `every guide has 3 to 5 steps`() {
        sectionGuides.forEach { guide ->
            assertTrue("${guide.section}", guide.visibleSteps(cycleTrackingOn = true).size in 3..5)
        }
    }

    @Test
    fun `calendar adds the period step only with cycle tracking on`() {
        val calendar = sectionGuide(GuideSection.CALENDAR)
        assertEquals(4, calendar.visibleSteps(cycleTrackingOn = false).size)
        assertEquals(R.string.guide_calendar_step_cycle, calendar.visibleSteps(cycleTrackingOn = true).last())
    }

    @Test
    fun `cycle tracking changes nothing for a guide without a cycle step`() {
        val workout = sectionGuide(GuideSection.WORKOUT)
        assertEquals(workout.visibleSteps(cycleTrackingOn = false), workout.visibleSteps(cycleTrackingOn = true))
    }

    @Test
    fun `the diary and goals guides are separate`() {
        assertEquals(R.string.guide_diary_title, sectionGuide(GuideSection.DIARY).title)
        assertEquals(R.string.guide_goals_title, sectionGuide(GuideSection.GOALS).title)
    }
}
